"""Fabric entrypoint 原始碼契約。

Fabric Loader 的 DefaultLanguageAdapter 以反射建立未指定 factory 的 entrypoint：
類別本身與無參數建構子都必須是 public。建構子若寫成 private，Loader 會在 client
entrypoint 階段丟出 IllegalAccessException，遊戲在初始化時就崩潰。這支測試直接讀
fabric.mod.json 與所有對應的 Java 副本，讓任何版本樹重新加入非公開建構子時，在 PR
必經的 core job 就失敗。
"""

import json
import os
import pathlib
import re
import unittest
from functools import lru_cache

ROOT = pathlib.Path(__file__).resolve().parents[2]
FABRIC = ROOT / "platforms" / "fabric"
CLIENT_ENTRYPOINT = "org.universaltranslator.fabric.UniversalTranslatorFabricClient"
MODMENU_ENTRYPOINT = "org.universaltranslator.fabric.ModMenuIntegration"
CLIENT_ROOT = FABRIC / "shared" / "client-1.13-26.x"
CLIENT_TEMPLATE = CLIENT_ROOT / "src" / "main" / "resources" / "fabric.mod.json"


@lru_cache(maxsize=1)
def _java_files():
    files = []
    for dirpath, dirnames, filenames in os.walk(FABRIC):
        dirnames[:] = [name for name in dirnames if name not in {"build", ".gradle"}]
        for filename in filenames:
            if filename.endswith(".java"):
                files.append(pathlib.Path(dirpath) / filename)
    return tuple(sorted(files))


def _metadata_files():
    files = []
    for dirpath, dirnames, filenames in os.walk(FABRIC):
        dirnames[:] = [name for name in dirnames if name not in {"build", ".gradle"}]
        if "fabric.mod.json" in filenames:
            files.append(pathlib.Path(dirpath) / "fabric.mod.json")
    return sorted(files)


def _declared_entrypoints():
    """回傳 {完整類別名: {宣告它的 fabric.mod.json 相對路徑, ...}}。"""
    declared = {}
    for path in _metadata_files():
        text = path.read_text(encoding="utf-8")
        if path == CLIENT_TEMPLATE:
            # client.gradle 只替 1.16.5 以上插入 modmenu 片段。片段本身寫在建置腳本裡，因此確認那裡
            # 真的宣告這個類別，再以同樣的宣告補進模板受檢。
            script = (CLIENT_ROOT / "client.gradle").read_text(encoding="utf-8")
            if f'"{MODMENU_ENTRYPOINT}"' not in script:
                raise AssertionError("client.gradle 沒有宣告 modmenu entrypoint")
            text = text.replace("${modmenuEntrypoint}", f', "modmenu": ["{MODMENU_ENTRYPOINT}"]')
            text = text.replace("${modmenuSuggestion}", "")
            # 1.16 以上才有這一段，片段同樣寫在 client.gradle。
            text = text.replace("${fabricApiDependency}", "")
        metadata = json.loads(text)
        for kind, values in metadata.get("entrypoints", {}).items():
            if not isinstance(values, list):
                raise AssertionError(f"{path.relative_to(ROOT)} 的 entrypoints.{kind} 不是陣列")
            for value in values:
                if not isinstance(value, str):
                    raise AssertionError(f"{path.relative_to(ROOT)} 的 entrypoints.{kind} 含非字串值")
                if "::" in value:
                    # 靜態 factory 由 Loader 呼叫指定成員，不經建構子。
                    continue
                declared.setdefault(value, set()).add(path.relative_to(ROOT).as_posix())
    return declared


def _sources_for(class_name):
    suffix = "/" + "/".join(class_name.split(".")) + ".java"
    return [path for path in _java_files() if path.as_posix().endswith(suffix)]


def _entrypoint_problems(source, simple_name):
    text = source.read_text(encoding="utf-8")
    declaration = re.search(
        r"(?m)^[ \t]*((?:(?:public|protected|private|abstract|final|static|strictfp|sealed|non-sealed)[ \t]+)*)"
        r"class[ \t]+" + re.escape(simple_name) + r"\b",
        text,
    )
    if declaration is None:
        return [f"找不到 {simple_name} 的類別宣告"]
    if not re.search(r"\bpublic\b", declaration.group(1)):
        return ["entrypoint 類別必須是 public"]

    constructors = re.findall(
        r"(?m)^[ \t]*(?:(public|protected|private)[ \t]+)?" + re.escape(simple_name)
        + r"[ \t]*\(([^)]*)\)[ \t]*(?:throws[^{]+)?\{",
        text,
    )
    if not constructors:
        # 沒有明示建構子時，Java 提供與 public 類別同權限的隱式無參數建構子。
        return []
    if any(access == "public" and not params.strip() for access, params in constructors):
        return []
    existing = ", ".join(
        f"{access or '套件可見'} ({' '.join(params.split())})" for access, params in constructors
    )
    return [f"缺少 public 無參數建構子；現有建構子：{existing}"]


class FabricEntrypointTest(unittest.TestCase):
    def test_declared_entrypoints_expose_public_no_arg_constructors(self):
        declared = _declared_entrypoints()
        self.assertIn(CLIENT_ENTRYPOINT, declared, "fabric.mod.json 沒有宣告 client entrypoint")
        self.assertIn(MODMENU_ENTRYPOINT, declared, "fabric.mod.json 沒有宣告 modmenu entrypoint")

        for class_name, metadata in sorted(declared.items()):
            simple_name = class_name.rsplit(".", 1)[-1]
            sources = _sources_for(class_name)
            self.assertTrue(sources, f"{class_name} 找不到對應的 Java 原始碼")
            for source in sources:
                relative = source.relative_to(ROOT).as_posix()
                with self.subTest(source=relative):
                    problems = _entrypoint_problems(source, simple_name)
                    self.assertFalse(
                        problems,
                        f"{relative} 是 {', '.join(sorted(metadata))} 宣告的 entrypoint，但 " + "；".join(problems),
                    )

    def test_every_client_and_modmenu_source_copy_is_checked(self):
        declared = _declared_entrypoints()
        checked = set()
        for class_name in declared:
            checked.update(_sources_for(class_name))

        for filename in ("UniversalTranslatorFabricClient.java", "ModMenuIntegration.java"):
            copies = [path for path in _java_files() if path.name == filename]
            self.assertTrue(copies, f"platforms/fabric 找不到任何 {filename}")
            uncovered = [
                path.relative_to(ROOT).as_posix() for path in copies if path not in checked
            ]
            self.assertEqual([], uncovered, f"這些 {filename} 副本未被 entrypoint 契約測試覆蓋")


if __name__ == "__main__":
    unittest.main()
