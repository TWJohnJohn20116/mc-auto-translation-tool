#!/usr/bin/env python3
"""Validate Universal Translator release JAR structure and checksums."""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import re
import struct
import sys
import zipfile
import zlib
from collections import Counter
from dataclasses import dataclass
from pathlib import Path, PurePosixPath
from typing import Iterable

from release_layout import PART_PATTERN, PART_SIZE, part_suffix


PLACEHOLDER = re.compile(r"\$\{[^}]+}")
SHA256_LINE = re.compile(r"^([0-9a-fA-F]{64})\s+[* ]?(.+?)\s*$")
RELEASE_JAR = re.compile(
    r"^MCAutoTranslationTool-(?P<version>.+)"
    r"(?:-mc.+-(?:fabric|forge|neoforge|forge-neoforge)|-fabric-all)\.jar$"
)
WINDOWS_DRIVE = re.compile(r"^[A-Za-z]:")  # `C:` / `c:` drive prefix

#: 一個完整的 Maven version restriction：`[1.21,1.21.5)`、`[1.21.1,1.21.1]`、`(1.0,2.0]`。
#: 產生端（`prepare_release_assets.py`）只宣告「真正有實作」的版本，所以 `versionRange`
#: 可能是多個精確 restriction 的聯集（逗號分隔）；每一段都必須同時有上下界。
VERSION_RANGE_RESTRICTION = re.compile(r"[\[(][^\[\](),]+,[^\[\](),]+[\])]")


class VerificationError(RuntimeError):
    pass


@dataclass
class JarResult:
    label: str
    loader: str
    mixins: int
    nested: int


def _read_json(archive: zipfile.ZipFile, name: str) -> object:
    try:
        return json.loads(archive.read(name).decode("utf-8"))
    except (KeyError, UnicodeDecodeError, json.JSONDecodeError) as error:
        raise VerificationError(f"invalid JSON {name}: {error}") from error


def _reject_placeholders(value: object, label: str) -> None:
    if PLACEHOLDER.search(json.dumps(value, ensure_ascii=False)):
        raise VerificationError(f"unexpanded template placeholder in {label}")


def _archive_basename(label: str) -> str:
    """Return the archive name for a label that may be a Windows or POSIX path.

    `PurePosixPath` treats `\\` as an ordinary character, so a Windows label such as
    `C:\\build\\MCAutoTranslationTool-1.3.11-rc1-mc1.20.1-forge.jar` would otherwise
    keep its directory prefix and silently disable the filename version cross-check.
    """
    outer_label = label.split("!/", 1)[0]
    return PurePosixPath(outer_label.replace("\\", "/")).name


def _expected_release_version(label: str) -> str | None:
    match = RELEASE_JAR.fullmatch(_archive_basename(label))
    return match.group("version") if match else None


# Highest class-file major version each published Minecraft target may contain, taken from the
# `options.release` / `legacyJavaRelease` / `neoforgeJavaRelease` of the module that builds it.
# `_validate_class_versions` is a ceiling check, so the value has to be the real target: 1.20.5 and
# 1.20.6 moved to release 21 on every loader, which is what makes them 65 and not 61.
_CLASS_MAJORS = {
    "1.8.9": 52,
    "1.12.2": 52,
    "1.16": 52,
    "1.16.1": 52,
    "1.16.2": 52,
    "1.16.3": 52,
    "1.16.4": 52,
    "1.16.5": 52,
    "1.17": 61,
    "1.17.1": 61,
    "1.18": 61,
    "1.18.1": 61,
    "1.18.2": 61,
    "1.19": 61,
    "1.19.1": 61,
    "1.19.2": 61,
    "1.19.3": 61,
    "1.19.4": 61,
    "1.20": 61,
    "1.20.1": 61,
    "1.20.2": 61,
    "1.20.3": 61,
    "1.20.4": 61,
    "1.20.5": 65,
    "1.20.6": 65,
}
_OUTER_MC_LABEL = re.compile(
    r"-mc(?P<minecraft>.+)-(?:fabric|forge|neoforge|forge-neoforge)\.jar$"
)


def _class_major_for_minecraft(minecraft: str) -> int | None:
    """Highest class-file major version a JAR published for this Minecraft label may contain.

    Returns ``None`` only for the aggregate bundle labels (``1.16.x``, ``1.17-1.18.x``,
    ``1.21.x``, ``26.x``, ...). Those archives hold no classes of their own — their nested
    implementations carry concrete versions and are checked one at a time — so there is no single
    answer for them. Every other label must have a rule: the previous version of this function
    returned ``None`` for anything it did not recognise, ``_validate_class_versions`` reads ``None``
    as "nothing to check", and so 19 nested Fabric implementations plus the two 1.20.x NeoForge
    JARs silently lost the class-version gate.
    """
    # Aggregate labels first: they are checked before any prefix rule can claim them, because a
    # prefix rule would otherwise answer for a range (`26.x` is not `26.2`).
    if "x" in minecraft:
        return None
    # 合併家族（`1.21.2-1.21.5`、`26.4-26.4.1`）是一顆真的含類別的 JAR，不能像 `26.x`
    # 這種只裝嵌套 JAR 的聚合包一樣跳過。取兩端成員中較高的上限：合併 payload 必須來自其中一個
    # 成員，不得超過該家族任何成員允許的 class 版本；`1.20.4-1.20.6` 這種跨 Java 界限的範圍
    # 會得到較高的 65，仍然擋得住超過 Java 21 的位元碼。
    if "-" in minecraft:
        bounds = minecraft.split("-")
        if len(bounds) != 2 or not all(bounds):
            raise VerificationError(f"invalid Minecraft family label: {minecraft}")
        majors = [_class_major_for_minecraft(bound) for bound in bounds]
        if any(major is None for major in majors):
            raise VerificationError(f"cannot derive a class-version rule for family {minecraft}")
        return max(majors)
    if minecraft in _CLASS_MAJORS:
        return _CLASS_MAJORS[minecraft]
    if minecraft.startswith(("1.13", "1.14", "1.15")):
        return 52
    if minecraft.startswith("1.21"):
        return 65
    if minecraft.startswith("26."):
        return 69
    raise VerificationError(f"no class-version rule for Minecraft {minecraft}")


def _expected_class_major(label: str) -> int | None:
    outer_name = _archive_basename(label)
    # Both answers about "what is a release JAR name" come from RELEASE_JAR. `_expected_class_major`
    # used to carry its own, narrower pattern that did not know `-fabric-all`, so the two could
    # disagree about a name and the class-version gate would quietly skip the archive.
    if RELEASE_JAR.fullmatch(outer_name) is None:
        return None
    match = _OUTER_MC_LABEL.search(outer_name)
    if match is None:
        if outer_name.endswith("-fabric-all.jar"):
            # The aggregate bundle: no classes of its own, its nested implementations are checked
            # one at a time.
            return None
        raise VerificationError(
            f"cannot derive a Minecraft label for the class-version gate: {outer_name}"
        )
    return _class_major_for_minecraft(match.group("minecraft"))


def _validate_class_versions(
    archive: zipfile.ZipFile, expected_major: int | None, verify_crc: bool = False
) -> None:
    if expected_major is None:
        return
    for name in archive.namelist():
        if not name.endswith(".class"):
            continue
        # Only the first eight bytes matter (magic + major version), so the entry is streamed
        # instead of decompressed in full: ZipFile.read() inflated every .class of every JAR twice
        # per push main, while this needs 8 bytes of each. `file_size` keeps the old "shorter than a
        # header" rejection, which a partial read cannot express on its own.
        #
        # A streamed entry is closed before EOF, so its CRC32 is never checked: integrity of the
        # class entries rests on --checksum-file's SHA-256. verify_crc=True restores the full read
        # (and with it the CRC check) for callers that verify a JAR without a checksum file.
        if archive.getinfo(name).file_size < 8:
            raise VerificationError(f"invalid class file header: {name}")
        if verify_crc:
            header = archive.read(name)
        else:
            with archive.open(name) as handle:
                header = handle.read(8)
        if len(header) < 8 or header[:4] != b"\xca\xfe\xba\xbe":
            raise VerificationError(f"invalid class file header: {name}")
        major = struct.unpack(">H", header[6:8])[0]
        if major > expected_major:
            raise VerificationError(
                f"class file {name} requires major {major}, target allows {expected_major}"
            )


def _validate_mod_version(actual: object, expected: str | None, label: str) -> None:
    if not isinstance(actual, str) or not actual.strip():
        raise VerificationError(f"missing mod version in {label}")
    if expected is not None and actual != expected:
        raise VerificationError(
            f"mod version mismatch in {label}: {actual} != {expected}"
        )


def _validate_archive_paths(archive: zipfile.ZipFile) -> None:
    names = archive.namelist()
    duplicates = sorted(name for name, count in Counter(names).items() if count > 1)
    if duplicates:
        raise VerificationError(f"duplicate ZIP entries: {', '.join(duplicates)}")
    for name in names:
        path = PurePosixPath(name)
        if path.is_absolute() or ".." in path.parts:
            raise VerificationError(f"unsafe ZIP entry: {name}")
        if "\\" in name:
            raise VerificationError(f"unsafe ZIP entry: {name}")
        first_part = path.parts[0] if path.parts else ""
        if first_part.endswith(":") or WINDOWS_DRIVE.match(first_part):
            raise VerificationError(f"unsafe ZIP entry: {name}")


LICENSE_NAME = re.compile(r"^LICENSE(_[A-Za-z0-9_]+)?$")
THIRD_PARTY_NOTICE = "THIRD_PARTY_OFFLINE.md"


def _validate_legal_files(archive: zipfile.ZipFile) -> None:
    names = archive.namelist()
    licenses = [name for name in names if "/" not in name and LICENSE_NAME.match(name)]
    if not licenses:
        raise VerificationError("missing bundled license at the JAR root")
    if not any(archive.read(name).strip() for name in licenses):
        raise VerificationError(
            f"bundled license is empty: {', '.join(sorted(licenses))}"
        )
    if THIRD_PARTY_NOTICE not in names:
        raise VerificationError(f"missing {THIRD_PARTY_NOTICE} at the JAR root")
    if not archive.read(THIRD_PARTY_NOTICE).strip():
        raise VerificationError(f"bundled {THIRD_PARTY_NOTICE} is empty")


def _manifest_attributes(archive: zipfile.ZipFile) -> dict[str, str]:
    if "META-INF/MANIFEST.MF" not in archive.namelist():
        return {}
    text = archive.read("META-INF/MANIFEST.MF").decode("utf-8", errors="replace")
    unfolded = text.replace("\r\n ", "").replace("\n ", "")
    attributes: dict[str, str] = {}
    for line in unfolded.splitlines():
        if ":" in line:
            key, value = line.split(":", 1)
            attributes[key.strip().lower()] = value.strip()
    return attributes


def _mixin_configs(archive: zipfile.ZipFile, explicit: Iterable[str]) -> list[str]:
    configs = {name for name in explicit if name}
    manifest = _manifest_attributes(archive)
    for name in manifest.get("mixinconfigs", "").split(","):
        if name.strip():
            configs.add(name.strip())
    configs.update(
        name for name in archive.namelist()
        if name.endswith(".mixins.json") and "/" not in name.rstrip("/")
    )
    return sorted(configs)


def _validate_mixins(archive: zipfile.ZipFile, configs: Iterable[str]) -> int:
    count = 0
    for config_name in configs:
        if config_name not in archive.namelist():
            raise VerificationError(f"missing Mixin config: {config_name}")
        config = _read_json(archive, config_name)
        if not isinstance(config, dict):
            raise VerificationError(f"Mixin config is not an object: {config_name}")
        _reject_placeholders(config, config_name)
        package = str(config.get("package", ""))
        refmap = config.get("refmap")
        if refmap and str(refmap) not in archive.namelist():
            raise VerificationError(f"missing refmap {refmap} declared by {config_name}")
        declared = 0
        for section in ("mixins", "client", "server"):
            entries = config.get(section, [])
            if not isinstance(entries, list):
                raise VerificationError(f"{config_name} field {section} is not a list")
            for mixin in entries:
                class_name = str(mixin)
                if "." not in class_name and package:
                    class_name = f"{package}.{class_name}"
                class_entry = class_name.replace(".", "/") + ".class"
                if class_entry not in archive.namelist():
                    raise VerificationError(
                        f"missing Mixin class {class_entry} declared by {config_name}"
                    )
                declared += 1
        # Mixin defaults `required` to true. A required config that declares no mixin at
        # all is a silently-empty config: the mod would load with no transformations and
        # still verify. Configs that opt out (`required: false`) may legitimately be
        # empty, as the shipped 1.14-1.15 Fabric bundle does.
        if declared == 0 and config.get("required", True):
            raise VerificationError(
                f"Mixin config {config_name} declares no mixins"
            )
        count += declared
    return count


def _fabric_entrypoints(metadata: dict[str, object]) -> list[str]:
    result: list[str] = []
    entrypoints = metadata.get("entrypoints", {})
    if not isinstance(entrypoints, dict):
        return result
    for entries in entrypoints.values():
        if not isinstance(entries, list):
            continue
        for entry in entries:
            value = entry.get("value") if isinstance(entry, dict) else entry
            if isinstance(value, str):
                result.append(value.split("::", 1)[0])
    return result


def _validate_fabric(
    archive: zipfile.ZipFile,
    label: str,
    expected_version: str | None,
    expected_class_major: int | None,
    verify_class_crc: bool = False,
) -> JarResult:
    metadata = _read_json(archive, "fabric.mod.json")
    if not isinstance(metadata, dict):
        raise VerificationError("fabric.mod.json is not an object")
    _reject_placeholders(metadata, "fabric.mod.json")
    if metadata.get("schemaVersion") != 1 or not metadata.get("id"):
        raise VerificationError("invalid Fabric schemaVersion or mod id")
    if str(metadata.get("id", "")).startswith("universal_translator"):
        _validate_legal_files(archive)
        _validate_mod_version(metadata.get("version"), expected_version, "fabric.mod.json")
    dependencies = metadata.get("depends")
    if not isinstance(dependencies, dict) or not dependencies.get("minecraft"):
        raise VerificationError("missing Fabric Minecraft dependency")

    mixin_names: list[str] = []
    for item in metadata.get("mixins", []):
        name = item.get("config") if isinstance(item, dict) else item
        if isinstance(name, str):
            mixin_names.append(name)
    mixin_count = _validate_mixins(archive, _mixin_configs(archive, mixin_names))

    for entrypoint in _fabric_entrypoints(metadata):
        class_entry = entrypoint.replace(".", "/") + ".class"
        if class_entry not in archive.namelist():
            raise VerificationError(f"missing Fabric entrypoint class: {class_entry}")

    nested_count = 0
    for nested in metadata.get("jars", []):
        nested_name = nested.get("file") if isinstance(nested, dict) else None
        if not isinstance(nested_name, str) or nested_name not in archive.namelist():
            raise VerificationError(f"missing nested Fabric JAR: {nested_name}")
        nested_match = re.fullmatch(
            r"META-INF/jars/universal-translator-(.+)\.jar", nested_name
        )
        if nested_match is None:
            # 名稱解析失敗時先前退回外層的 expected_class_major（對 -fabric-all 是 None），
            # 於是 verify_jar_bytes 又自己算一次、最後整段 class 閘門被靜默跳過——那正是第一輪
            # 審計 BUG-M-017 修掉的「None 即跳過」模式，只是換成從 nested 名稱復活。
            raise VerificationError(f"unrecognized nested Fabric JAR name: {nested_name}")
        verify_jar_bytes(
            archive.read(nested_name),
            f"{label}!/{nested_name}",
            expected_version,
            _class_major_for_minecraft(nested_match.group(1)),
            verify_class_crc,
        )
        nested_count += 1
    return JarResult(label, "fabric", mixin_count, nested_count)


def _forge_minecraft_range(metadata: str) -> str | None:
    match = re.search(
        r'\[\[dependencies\.universal_translator]](?:(?!\[\[).)*?'
        r'modId="minecraft"(?:(?!\[\[).)*?versionRange="([^"]+)"',
        metadata,
        re.DOTALL,
    )
    return match.group(1) if match else None


def _validate_legacy_forge_mapping(
    archive: zipfile.ZipFile, metadata: str, loader: str
) -> None:
    if loader != "forge":
        return
    loader = re.search(r'^loaderVersion="\[(\d+),', metadata, re.MULTILINE)
    if not loader or int(loader.group(1)) > 47:
        return
    class_name = "org/universaltranslator/forge/ForgeTranslationRuntime.class"
    if class_name not in archive.namelist():
        return
    bytecode = archive.read(class_name)
    if b"getInstance" in bytecode:
        raise VerificationError(
            "legacy Forge runtime still contains Mojmap Minecraft.getInstance"
        )


def _parse_version_ranges(spec: str) -> list[str] | None:
    """把 `versionRange` 拆成一串「上下界都在」的 restriction；不是這種形式就回傳 None。

    這裡原本是一條 `re.fullmatch` 只認單一區間，於是「只宣告真正有實作的版本」這種聯集寫法
    會被擋下。改成逐段比對但保留同樣的強度：整串必須由完整 restriction 加逗號組成，
    任何單邊開區間（`[1.21,)`）、推薦版本語法（`,1.21`）、空字串、尾端逗號或殘留字元都
    不接受，一個還是多個 restriction 都必須有上下界。
    """
    if not spec:
        return None
    restrictions: list[str] = []
    position = 0
    while position < len(spec):
        match = VERSION_RANGE_RESTRICTION.match(spec, position)
        if match is None:
            return None
        restrictions.append(match.group(0))
        position = match.end()
        if position == len(spec):
            break
        if spec[position] != ",":
            return None
        position += 1
        if position == len(spec):
            return None
    return restrictions or None


def _validate_forge(
    archive: zipfile.ZipFile,
    label: str,
    metadata_path: str,
    expected_version: str | None,
) -> JarResult:
    metadata = archive.read(metadata_path).decode("utf-8")
    if PLACEHOLDER.search(metadata):
        raise VerificationError(f"unexpanded template placeholder in {metadata_path}")
    for required in ('modLoader="javafml"', 'modId="universal_translator"'):
        if required not in metadata:
            raise VerificationError(f"missing Forge metadata field: {required}")
    _validate_legal_files(archive)
    # 只認 `[[mods]]` 區塊裡的 version。原本取檔案中第一個以 `version =` 開頭的行，而
    # `[[dependencies.<modid>]]` 區塊同樣可以有 `version=`，那就會拿 dependency 的版本字串去和
    # mod_version 比對（目前 48 顆都通過，所以沒有實際誤報，但這是唯一的交叉檢查）。
    mods_section = re.search(
        r"^\[\[mods]][ \t]*$(.*?)(?=^\[\[|\Z)", metadata, re.MULTILINE | re.DOTALL
    )
    version_match = (
        re.search(
            r'^[ \t]*version[ \t]*=[ \t]*"([^"]+)"',
            mods_section.group(1),
            re.MULTILINE,
        )
        if mods_section
        else None
    )
    _validate_mod_version(
        version_match.group(1) if version_match else None,
        expected_version,
        metadata_path,
    )
    minecraft_range = _forge_minecraft_range(metadata)
    if not minecraft_range:
        raise VerificationError(f"missing exact Minecraft dependency range in {metadata_path}")
    if _parse_version_ranges(minecraft_range) is None:
        raise VerificationError(
            f"Forge Minecraft dependency must be a bounded range: {minecraft_range}"
        )
    loader = (
        "neoforge"
        if metadata_path.endswith("neoforge.mods.toml")
        or re.search(r'modId\s*=\s*"neoforge"', metadata)
        else "forge"
    )
    mixin_count = _validate_mixins(archive, _mixin_configs(archive, []))
    _validate_legacy_forge_mapping(archive, metadata, loader)
    return JarResult(label, loader, mixin_count, 0)


def _validate_classic_forge(
    archive: zipfile.ZipFile, label: str, expected_version: str | None
) -> JarResult:
    metadata = _read_json(archive, "mcmod.info")
    _reject_placeholders(metadata, "mcmod.info")
    if not isinstance(metadata, list):
        raise VerificationError("mcmod.info is not a list")
    mods = [item for item in metadata if isinstance(item, dict)]
    mod = next(
        (item for item in mods if item.get("modid") == "universal_translator"),
        None,
    )
    if mod is None:
        raise VerificationError("mcmod.info is missing universal_translator")
    _validate_legal_files(archive)
    _validate_mod_version(mod.get("version"), expected_version, "mcmod.info")
    if not mod.get("mcversion"):
        raise VerificationError("mcmod.info is missing mcversion")
    mixin_count = _validate_mixins(archive, _mixin_configs(archive, []))
    return JarResult(label, "forge-classic", mixin_count, 0)


def verify_jar_bytes(
    data: bytes,
    label: str,
    expected_version: str | None = None,
    expected_class_major: int | None = None,
    verify_class_crc: bool = False,
) -> JarResult:
    if expected_version is None:
        expected_version = _expected_release_version(label)
    if expected_class_major is None:
        expected_class_major = _expected_class_major(label)
    try:
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            _validate_archive_paths(archive)
            _validate_class_versions(archive, expected_class_major, verify_class_crc)
            names = set(archive.namelist())
            if "fabric.mod.json" in names:
                return _validate_fabric(
                    archive, label, expected_version, expected_class_major, verify_class_crc
                )
            if "META-INF/mods.toml" in names:
                return _validate_forge(
                    archive, label, "META-INF/mods.toml", expected_version
                )
            if "META-INF/neoforge.mods.toml" in names:
                return _validate_forge(
                    archive, label, "META-INF/neoforge.mods.toml", expected_version
                )
            if "mcmod.info" in names:
                return _validate_classic_forge(archive, label, expected_version)
            raise VerificationError("unrecognized mod metadata")
    except VerificationError:
        raise
    except (zipfile.BadZipFile, zlib.error, NotImplementedError, RuntimeError) as error:
        # zipfile 對「加密的 entry」「不支援的壓縮方法」「CRC 錯誤」丟的是 RuntimeError／
        # zlib.error／NotImplementedError。只捕捉 BadZipFile 會讓這些情況以 Python traceback 結束，
        # 而 48 顆 × 數千個 entry 的驗證最需要的正是「哪一顆的哪個 entry」。
        # CRC 錯誤只在真的讀到 EOF 的 entry 上才會出現：中繼資料檔與授權檔走完整讀取，`.class`
        # 只在 --verify-class-crc 下如此（預設串流讀 8 bytes，完整性由 --checksum-file 的 SHA-256
        # 負責，見 _validate_class_versions 的說明）。
        raise VerificationError(f"invalid ZIP/JAR {label}: {error}") from error


def _split_parts(path: Path) -> list[Path]:
    parts = sorted(path.parent.glob(f"{path.name}.part-*"))
    if path.is_file() and parts:
        raise VerificationError(f"both assembled JAR and split parts are present: {path}")
    if not parts:
        return []
    if path.suffix.lower() != ".jar":
        raise VerificationError(f"split parts are only supported for JARs: {path}")
    if len(parts) < 2:
        raise VerificationError(f"split JAR requires at least two parts: {path}")
    for index, part in enumerate(parts):
        match = PART_PATTERN.match(part.name)
        expected = part_suffix(index)
        if not match or match.group("jar") != path.name or match.group("suffix") != expected:
            raise VerificationError(
                f"split JAR parts must be contiguous from part-aa: {path}"
            )
        if not part.is_file():
            raise VerificationError(f"split JAR part is not a file: {part}")
    # The 600 KiB threshold in AGENTS.md had no check behind it: only the names were verified, so a
    # threshold typo produced hundreds of tiny parts that still assembled to the right SHA-256.
    # A logical JAR is split only when it is larger than PART_SIZE, and then every leading part must
    # be full-size. Checking the size gate itself is what makes "a 500 KB JAR cut into 500 one-KB
    # parts" fail instead of silently bloating downloads/ with hundreds of files.
    total_size = sum(part.stat().st_size for part in parts)
    if total_size <= PART_SIZE:
        raise VerificationError(
            f"split JAR is not larger than {PART_SIZE} bytes, it must not be split: {path}"
        )
    for part in parts[:-1]:
        size = part.stat().st_size
        if size != PART_SIZE:
            raise VerificationError(
                f"split JAR part has an unexpected size: {part.name} ({size} != {PART_SIZE})"
            )
    return parts


def _read_file_or_split_jar(path: Path) -> bytes:
    parts = _split_parts(path)
    if path.is_file():
        return path.read_bytes()
    if parts:
        return b"".join(part.read_bytes() for part in parts)
    raise VerificationError(f"checksum target is missing: {path}")


def verify_jar(path: Path, verify_class_crc: bool = False) -> JarResult:
    try:
        return verify_jar_bytes(
            _read_file_or_split_jar(path), str(path), verify_class_crc=verify_class_crc
        )
    except OSError as error:
        raise VerificationError(f"could not read JAR: {error}") from error


def verify_checksums(checksum_file: Path, require_complete: bool) -> int:
    expected: dict[Path, str] = {}
    checksum_root = checksum_file.parent.resolve()
    for number, raw_line in enumerate(
        checksum_file.read_text(encoding="utf-8-sig").splitlines(), 1
    ):
        if not raw_line.strip():
            continue
        match = SHA256_LINE.match(raw_line)
        if not match:
            raise VerificationError(f"invalid checksum line {number}: {raw_line}")
        path = (checksum_file.parent / match.group(2)).resolve()
        if path.parent != checksum_root:
            raise VerificationError(f"checksum target escapes release directory: {path}")
        if path in expected:
            raise VerificationError(f"duplicate checksum target: {path.name}")
        expected[path] = match.group(1).lower()
    for path, digest in expected.items():
        actual = hashlib.sha256(_read_file_or_split_jar(path)).hexdigest()
        if actual != digest:
            raise VerificationError(f"checksum mismatch for {path.name}: {actual} != {digest}")
    if require_complete:
        jars = {path.resolve() for path in checksum_file.parent.glob("*.jar")}
        for part in checksum_file.parent.glob("*.jar.part-*"):
            match = PART_PATTERN.match(part.name)
            if not match:
                raise VerificationError(f"invalid split JAR part name: {part.name}")
            jars.add((part.parent / match.group("jar")).resolve())
        for jar in jars:
            _split_parts(jar)
        # 每一行「不是分片」的 manifest 項目都必須對應一顆邏輯 JAR。只認 suffix == ".jar" 會讓
        # manifest 同時記錄 x.jar 與 x.jar.part-aa 時靜默通過（x.jar.part-aa 那行被丟掉、兩邊
        # 剛好相等），而 SHA256SUMS.txt 是 publish-release 與使用者驗證下載的唯一依據。
        split_lines = sorted(
            path.name for path in expected if PART_PATTERN.match(path.name)
        )
        if split_lines:
            raise VerificationError(
                "checksum manifest records split parts instead of logical JARs: "
                + ", ".join(split_lines)
            )
        checked_jars = {path for path in expected if PART_PATTERN.match(path.name) is None}
        if jars != checked_jars:
            missing = sorted(path.name for path in jars - checked_jars)
            extra = sorted(path.name for path in checked_jars - jars)
            raise VerificationError(
                f"checksum manifest coverage differs; missing={missing}, extra={extra}"
            )
    return len(expected)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jars", nargs="*", type=Path)
    parser.add_argument("--checksum-file", type=Path)
    parser.add_argument("--require-complete-checksums", action="store_true")
    parser.add_argument(
        "--verify-class-crc",
        action="store_true",
        help=(
            "read every .class entry in full so zipfile checks its CRC32; without it the header "
            "check streams 8 bytes per entry and integrity relies on --checksum-file"
        ),
    )
    args = parser.parse_args(argv)
    if not args.jars and not args.checksum_file:
        parser.error("provide at least one JAR or --checksum-file")

    try:
        checksum_count = 0
        if args.checksum_file:
            checksum_count = verify_checksums(
                args.checksum_file, args.require_complete_checksums
            )
        for jar in args.jars:
            result = verify_jar(jar, args.verify_class_crc)
            print(
                f"OK {result.loader:13} mixins={result.mixins:2} "
                f"nested={result.nested:2} {result.label}"
            )
        print(f"Verified {len(args.jars)} JARs and {checksum_count} checksums")
        return 0
    except (OSError, VerificationError) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
