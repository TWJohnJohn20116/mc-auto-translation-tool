#!/usr/bin/env python3
"""Build a smaller set of directly installable release JARs."""

from __future__ import annotations

import argparse
import hashlib
import io
import json
import re
import shutil
import sys
import zipfile
from dataclasses import dataclass
from pathlib import Path

from release_layout import PART_PATTERN, part_suffix


ZIP_TIMESTAMP = (1980, 1, 1, 0, 0, 0)

#: ``ZipInfo.create_system`` 固定寫成 3（Unix）。``zipfile.ZipInfo.__init__`` 會依
#: ``sys.platform`` 給值：Windows 給 0、其餘平台給 3，而這個值會進每個 local header 與
#: central directory，所以同一批輸入在本機（Windows）與 CI（ubuntu-24.04）會產生不同位元組、
#: 不同 SHA-256，讓「發布資產可重現」無法驗證。選 3 而不是 0 是因為驗證與發布都在 Linux 上
#: 進行（既有 downloads/<version> 的產物就是 create_system=3 的結果），這條設定只是把
#: 「跑在哪台機器」從輸出裡拿掉，不會改變 CI 產生的位元組。
ZIP_CREATE_SYSTEM = 3

#: 檔案與目錄的 Unix 權限位，寫進 ``external_attr`` 的高 16 位。
ZIP_FILE_ATTR = 0o100644 << 16
ZIP_DIR_ATTR = 0o40755 << 16


def _entry_attr(name: str) -> int:
    return ZIP_DIR_ATTR if name.endswith("/") else ZIP_FILE_ATTR


class PreparationError(RuntimeError):
    pass


#: 可安裝資產清單的檔名。網站測試以 `downloads/<版本>/release-assets.txt` 為可安裝檔名的權威。
MANIFEST_NAME = "release-assets.txt"


def installable_manifest(names) -> str:
    """`release-assets.txt` 的內容：可安裝檔名排序後一行一個。

    「可直接安裝」的檔名包含發布階段合併出來的（fabric-all、各個 Forge 與 NeoForge 家族）
    與其餘未合併的目標；這份清單是「文件 ↔ 真實資產」比對的唯一真憑實據；沒有它，四邊一起漂移也照樣全綠。
    """
    return "".join(f"{name}\n" for name in sorted(names))


@dataclass(frozen=True)
class ReleaseFamily:
    """一個發布階段合併的家族：成員各一顆原始 JAR，共用同一份 payload。

    `members` 同時是「這個家族真的有實作的 Minecraft 版本」——`prepare_release` 要求每個成員
    都提供一顆 JAR，缺一個就失敗。因此宣告給 Minecraft 的依賴範圍直接由它推導（見
    `minecraft_version_range`），不再另存一份手寫的 `versionRange` 字串：那第二份真相就是
    「宣告放行、實際沒有實作」的來源。

    `loader` 決定要讀寫哪一種 metadata：Forge 只改 Minecraft 範圍，沿用最低成員的
    `loaderVersion` 與開放上界的 `forge` 相依範圍；NeoForge 的 `neoforge` 相依範圍有上界，
    必須改成所有成員原始範圍的聯集，否則合併後在較新的成員版本上會被自己的 metadata 擋下。
    """

    loader: str
    members: tuple[str, ...]
    output_range: str

    @property
    def minecraft_version_range(self) -> str:
        """只宣告真正有實作的版本：每個版本一個精確 restriction 的聯集。

        為什麼不用連續區間（原本的 `[1.21,1.21.6)`）：`platforms/forge/1.21/versions/` 沒有
        1.21.2 的目錄，那個版本也沒有 JAR。連續區間會讓 1.21.2 通過依賴檢查，
        玩家裝上去之後才在載入 mixin／位元組碼時失敗——錯誤被延後到最難診斷的地方。
        聯集語法（逗號分隔多個 restriction）是 Maven `VersionRange` 的標準寫法，
        驗證端 `verify_release_jars.py` 會逐段要求「上下界都在」，所以不會退化成無界宣告。
        """
        return _minecraft_dependency_range(self.members)


def _minecraft_dependency_range(versions: tuple[str, ...]) -> str:
    ordered = sorted(versions, key=_version_key)
    return ",".join(f"[{version},{version}]" for version in ordered)


LOADER_LABELS = {"forge": "Forge", "neoforge": "NeoForge"}

FORGE_FAMILIES = (
    # 切點就是遊戲 API 變動的版本：1.21.2 的 GUI 渲染、1.21.5 的渲染管線、1.21.6 的 HUD、
    # 1.21.9 的輸入事件、1.21.11 的識別碼。範圍跨過切點的兩版 payload 必然不同。
    # Forge 沒有 1.21.2，所以 1.21.1 之後直接接 1.21.3。
    ReleaseFamily("forge", ("1.21", "1.21.1"), "1.21-1.21.1"),
    ReleaseFamily("forge", ("1.21.3", "1.21.4"), "1.21.3-1.21.4"),
    ReleaseFamily("forge", ("1.21.6", "1.21.7", "1.21.8"), "1.21.6-1.21.8"),
    ReleaseFamily("forge", ("1.21.9", "1.21.10"), "1.21.9-1.21.10"),
    ReleaseFamily("forge", ("26.1", "26.1.1", "26.1.2"), "26.1-26.1.2"),
    # 26.4.1 是 26.4 的熱修復，payload 相同；兩版共用一顆，依賴範圍仍精確列出兩個版本。
    ReleaseFamily("forge", ("26.4", "26.4.1"), "26.4-26.4.1"),
)

# NeoForge 只在排除 metadata 後 payload 逐 entry 相同時才合併；以下每組都是這樣驗出來的。
# 1.20.1、1.20.4、1.20.6、1.21.5、1.21.11、26.2、26.3 的位元組不同（或 API 層不同），保持各自一顆。
NEOFORGE_FAMILIES = (
    ReleaseFamily("neoforge", ("1.21", "1.21.1"), "1.21-1.21.1"),
    ReleaseFamily("neoforge", ("1.21.2", "1.21.3", "1.21.4"), "1.21.2-1.21.4"),
    ReleaseFamily("neoforge", ("1.21.6", "1.21.7", "1.21.8"), "1.21.6-1.21.8"),
    ReleaseFamily("neoforge", ("1.21.9", "1.21.10"), "1.21.9-1.21.10"),
    ReleaseFamily("neoforge", ("26.1", "26.1.1", "26.1.2"), "26.1-26.1.2"),
    ReleaseFamily("neoforge", ("26.4", "26.4.1"), "26.4-26.4.1"),
)

FAMILIES_BY_LOADER = {
    "forge": FORGE_FAMILIES,
    "neoforge": NEOFORGE_FAMILIES,
}


def _split_parts(jar: Path) -> list[Path]:
    parts = sorted(jar.parent.glob(f"{jar.name}.part-*"))
    if jar.is_file() and parts:
        raise PreparationError(f"both assembled JAR and split parts are present: {jar}")
    if not parts:
        return []
    if len(parts) < 2:
        raise PreparationError(f"split JAR requires at least two parts: {jar}")
    for index, part in enumerate(parts):
        match = PART_PATTERN.match(part.name)
        if (
            not match
            or match.group("jar") != jar.name
            or match.group("suffix") != part_suffix(index)
        ):
            raise PreparationError(f"split JAR parts must be contiguous from part-aa: {jar}")
    return parts


def _read_jar(jar: Path) -> bytes:
    parts = _split_parts(jar)
    if jar.is_file():
        return jar.read_bytes()
    if parts:
        return b"".join(part.read_bytes() for part in parts)
    raise PreparationError(f"release JAR is missing: {jar}")


def discover_jars(release_dir: Path) -> dict[str, tuple[Path, bytes]]:
    logical = {path.resolve() for path in release_dir.glob("*.jar")}
    for part in release_dir.glob("*.jar.part-*"):
        match = PART_PATTERN.match(part.name)
        if not match:
            raise PreparationError(f"invalid split JAR part name: {part.name}")
        logical.add((part.parent / match.group("jar")).resolve())
    # 用排序後的順序而不是 set 的迭代序：Path 的雜湊取決於字串雜湊（每個進程隨機），於是
    # _fabric_implementations 遇到重複版本時丟哪一顆、unmerged_forge_groups 印 NOTE 的順序、
    # forge_by_version 被同名覆蓋時保留哪一顆都會隨 PYTHONHASHSEED 變動。
    result = {path.name: (path, _read_jar(path)) for path in sorted(logical)}
    if not result:
        raise PreparationError(f"no release JARs found in {release_dir}")
    return result


def _zip_entry(archive: zipfile.ZipFile, name: str, data: bytes) -> None:
    info = zipfile.ZipInfo(name, ZIP_TIMESTAMP)
    info.create_system = ZIP_CREATE_SYSTEM
    info.compress_type = zipfile.ZIP_DEFLATED
    info.external_attr = _entry_attr(name)
    archive.writestr(info, data, compresslevel=9)


def _minecraft_versions(metadata: dict) -> list[str]:
    depends = metadata.get("depends", {})
    minecraft = depends.get("minecraft") if isinstance(depends, dict) else None
    if isinstance(minecraft, str):
        return [minecraft]
    if isinstance(minecraft, list) and all(isinstance(item, str) for item in minecraft):
        return minecraft
    raise PreparationError("Fabric metadata has no concrete Minecraft dependency")


def _fabric_implementations(
    jars: dict[str, tuple[Path, bytes]]
) -> tuple[dict[str, bytes], set[str]]:
    implementations: dict[str, bytes] = {}
    consumed: set[str] = set()
    for name, (_, data) in jars.items():
        if not name.lower().endswith("-fabric.jar"):
            continue
        consumed.add(name)
        try:
            with zipfile.ZipFile(io.BytesIO(data)) as archive:
                metadata = json.loads(archive.read("fabric.mod.json"))
                nested = metadata.get("jars", [])
                if nested:
                    for item in nested:
                        nested_name = item.get("file") if isinstance(item, dict) else None
                        if not isinstance(nested_name, str):
                            raise PreparationError(f"invalid nested Fabric JAR in {name}")
                        nested_data = archive.read(nested_name)
                        with zipfile.ZipFile(io.BytesIO(nested_data)) as nested_archive:
                            nested_metadata = json.loads(nested_archive.read("fabric.mod.json"))
                        versions = _minecraft_versions(nested_metadata)
                        if len(versions) != 1:
                            raise PreparationError(f"nested Fabric JAR is not exact-version: {nested_name}")
                        version = versions[0]
                        if version in implementations:
                            raise PreparationError(f"duplicate Fabric implementation for {version}")
                        implementations[version] = nested_data
                else:
                    versions = _minecraft_versions(metadata)
                    if len(versions) != 1:
                        raise PreparationError(f"Fabric JAR is not exact-version: {name}")
                    version = versions[0]
                    if version in implementations:
                        raise PreparationError(f"duplicate Fabric implementation for {version}")
                    implementations[version] = data
        except (KeyError, json.JSONDecodeError, zipfile.BadZipFile) as error:
            raise PreparationError(f"invalid Fabric JAR {name}: {error}") from error
    if not implementations:
        raise PreparationError("release contains no Fabric implementations")
    return implementations, consumed


def _version_key(version: str) -> tuple[int, ...]:
    try:
        return tuple(int(part) for part in version.split("."))
    except ValueError as error:
        raise PreparationError(f"unsupported Minecraft version: {version}") from error


def _stored_jar(data: bytes) -> bytes:
    with zipfile.ZipFile(io.BytesIO(data)) as src:
        output = io.BytesIO()
        with zipfile.ZipFile(output, "w", compression=zipfile.ZIP_STORED) as dst:
            for item in src.infolist():
                info = zipfile.ZipInfo(item.filename, ZIP_TIMESTAMP)
                # 這裡刻意不複製 item.external_attr：來源 JAR 若是在 Windows 上建置的，
                # 那 16 位就是 0，同一份 payload 會因此得到不同的位元組。改成依檔名推導固定
                # 的 Unix 權限位，嵌套 JAR 的 entry 屬性就只取決於它的名字。
                info.create_system = ZIP_CREATE_SYSTEM
                info.compress_type = zipfile.ZIP_STORED
                info.external_attr = _entry_attr(item.filename)
                dst.writestr(info, src.read(item.filename))
        return output.getvalue()


def _build_fabric_all(version: str, implementations: dict[str, bytes]) -> bytes:
    versions = sorted(implementations, key=_version_key)
    metadata = {
        "schemaVersion": 1,
        "id": "universal_translator_all_fabric_bundle",
        "version": version,
        "name": "MC Auto Translation Tool - All Fabric Versions",
        "description": "Selects the exact Universal Translator implementation for this Minecraft version.",
        "authors": ["我小张7272635"],
        "contact": {"sources": "https://github.com/TWJohnJohn20116/mc-auto-translation-tool"},
        "license": "MIT",
        "environment": "client",
        "jars": [
            {"file": f"META-INF/jars/universal-translator-{item}.jar"}
            for item in versions
        ],
        "depends": {
            "fabricloader": ">=0.19.3",
            "minecraft": versions,
            "java": ">=8",
            "universal_translator": "*",
        },
    }
    output = io.BytesIO()
    with zipfile.ZipFile(output, "w") as archive:
        _zip_entry(
            archive,
            "fabric.mod.json",
            (json.dumps(metadata, ensure_ascii=False, indent=2) + "\n").encode("utf-8"),
        )
        _zip_entry(
            archive,
            "LICENSE_universal_translator_bundle",
            (Path(__file__).resolve().parent.parent / "LICENSE").read_bytes(),
        )
        _zip_entry(
            archive,
            "THIRD_PARTY_OFFLINE.md",
            (
                Path(__file__).resolve().parent.parent
                / "docs/en/THIRD_PARTY_OFFLINE.md"
            ).read_bytes(),
        )
        for item in versions:
            _zip_entry(
                archive,
                f"META-INF/jars/universal-translator-{item}.jar",
                _stored_jar(implementations[item]),
            )
    return output.getvalue()


def _loader_version_from_name(
    name: str, release_version: str, loader: str
) -> str | None:
    prefix = f"MCAutoTranslationTool-{release_version}-mc"
    suffix = f"-{loader}.jar"
    if name.startswith(prefix) and name.endswith(suffix):
        return name[len(prefix) : -len(suffix)]
    return None


def _archive_files(data: bytes, exclude: set[str] | None = None) -> dict[str, bytes]:
    exclude = exclude or set()
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        return {
            name: archive.read(name)
            for name in archive.namelist()
            if not name.endswith("/") and name not in exclude
        }


#: NeoForge 1.20.2／1.20.4 的 FML 仍讀 mods.toml，較新的版本讀 neoforge.mods.toml；先找到的那一份
#: 就是這個成員的載入器 metadata。Forge 只有 mods.toml。
METADATA_PATHS = {
    "forge": ("META-INF/mods.toml",),
    "neoforge": ("META-INF/neoforge.mods.toml", "META-INF/mods.toml"),
}


def _optional_metadata_path(data: bytes, loader: str) -> str | None:
    """回傳載入器 metadata 的檔名；舊式 Forge（1.8.9／1.12.2 的 mcmod.info）沒有這種檔案。

    `_unmerged_groups` 會掃描所有未宣告的 JAR，包括不參與現代族群合併的舊式 Forge；那裡
    只需要「若有 metadata 就從 payload 比對中排除」，不能把缺少 `mods.toml` 當成錯誤。
    合併成員仍走 `_metadata_path`，缺少時直接失敗。
    """
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        names = set(archive.namelist())
    for candidate in METADATA_PATHS[loader]:
        if candidate in names:
            return candidate
    return None


def _metadata_path(data: bytes, loader: str) -> str:
    path = _optional_metadata_path(data, loader)
    if path is None:
        raise PreparationError(f"{loader} JAR has no loader metadata")
    return path


def _dependency_range(metadata: str, mod_id: str, label: str) -> str:
    match = re.search(
        r'\[\[dependencies\.universal_translator]](?:(?!\[\[).)*?'
        r'modId="' + re.escape(mod_id) + r'"(?:(?!\[\[).)*?versionRange="([^"]+)"',
        metadata,
        re.DOTALL,
    )
    if match is None:
        raise PreparationError(f"missing {mod_id} dependency in {label}")
    return match.group(1)


def _replace_dependency_range(
    metadata: str, mod_id: str, new_range: str, label: str
) -> str:
    dependency = re.compile(
        r'(\[\[dependencies\.universal_translator]](?:(?!\[\[).)*?'
        r'modId="' + re.escape(mod_id) + r'"(?:(?!\[\[).)*?versionRange=")([^"]+)(")',
        re.DOTALL,
    )
    metadata, count = dependency.subn(
        lambda match: match.group(1) + new_range + match.group(3),
        metadata,
        count=1,
    )
    if count != 1:
        raise PreparationError(f"missing {mod_id} dependency in {label}")
    return metadata


def _normalized_loader_metadata(metadata: str, loader: str) -> str:
    """把家族允許不同的版本欄位換成佔位符，其餘欄位必須逐字相同。

    只比對 payload 不夠：若某個成員的 metadata 還改了別的欄位（例如 description 或 mixin 清單），
    取第一位成員的內容會靜默丟掉那項差異。這裡要求 loaderVersion、載入器相依範圍與 Minecraft
    範圍以外的正文完全一致；只有真的被合併器改寫的欄位才允許不同。
    """
    normalized, count = re.subn(
        r'^(loaderVersion=")[^"]+(")',
        lambda match: match.group(1) + "<loaderVersion>" + match.group(2),
        metadata,
        count=1,
        flags=re.MULTILINE,
    )
    if count != 1:
        raise PreparationError(f"missing loaderVersion in {loader} metadata")
    dependent = "forge" if loader == "forge" else "neoforge"
    for mod_id in ("minecraft", dependent):
        normalized = _replace_dependency_range(
            normalized, mod_id, f"<{mod_id}>", f"{loader} metadata"
        )
    return normalized


def _build_family(
    release_version: str,
    family: ReleaseFamily,
    members: list[tuple[str, bytes]],
) -> tuple[str, bytes]:
    """把 payload 相同的成員合成一顆，並改寫宣告範圍。

    Forge 的 forge 相依範圍本來就是開放上界（[最低版本,)），所以沿用最低成員的
    loaderVersion 與 forge 範圍，只改 Minecraft 範圍（沿用既有已發布家族的做法）。
    NeoForge 的 neoforge 相依範圍有上界，例如 1.21 的 [21.0.167,21.1.0) 不接受 1.21.1 的
    21.1.248；因此這裡把每個成員的原始 neoforge 範圍串成 Maven restriction 聯集，讓每個成員
    原本允許的 NeoForge 版本仍然被允許，也不放行任何一個成員原本不接受的版本。
    loaderVersion 是各成員的 [N,) 下限，聯集等於 [min(N),)；這是 FML 實際能載入所有成員的範圍。
    """
    label = f"{LOADER_LABELS[family.loader]} family {family.output_range}"
    metadata_paths = [_metadata_path(data, family.loader) for _, data in members]
    if len(set(metadata_paths)) != 1:
        raise PreparationError(
            f"{label} mixes loader metadata files: {sorted(set(metadata_paths))}"
        )
    metadata_path = metadata_paths[0]
    payloads = [_archive_files(data, {metadata_path}) for _, data in members]
    if any(payload != payloads[0] for payload in payloads[1:]):
        changed = sorted(
            name
            for name in set().union(*(payload.keys() for payload in payloads))
            if len({payload.get(name) for payload in payloads}) > 1
        )
        raise PreparationError(f"{label} is not byte-compatible: {changed}")

    metadatas: list[str] = []
    for _, data in members:
        with zipfile.ZipFile(io.BytesIO(data)) as archive:
            metadatas.append(archive.read(metadata_path).decode("utf-8"))
    normalized = [_normalized_loader_metadata(text, family.loader) for text in metadatas]
    if any(text != normalized[0] for text in normalized[1:]):
        raise PreparationError(f"{label} metadata differs outside version ranges")

    metadata = metadatas[0]
    if family.loader == "forge":
        metadata = _replace_dependency_range(
            metadata, "minecraft", family.minecraft_version_range, label
        )
    else:
        loader_lower_bounds: list[int] = []
        for text in metadatas:
            match = re.search(r'^loaderVersion="([^"]+)"', text, re.MULTILINE)
            bound = re.fullmatch(r"\[(\d+),\)", match.group(1)) if match else None
            if bound is None:
                raise PreparationError(f"{label} has an unsupported loaderVersion")
            loader_lower_bounds.append(int(bound.group(1)))
        merged_loader_version = f"[{min(loader_lower_bounds)},)"
        metadata, count = re.subn(
            r'^(loaderVersion=")[^"]+(")',
            lambda match: match.group(1) + merged_loader_version + match.group(2),
            metadata,
            count=1,
            flags=re.MULTILINE,
        )
        if count != 1:
            raise PreparationError(f"missing loaderVersion in {label}")
        neoforge_ranges: list[str] = []
        for text in metadatas:
            dependency_range = _dependency_range(text, "neoforge", label)
            if dependency_range not in neoforge_ranges:
                neoforge_ranges.append(dependency_range)
        metadata = _replace_dependency_range(
            metadata, "neoforge", ",".join(neoforge_ranges), label
        )
        metadata = _replace_dependency_range(
            metadata, "minecraft", family.minecraft_version_range, label
        )

    output = io.BytesIO()
    with zipfile.ZipFile(io.BytesIO(members[0][1])) as source:
        with zipfile.ZipFile(output, "w") as target:
            for name in source.namelist():
                data = (
                    metadata.encode("utf-8")
                    if name == metadata_path
                    else source.read(name)
                )
                _zip_entry(target, name, data)
    name = (
        f"MCAutoTranslationTool-{release_version}-mc{family.output_range}-"
        f"{family.loader}.jar"
    )
    return name, output.getvalue()


def _unmerged_groups(
    jars: dict[str, tuple[Path, bytes]],
    release_version: str,
    loader: str,
    families: tuple[ReleaseFamily, ...],
) -> list[tuple[str, ...]]:
    declared = {member for family in families for member in family.members}
    payloads: dict[str, bytes] = {}
    for name, (_, data) in jars.items():
        version = _loader_version_from_name(name, release_version, loader)
        if version is None or version in declared:
            continue
        metadata_path = _optional_metadata_path(data, loader)
        entries = _archive_files(data, {metadata_path} if metadata_path else set())
        payloads[version] = repr(sorted(entries.items())).encode("utf-8")
    grouped: dict[bytes, list[str]] = {}
    for version, digest in payloads.items():
        grouped.setdefault(digest, []).append(version)
    return [
        tuple(sorted(group, key=_version_key))
        for group in grouped.values()
        if len(group) > 1
    ]


def unmerged_forge_groups(
    jars: dict[str, tuple[Path, bytes]], release_version: str
) -> list[tuple[str, ...]]:
    """Report Forge versions with identical payloads that no family merges together.

    Byte-identical payloads are the precondition `_build_family` enforces, so any
    such group outside `FORGE_FAMILIES` is a release JAR that could have been merged and
    was not. Declared families are excluded because they are already collapsed.
    """
    return _unmerged_groups(jars, release_version, "forge", FORGE_FAMILIES)


def unmerged_neoforge_groups(
    jars: dict[str, tuple[Path, bytes]], release_version: str
) -> list[tuple[str, ...]]:
    """Report NeoForge versions with identical payloads outside `NEOFORGE_FAMILIES`."""
    return _unmerged_groups(jars, release_version, "neoforge", NEOFORGE_FAMILIES)


def _logical_jar_names(release_dir: Path) -> list[str]:
    """`release_dir` 的邏輯 JAR 檔名（分片以 ``part-aa`` 還原成 ``*.jar``），不讀位元組。

    `discover_jars` 會把每顆 JAR 讀進記憶體（分片還要接起來），那是組裝資產才需要的成本；
    「有哪些可安裝檔名」只取決於檔名。
    """
    names = {path.name for path in release_dir.glob("*.jar")}
    for part in release_dir.glob("*.jar.part-*"):
        match = PART_PATTERN.match(part.name)
        if not match:
            raise PreparationError(f"invalid split JAR part name: {part.name}")
        names.add(match.group("jar"))
    if not names:
        raise PreparationError(f"no release JARs found in {release_dir}")
    # 分片本身的合法性（完整檔與分片並存、後綴不連續）用同一支檢查，只是不讀內容。
    for name in names:
        _split_parts(release_dir / name)
    return sorted(names)


def _names_by_version(names, version: str, loader: str) -> dict[str, str]:
    """載入器版本 → 檔名。兩個檔名指向同一個 Minecraft 版本是顯性錯誤。

    `prepare_release` 與 `--manifest-only` 都經過這裡：先前只有前者驗，於是清單會被一份比生產端
    寬的判定寫出來（`setdefault` 靜默取第一個檔名），而生產端對同一份佈局 raise 整個版本。
    """
    names_by_version: dict[str, str] = {}
    for name in names:
        item_version = _loader_version_from_name(name, version, loader)
        if not item_version:
            continue
        if item_version in names_by_version:
            raise PreparationError(
                f"duplicate {LOADER_LABELS[loader]} JAR for {item_version}: "
                f"{names_by_version[item_version]} and {name}"
            )
        names_by_version[item_version] = name
    return names_by_version


def installable_names(names, version: str) -> list[str]:
    """`downloads/<version>` 的邏輯檔名 → 可安裝檔名，不建置也不解壓任何 JAR。

    `prepare-release.yml` 只需要那份檔名清單，先前卻為它把整支腳本跑了一遍：54 顆 JAR 被完整
    解壓、`fabric-all.jar` 被重建，那份產物立刻被丟掉，同一個版本隨後又在 `build.yml` 與
    `publish-release.yml` 各重建一次。檔名只取決於 `downloads/<version>` 的檔名與
    `FAMILIES_BY_LOADER`（`FORGE_FAMILIES` 加 `NEOFORGE_FAMILIES`），所以用檔名推導出與
    `prepare_release` 相同的一組「可安裝」名稱——`prepare_release` 的輸出名稱也由這個函式決定，
    兩條入口只剩一份實作。
    """
    expected_prefix = f"MCAutoTranslationTool-{version}-"
    mismatched = sorted(name for name in names if not name.startswith(expected_prefix))
    if mismatched:
        raise PreparationError(
            "release JAR filename does not match version "
            f"{version}: {', '.join(mismatched)}"
        )
    fabric = [name for name in names if name.lower().endswith("-fabric.jar")]
    if not fabric:
        raise PreparationError("release contains no Fabric implementations")
    consumed = set(fabric)
    generated = [f"MCAutoTranslationTool-{version}-fabric-all.jar"]
    for loader, families in FAMILIES_BY_LOADER.items():
        names_by_version = _names_by_version(names, version, loader)
        for family in families:
            missing = [item for item in family.members if item not in names_by_version]
            if missing:
                raise PreparationError(
                    f"{LOADER_LABELS[loader]} family {family.output_range} is missing: "
                    + ", ".join(missing)
                )
            consumed.update(names_by_version[item] for item in family.members)
            generated.append(
                f"MCAutoTranslationTool-{version}-mc{family.output_range}-{loader}.jar"
            )
    return generated + [name for name in names if name not in consumed]


def list_installable(release_dir: Path, version: str) -> list[str]:
    """`installable_names` 的 I/O 版本：只列檔名、驗分片佈局，不讀任何位元組。"""
    release_dir = release_dir.resolve()
    if not release_dir.is_dir():
        raise PreparationError(f"release directory is missing: {release_dir}")
    return installable_names(_logical_jar_names(release_dir), version)


def _is_within(path: Path, parent: Path) -> bool:
    """Return True when `path` is `parent` itself or nested inside it.

    Uses `Path.parents` rather than `Path.is_relative_to` so the guard also holds on
    interpreters older than 3.9. Both operands are resolved by the caller, so a relative
    `..` cannot escape the comparison. A path on another drive (or another root) shares no
    parents with `parent` and therefore compares as "not inside": this function alone
    cannot prove a directory is safe, which is why `_validate_output_dir` also requires an
    explicitly allowed location.
    """
    return path == parent or parent in path.parents


def _validate_output_dir(output_dir: Path) -> None:
    """Refuse an output directory that a mistyped argument could point at repository content.

    The three release-directory guards below only describe how `output_dir` relates to
    `downloads/<version>`, so `--output-dir scripts`, `--output-dir docs`, `--output-dir .`
    and `--output-dir ..` all passed them and were then deleted by `shutil.rmtree` and
    refilled with the generated JARs.
    """
    if _is_within(output_dir, Path.cwd().resolve() / "build"):
        return
    # build/ 之外只接受「還不存在的新目錄」（CI 傳 $RUNNER_TEMP/release-assets）或上一次執行
    # 留下的資產集——後者以 SHA256SUMS.txt 認身分，那是這個工具唯一的產物簽名。
    if output_dir.exists() and not (output_dir / "SHA256SUMS.txt").is_file():
        raise PreparationError(
            "output directory exists and is not a previous asset set "
            f"(no SHA256SUMS.txt): {output_dir}"
        )


def prepare_release(
    release_dir: Path, output_dir: Path, version: str
) -> list[Path]:
    release_dir = release_dir.resolve()
    output_dir = output_dir.resolve()
    if not release_dir.is_dir():
        raise PreparationError(f"release directory is missing: {release_dir}")
    if release_dir == output_dir:
        raise PreparationError("output directory must differ from release directory")
    if _is_within(release_dir, output_dir):
        raise PreparationError(
            "output directory must not contain the release directory: "
            f"{output_dir} contains {release_dir}"
        )
    if _is_within(output_dir, release_dir):
        raise PreparationError(
            "output directory must not be inside the release directory: "
            f"{output_dir} is inside {release_dir}"
        )
    _validate_output_dir(output_dir)
    jars = discover_jars(release_dir)
    expected_prefix = f"MCAutoTranslationTool-{version}-"
    mismatched = sorted(name for name in jars if not name.startswith(expected_prefix))
    if mismatched:
        raise PreparationError(
            "release JAR filename does not match version "
            f"{version}: {', '.join(mismatched)}"
        )
    fabric, _ = _fabric_implementations(jars)

    for loader, families in FAMILIES_BY_LOADER.items():
        for group in _unmerged_groups(jars, version, loader, families):
            print(
                f"NOTE: {LOADER_LABELS[loader]} "
                + ", ".join(group)
                + " have identical payloads and could share one JAR",
                file=sys.stderr,
            )

    generated: dict[str, bytes] = {
        f"MCAutoTranslationTool-{version}-fabric-all.jar": _build_fabric_all(version, fabric)
    }

    for loader, families in FAMILIES_BY_LOADER.items():
        # 同名覆蓋會讓「這一版的 JAR 是哪一顆」取決於迭代序；規則在 `_names_by_version`
        # 一處（`--manifest-only` 走同一條），兩個檔名指向同一個 Minecraft 版本一律 raise。
        by_version: dict[str, tuple[str, bytes]] = {
            item_version: (name, jars[name][1])
            for item_version, name in _names_by_version(list(jars), version, loader).items()
        }
        for family in families:
            missing = [item for item in family.members if item not in by_version]
            if missing:
                raise PreparationError(
                    f"{LOADER_LABELS[loader]} family {family.output_range} is missing: "
                    + ", ".join(missing)
                )
            members = [by_version[item] for item in family.members]
            family_name, family_data = _build_family(version, family, members)
            generated[family_name] = family_data

    # 哪些檔名會變成資產只由 `installable_names` 決定（與 `--manifest-only` 同一份實作）；
    # 這裡只負責把「不是生成物」的那些換成原始位元組。
    for name in installable_names(list(jars), version):
        if name not in generated:
            generated[name] = jars[name][1]

    if output_dir.exists():
        shutil.rmtree(output_dir)
    output_dir.mkdir(parents=True)
    assets = []
    for name, data in sorted(generated.items()):
        path = output_dir / name
        path.write_bytes(data)
        assets.append(path)
    checksum = output_dir / "SHA256SUMS.txt"
    checksum.write_text(
        "".join(
            f"{hashlib.sha256(path.read_bytes()).hexdigest()}  {path.name}\n"
            for path in assets
        ),
        encoding="ascii",
        newline="\n",
    )
    # 「可直接安裝」的檔名包含發布階段合併出來的（fabric-all、各個 Forge 與 NeoForge 家族）與其餘未合併的目標；
    # 四份 README 與官網依賴這份由同一批產物推導的清單，讓文件與網站測試有一個真的產生者：
    # 沒有這份檔案時，任何「文件 ↔ 真實資產」的比對都只是文件自我一致。
    manifest = output_dir / MANIFEST_NAME
    manifest.write_text(
        installable_manifest(path.name for path in assets),
        encoding="ascii",
        newline="\n",
    )
    return [*assets, checksum, manifest]


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--release-dir", required=True, type=Path)
    parser.add_argument("--output-dir", type=Path)
    parser.add_argument("--version", required=True)
    parser.add_argument(
        "--manifest-only",
        action="store_true",
        help="只把 release-assets.txt 的內容印到 stdout：不建置、不解壓、不寫入任何 JAR",
    )
    args = parser.parse_args(argv)
    if not args.manifest_only and args.output_dir is None:
        parser.error("--output-dir is required unless --manifest-only is given")
    try:
        if args.manifest_only:
            sys.stdout.write(
                installable_manifest(list_installable(args.release_dir, args.version))
            )
            return 0
        assets = prepare_release(args.release_dir, args.output_dir, args.version)
        for asset in assets:
            print(f"Created {asset}")
        return 0
    except (OSError, PreparationError, zipfile.BadZipFile) as error:
        print(f"ERROR: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
