"""affected-targets.py 的行為測試。

#221 的 build.yml 不再有靜態矩陣：plan 依事件與變更路徑呼叫這支腳本，只有受影響的目標會開
job。這支測試釘住三件事：文件／網站／下載不建置、共用層與跨載入器重用寧可多建、以及空矩陣
必須輸出合法的哨兵讓 job 層級 if 可以整批略過（count 仍為 0）。
"""

import contextlib
import importlib.util
import io
import json
import pathlib
import tempfile
import unittest

CI_DIR = pathlib.Path(__file__).resolve().parent
SCRIPT = CI_DIR / "affected-targets.py"
TARGETS = CI_DIR / "build-targets.json"


def load_module():
    spec = importlib.util.spec_from_file_location("affected_targets", SCRIPT)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


class AffectedTargetsTest(unittest.TestCase):
    def setUp(self):
        self.module = load_module()
        self.groups = self.module.load_groups(TARGETS)
        self.all_names = self.module.names_of(self.groups, "platform", "legacy")

    def selected(self, *paths):
        return self.module.affected_names(list(paths), self.groups)

    def test_docs_website_downloads_and_markdown_build_nothing(self):
        self.assertEqual(set(), self.selected(
            "docs/agent/CI.md",
            "README.md",
            "CHANGELOG.md",
            "AGENTS.md",
            "SECURITY.md",
            "website/app/page.tsx",
            "downloads/1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-fabric-all.jar",
            "platforms/neoforge/README.md",
            ".gitignore",
        ))

    def test_license_and_third_party_notice_build_every_target(self):
        for path in ("LICENSE", "docs/en/THIRD_PARTY_OFFLINE.md"):
            with self.subTest(path=path):
                self.assertEqual(self.all_names, self.selected(path))

    def test_shared_layers_and_unrecognised_paths_build_every_target(self):
        for path in (
            "translator-core/src/main/java/org/universaltranslator/core/UserAgent.java",
            "build.gradle",
            "settings.gradle",
            "gradle.properties",
            "gradle/jar-contents.gradle",
            "gradlew",
            ".github/workflows/build.yml",
            ".github/actions/gradle-build/action.yml",
            "scripts/ci/build-targets.json",
            "platforms/new-loader/1.0/src/Main.java",
            "platforms/shared/lang/json/assets/universal_translator/lang/en_us.json",
            "unknown-root-file.txt",
        ):
            with self.subTest(path=path):
                self.assertEqual(self.all_names, self.selected(path))

    def test_forge_26_tree_only_builds_forge_26_targets(self):
        expected = {
            "forge-26.1.1", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1",
        }
        self.assertEqual(expected, self.selected("platforms/forge/26.x/shared/common/src/main/java/X.java"))
        self.assertEqual(expected, self.selected("platforms/forge/26.x/shared.gradle"))

    def test_the_shared_client_builds_every_loader_from_1_20_on(self):
        clients = {
            "fabric-1.20.x", "fabric-1.20.1", "forge-1.20.1", "neoforge-1.20.1",
            "fabric-1.21.x", "fabric-26.x",
            "forge-1.21.1", "forge-1.21.7", "forge-1.21.9", "forge-1.21.11",
            "neoforge-1.21.1", "neoforge-1.21.3", "neoforge-1.21.11",
            "forge-26.1.1", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1",
        }
        for path in (
            "platforms/shared/client/common/src/main/java/X.java",
            "platforms/shared/client/api/26.4/src/main/java/X.java",
            "platforms/shared/client/sources.gradle",
            "platforms/shared/client/layers.gradle",
        ):
            with self.subTest(path=path):
                self.assertEqual(clients, self.selected(path))
        fabric = {name for name in self.all_names if name.startswith("fabric-")}
        for path in (
            "platforms/fabric/shared/base/src/main/java/X.java",
            "platforms/fabric/shared/common/src/client/java/X.java",
            "platforms/fabric/shared/settings/modern/src/main/java/X.java",
        ):
            with self.subTest(path=path):
                self.assertEqual(fabric | clients, self.selected(path))

    def test_forge_1_21_tree_builds_forge_and_neoforge_1_21_targets(self):
        expected = {
            "forge-1.21.1", "forge-1.21.7", "forge-1.21.9", "forge-1.21.11",
            "neoforge-1.21.1", "neoforge-1.21.3", "neoforge-1.21.11",
        }
        self.assertEqual(expected, self.selected("platforms/forge/1.21/shared/common/src/main/java/X.java"))

    def test_forge_modern_1_20_1_is_shared_with_neoforge_1_20_1(self):
        self.assertEqual(
            {"forge-1.20.1", "neoforge-1.20.1"},
            self.selected("platforms/forge/modern/1.20.1/build.gradle"),
        )
        self.assertEqual({"forge-1.16.5"}, self.selected("platforms/forge/modern/1.16.5/src/main/java/X.java"))
        self.assertEqual({"forge-1.18.2"}, self.selected("platforms/forge/modern/1.18.2/src/main/java/X.java"))
        self.assertEqual({"forge-1.19.2"}, self.selected("platforms/forge/modern/1.19.2/src/main/java/X.java"))
        self.assertEqual(
            {"forge-1.16.5", "forge-1.18.2", "forge-1.19.2", "forge-1.20.1", "neoforge-1.20.1"},
            self.selected("platforms/forge/modern/shared/common/src/main/java/X.java"),
        )

    def test_forge_shared_builds_every_forge_and_neoforge_target(self):
        expected = {
            name for name in self.all_names
            if name.startswith("forge-") or name.startswith("neoforge-")
        }
        for path in (
            "platforms/forge/shared/screens/1.18.2-1.19.2/src/main/java/X.java",
            "platforms/forge/shared/entrypoints/1.20.1/src/main/java/X.java",
            "platforms/forge/shared/mixins/1.20.1/src/main/resources/x.mixins.json",
            "platforms/forge/shared.gradle",
        ):
            with self.subTest(path=path):
                self.assertEqual(expected, self.selected(path))

    def test_forge_standalone_legacy_has_no_build_yml_target(self):
        self.assertEqual(set(), self.selected("platforms/forge/legacy/1.8.9/build.gradle"))
        self.assertEqual(set(), self.selected("platforms/forge/legacy/1.12.2/build.gradle"))

    def test_neoforge_trees_and_shared_layers(self):
        self.assertEqual({"neoforge-1.20.1"}, self.selected("platforms/neoforge/1.20.1/src/main/java/X.java"))
        self.assertEqual(
            {"neoforge-1.21.1", "neoforge-1.21.3", "neoforge-1.21.11"},
            self.selected("platforms/neoforge/1.21/versions/1.21.1/build.gradle"),
        )
        self.assertEqual(set(), self.selected("platforms/neoforge/1.20/versions/1.20.4/build.gradle"))
        self.assertEqual(set(), self.selected("platforms/neoforge/26.x/versions/26.2/build.gradle"))
        neo = {name for name in self.all_names if name.startswith("neoforge-")}
        self.assertEqual(neo, self.selected("platforms/neoforge/shared/entrypoints/1.21-26.4/src/main/java/X.java"))
        self.assertEqual(neo, self.selected("platforms/neoforge/shared.gradle"))

    def test_fabric_version_trees(self):
        cases = {
            "platforms/fabric/1.16/versions/1.16.5/src/main/java/X.java": {"fabric-1.16.x", "fabric-1.16.5"},
            "platforms/fabric/1.17-1.18/shared/common/src/main/java/X.java": {"fabric-1.17-1.18.x"},
            "platforms/fabric/1.19/versions/1.19.2/src/main/java/X.java": {"fabric-1.19.x", "fabric-1.19.2"},
            "platforms/fabric/1.20/versions/1.20.1/src/main/java/X.java": {"fabric-1.20.x", "fabric-1.20.1"},
            "platforms/fabric/1.21/shared/common/src/main/java/X.java": {"fabric-1.21.x"},
            "platforms/fabric/shared/client-1.20-26.x/client.gradle": {
                "fabric-1.20.x", "fabric-1.20.1", "fabric-1.21.x", "fabric-26.x",
            },
            "platforms/fabric/26.x/shared/common/src/client/java/X.java": {"fabric-26.x"},
            "platforms/fabric/1.13/shared/common/src/main/java/X.java": set(),
            "platforms/fabric/1.14-1.15/shared/common/src/main/java/X.java": set(),
            "platforms/fabric/1.0-1.8/shared/common/src/main/java/X.java": set(),
            "platforms/fabric/1.8-1.12/shared/common/src/main/java/X.java": set(),
        }
        for path, expected in cases.items():
            with self.subTest(path=path):
                self.assertEqual(expected, self.selected(path))
        fabric = {name for name in self.all_names if name.startswith("fabric-")}
        for path in (
            "platforms/fabric/shared/hud-indicator/src/client/java/X.java",
            "platforms/fabric/legacy/shared/common/src/main/java/X.java",
            "platforms/fabric/modmenu/modmenu.gradle",
            "platforms/fabric/bundles/shared-test/src/test/java/X.java",
        ):
            with self.subTest(path=path):
                self.assertEqual(fabric, self.selected(path))

    def test_multiple_paths_union_their_targets(self):
        selected = self.selected(
            "docs/agent/CI.md",
            "platforms/forge/26.x/a.java",
            "platforms/fabric/1.21/a.java",
        )
        self.assertEqual(
            {"forge-26.1.1", "forge-26.2", "forge-26.3", "forge-26.4", "forge-26.4.1", "fabric-1.21.x"},
            selected,
        )

    def test_empty_change_information_falls_back_to_everything(self):
        self.assertEqual(self.all_names, self.module.affected_names([], self.groups))
        self.assertEqual(self.all_names, self.module.affected_names(["", "  "], self.groups))

    def test_requested_mode_accepts_targets_and_keywords(self):
        legacy = self.module.names_of(self.groups, "legacy")
        self.assertEqual({"fabric-1.21.x"}, self.module.resolve_requested("fabric-1.21.x", self.groups))
        self.assertEqual(
            {"fabric-1.21.x"} | legacy,
            self.module.resolve_requested(" fabric-1.21.x , legacy ", self.groups),
        )
        self.assertEqual(set(), self.module.resolve_requested("release", self.groups))
        self.assertEqual(self.all_names, self.module.resolve_requested("", self.groups))
        self.assertEqual(self.all_names, self.module.select_names(self.groups, "all"))
        with self.assertRaises(ValueError):
            self.module.resolve_requested("fabric-9.99.x", self.groups)
        with self.assertRaises(ValueError):
            self.module.resolve_requested(",,", self.groups)

    def test_outputs_are_exact_projections_and_use_sentinels_only_when_empty(self):
        full = self.module.build_outputs(self.groups, self.all_names)
        self.assertEqual(str(len(self.groups["platform"])), full["platform_count"])
        self.assertEqual(str(len(self.groups["legacy"])), full["legacy_count"])
        self.assertEqual(self.groups["platform"], json.loads(full["platform_matrix"])["include"])
        self.assertEqual(self.groups["legacy"], json.loads(full["legacy_matrix"])["include"])

        partial = self.module.build_outputs(self.groups, {"fabric-1.21.x"})
        self.assertEqual("1", partial["platform_count"])
        self.assertEqual("0", partial["legacy_count"])
        self.assertEqual(
            [{"target": "fabric-1.21.x", "java": "21", "bundle": True}],
            json.loads(partial["platform_matrix"])["include"],
        )
        legacy_matrix = json.loads(partial["legacy_matrix"])["include"]
        self.assertEqual([{"target": "none", "java": "21"}], legacy_matrix)

        empty = self.module.build_outputs(self.groups, set())
        self.assertEqual("0", empty["platform_count"])
        self.assertEqual("0", empty["legacy_count"])
        self.assertEqual([{"target": "none", "java": "21", "bundle": False}],
                         json.loads(empty["platform_matrix"])["include"])
        self.assertEqual([{"target": "none", "java": "21"}],
                         json.loads(empty["legacy_matrix"])["include"])

    def test_cli_writes_github_outputs_from_a_changed_paths_file(self):
        with tempfile.TemporaryDirectory() as temp:
            root = pathlib.Path(temp)
            paths = root / "paths.txt"
            paths.write_text("docs/agent/CI.md\nplatforms/fabric/1.21/shared/common/X.java\n", encoding="utf-8")
            output = root / "github-output.txt"
            stdout = io.StringIO()
            with contextlib.redirect_stdout(stdout):
                code = self.module.main([
                    "--groups", str(TARGETS),
                    "--mode", "changed",
                    "--paths-file", str(paths),
                    "--github-output", str(output),
                ])
            self.assertEqual(0, code)
            written = dict(line.split("=", 1) for line in output.read_text(encoding="utf-8").splitlines())
            self.assertEqual("1", written["platform_count"])
            self.assertEqual("0", written["legacy_count"])
            self.assertEqual(
                [{"target": "fabric-1.21.x", "java": "21", "bundle": True}],
                json.loads(written["platform_matrix"])["include"],
            )
            self.assertEqual([{"target": "none", "java": "21"}],
                             json.loads(written["legacy_matrix"])["include"])
            self.assertIn("本次建置 1 個目標", stdout.getvalue())

    def test_cli_reports_invalid_targets(self):
        stderr = io.StringIO()
        with contextlib.redirect_stderr(stderr):
            code = self.module.main(["--groups", str(TARGETS), "--mode", "requested", "--requested", "nope"])
        self.assertEqual(1, code)
        self.assertIn("::error::", stderr.getvalue())


if __name__ == "__main__":
    unittest.main()
