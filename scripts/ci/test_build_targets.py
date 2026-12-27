"""build.yml 的動態 matrix 必須由 scripts/ci/build-targets.json 投影而來。

#221 之後 `plan` 用這份 JSON 驗證 `-f targets=...`，並由 affected-targets.py 依事件／變更路徑
輸出 platform_matrix／legacy_matrix；platform-build／legacy-build 以 fromJSON 消費，不再有
任何手抄的靜態 matrix。這裡釘住 workflow 接線、JDK 規則與跨檔清單：接線漏掉或清單分叉就是
PR 上的紅燈。

另外兩件事也釘在這裡，因為 `scripts/ci/build-targets.json` 是唯一被文件指名的權威清單：
`legacy-targets.yml` 與 `prepare-release.yml` 那兩份 heredoc JSON 的「目標 → JDK」必須與
`settings.gradle` 的 `gradle.ext.toolchainJavaFor` 一致，否則清單一起寫錯時仍會全綠。
"""

import json
import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
WORKFLOW = ROOT / ".github" / "workflows" / "build.yml"
TARGETS = ROOT / "scripts" / "ci" / "build-targets.json"

JOB_HEADER = re.compile(r"^  ([A-Za-z][A-Za-z0-9_-]*):\s*$")

TARGET_ENTRY = re.compile(r'"target":\s*"([^"]+)"')

PREPARE_WORKFLOW = ROOT / ".github" / "workflows" / "prepare-release.yml"
LEGACY_WORKFLOW = ROOT / ".github" / "workflows" / "legacy-targets.yml"
SETTINGS = ROOT / "settings.gradle"
BUILD = ROOT / "build.gradle"

#: `platformProjects` 裡 Forge／NeoForge 的那一半。Fabric 那一半由 settings.gradle 的
#: `undeclaredProjects` 在配置階段 throw，Forge 那一半由 `releaseOnlyForgeTargets` 明列例外。
FORGE_NEOFORGE_DECLARATION = re.compile(r'"(platform-(?:forge|neoforge)-[^"]+)"\s*:')

# 「哪個目標用哪個 JDK」在 build-targets.json、legacy-targets.yml、prepare-release.yml 各講一次：
# 兩份都錯成 21 時既有的清單比對仍然全綠，實際建置卻在 setup-java 裝了 21 之後才以
# "release version 25 not supported" 失敗（AGENTS.md 記載的 2026-10-06 型態）。規則本體只有一份
# ——settings.gradle:341-346 的 gradle.ext.toolchainJavaFor，build.gradle 的 subprojects 與
# gradle/fabric-bundle-aggregate-verify.gradle 的 launcher 都呼叫它——所以這裡改為解析同一份文字。
# 留一份硬編副本的話，規則搬家或改前綴時清單與副本會一起保持舊值而全綠，正是這條測試要防的事。
TOOLCHAIN_RULE_HEADER = "gradle.ext.toolchainJavaFor = {"
TOOLCHAIN_PREFIX_CALL = re.compile(r'name\.startsWith\("(platform-[^"]+)"\)')
TOOLCHAIN_LEVELS = re.compile(r"\?\s*(\d+)\s*:\s*(\d+)")


def toolchain_rule_body():
    text = SETTINGS.read_text(encoding="utf-8")
    if TOOLCHAIN_RULE_HEADER not in text:
        raise AssertionError("settings.gradle 找不到 " + TOOLCHAIN_RULE_HEADER)
    return text.split(TOOLCHAIN_RULE_HEADER, 1)[1].split("\n}", 1)[0]


def toolchain_25_prefixes():
    """settings.gradle:341-346 要 Java 25 的前綴（現況是 fabric／forge／neoforge 三個 26.x）。"""
    body = toolchain_rule_body()
    prefixes = tuple(TOOLCHAIN_PREFIX_CALL.findall(body))
    # 解析不到時不能當成「沒有前綴、全部 21」而讓四份清單靜默通過：那是規則換了形狀。
    if not prefixes or body.count("startsWith(") != len(prefixes):
        raise AssertionError("settings.gradle 的 toolchain 規則解析不出前綴：\n" + body)
    return prefixes


def expected_java(project):
    """settings.gradle:341-346 的 toolchain 規則：前綴命中要 25，其餘 21。"""
    match = TOOLCHAIN_LEVELS.search(toolchain_rule_body())
    if match is None:
        raise AssertionError("settings.gradle 的 toolchain 規則沒有 '? <高> : <低>' 三元式")
    return match.group(1) if project.startswith(toolchain_25_prefixes()) else match.group(2)


def target_entries(path, with_project=False):
    """從 workflow 的 run: 區塊抓出每個目標的 target／java（必要時含 project）。

    不用 YAML 解析器：清單嵌在 heredoc 裡、每筆是一個單行物件，逐行比對就夠，而筆數由呼叫端斷言
    ——形狀被改掉時會變成抓不到，若不鎖筆數就會靜默通過。
    """
    entries = []
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped.startswith('{"target"'):
            continue
        entry = {"target": TARGET_ENTRY.search(stripped).group(1)}
        java = re.search(r'"java":\s*"(\d+)"', stripped)
        entry["java"] = java.group(1) if java else None
        if with_project:
            project = re.search(r'"project":\s*"([^"]*)"', stripped)
            entry["project"] = project.group(1) if project else None
        entries.append(entry)
    return entries


def workflow_text():
    return WORKFLOW.read_text(encoding="utf-8")


def targets():
    return json.loads(TARGETS.read_text(encoding="utf-8"))


def job_block(text, job):
    lines = text.splitlines()
    start = None
    for index, line in enumerate(lines):
        header = JOB_HEADER.match(line)
        if header and header.group(1) == job:
            start = index
            break
    if start is None:
        raise AssertionError("build.yml 找不到 job：" + job)
    end = len(lines)
    for index in range(start + 1, len(lines)):
        if JOB_HEADER.match(lines[index]):
            end = index
            break
    return lines[start:end]



class BuildTargetsTest(unittest.TestCase):
    def test_json_groups_are_exactly_the_ones_with_a_matrix(self):
        # `plan` 的合法名稱是所有群組的聯集，而「會不會真的建置」由 affected-targets.py 依同一份
        # JSON 過濾出的矩陣決定。新增第三個群組時若沒有對應的 plan 輸出與 fromJSON 接線，這裡就紅；
        # 否則 dispatch 會得到一次「零建置的全綠執行」（AGENTS.md 記載的 2026-10-21 事件）。
        groups = targets()
        self.assertEqual(
            {"platform", "legacy"},
            set(groups),
            "build-targets.json 多了一個沒有 matrix 接線的群組：dispatch 會以假綠燈通過",
        )
        plan = "\n".join(job_block(workflow_text(), "plan"))
        for group in sorted(groups):
            with self.subTest(group=group):
                self.assertIn("%s_matrix: ${{ steps.affected.outputs.%s_matrix }}" % (group, group), plan)
                self.assertIn("%s_count: ${{ steps.affected.outputs.%s_count }}" % (group, group), plan)
                block = "\n".join(job_block(workflow_text(), group + "-build"))
                self.assertIn("matrix: ${{ fromJSON(needs.plan.outputs.%s_matrix) }}" % group, block)
                self.assertIn("if: needs.plan.outputs.%s_count != '0'" % group, block)
        for entry in groups["platform"]:
            self.assertTrue(entry["target"] and entry["java"] and isinstance(entry["bundle"], bool))
        for entry in groups["legacy"]:
            self.assertTrue(entry["target"] and entry["java"])

    def test_plan_builds_dynamic_matrices_from_the_affected_targets_script(self):
        block = "\n".join(job_block(workflow_text(), "plan"))
        for name in ("platform_matrix", "platform_count", "legacy_matrix", "legacy_count"):
            self.assertIn("%s: ${{ steps.affected.outputs.%s }}" % (name, name), block)
        self.assertIn("id: affected", block)
        self.assertIn("scripts/ci/affected-targets.py", block)
        self.assertIn("scripts/ci/build-targets.json", block)
        self.assertIn('--github-output "$GITHUB_OUTPUT"', block)
        self.assertNotIn("forge_changed", block)
        self.assertNotIn("id: forge", block)
        self.assertNotIn("steps.resolve.outputs.targets", block)

    def test_platform_and_legacy_jobs_consume_dynamic_matrices_with_count_gate(self):
        for job, group in (("platform-build", "platform"), ("legacy-build", "legacy")):
            with self.subTest(job=job):
                block = "\n".join(job_block(workflow_text(), job))
                self.assertIn("matrix: ${{ fromJSON(needs.plan.outputs.%s_matrix) }}" % group, block)
                self.assertIn("if: needs.plan.outputs.%s_count != '0'" % group, block)
                self.assertNotIn("include:", block)
                self.assertNotIn("forge_changed", block)
                self.assertNotIn("needs.plan.outputs.targets", block)
                self.assertIn("uses: actions/checkout@v7", block)
                self.assertIn("sparse-checkout-cone-mode: false", block)
                self.assertIn("sparse-checkout: |", block)
                self.assertIn("!/downloads/", block)
                self.assertIn("java-version: ${{ matrix.java }}", block)
        platform = "\n".join(job_block(workflow_text(), "platform-build"))
        self.assertIn("matrix.bundle", platform)

    def test_release_assets_keeps_downloads_and_website_uses_shallow_checkout(self):
        release = "\n".join(job_block(workflow_text(), "release-assets"))
        self.assertNotIn("sparse-checkout", release)
        website = "\n".join(job_block(workflow_text(), "website"))
        self.assertIn("fetch-depth: 1", website)
        self.assertNotIn("fetch-depth: 0", website)
        self.assertIn('git fetch --no-tags --depth=1 origin "$BASE_REF"', website)

    def test_ci_status_only_accepts_skipped_matrices_planned_as_empty(self):
        block = "\n".join(job_block(workflow_text(), "ci-status"))
        self.assertIn("PLATFORM_COUNT: ${{ needs.plan.outputs.platform_count }}", block)
        self.assertIn("LEGACY_COUNT: ${{ needs.plan.outputs.legacy_count }}", block)
        self.assertIn("expected_skips", block)
        self.assertIn('if result != "success":', block)
        self.assertIn('result != "skipped"', block)

    def test_plan_resolves_names_from_the_json(self):
        block = "\n".join(job_block(workflow_text(), "plan"))
        self.assertIn(
            "scripts/ci/build-targets.json",
            block,
            "plan 的合法目標清單必須讀 scripts/ci/build-targets.json",
        )
        self.assertNotIn(
            'Path(".github/workflows/build.yml").read_text',
            block,
            "plan 不得再用正則解析 build.yml 自己組目標清單",
        )

    def test_release_assets_gate_on_the_release_directory(self):
        block = "\n".join(job_block(workflow_text(), "release-assets"))
        # verifyReleaseJars／prepareReleaseAssets 需要 downloads/<mod_version>，用觸發事件近似
        # 「資產存在」會讓升版後的第一次 push main 必然紅燈（publish-release 對同一狀態是跳過）。
        self.assertIn("needs.plan.outputs.release_verify == 'true'", block)
        self.assertNotIn(
            "needs.plan.outputs.targets == '' && github.event_name != 'pull_request'",
            block,
            "release-assets 不得再用「非 PR 就驗」近似資產存在",
        )

    def test_platform_java_matches_the_toolchain_prefixes(self):
        # 這一條與上面的 JSON↔matrix 比對互補：那條只證明兩份清單相同，兩份一起寫錯時仍全綠。
        for entry in targets()["platform"]:
            self.assertEqual(
                expected_java("platform-" + entry["target"]),
                entry["java"],
                "scripts/ci/build-targets.json 的 %s 與 settings.gradle 的 toolchain 規則不一致"
                % entry["target"],
            )

    def test_legacy_java_matches_the_toolchain_prefixes(self):
        for entry in targets()["legacy"]:
            self.assertEqual(
                expected_java("platform-" + entry["target"]),
                entry["java"],
                "scripts/ci/build-targets.json 的 legacy 目標 %s 與 settings.gradle 的 toolchain 規則不一致"
                % entry["target"],
            )

    def test_prepare_release_java_matches_the_toolchain_prefixes(self):
        entries = target_entries(PREPARE_WORKFLOW, with_project=True)
        # 54 是 prepare-release 的 TARGETS_JSON 總筆數（52 個一般目標 + 2 個獨立 Forge 舊版）；
        # publish-release.yml 沒有手寫 expected 陣列，而是從 prepared-release-<version> artifact 的 SHA256SUMS.txt 推導。
        # 抓不到清單就代表形狀變了，不能讓下面的斷言在空集合上通過。
        self.assertEqual(54, len(entries), "prepare-release.yml 的目標清單筆數變了")
        self.assertTrue(
            all(entry["java"] for entry in entries),
            "prepare-release.yml 的每一筆目標都必須帶 java",
        )
        # 逐筆比對，不是「哪些是 25」。先前只比對 25 那一半：`java: "17"` 的
        # platform-forge-1.16.5／1.18.2／1.19.2／1.20.1 既不在左邊也不在右邊，於是 toolchain 是 21
        # 而 setup-java 裝 17 這件事永遠不受約束（docstring 卻宣稱「必須與 toolchain 前綴一致」）。
        # 兩個獨立 Gradle 建置（project == ""）不套用根 subprojects 的 toolchain，JDK 8 由各自的
        # setup-java 決定，所以排除。
        for entry in entries:
            if entry["project"] == "":
                continue
            self.assertEqual(
                expected_java(entry["project"]),
                entry["java"],
                "prepare-release.yml 的 %s 與 settings.gradle 的 toolchain 規則不一致"
                % entry["target"],
            )
        # 這兩個是獨立 Gradle 建置（platforms/forge/legacy/*），JDK 8 寫在各自的 setup-java。
        self.assertEqual(
            ["mc1.12.2-forge", "mc1.8.9-forge"],
            sorted(entry["target"] for entry in entries if entry["project"] == ""),
            "prepare-release.yml 只有獨立 Forge 舊版目標可以沒有 project",
        )

    def test_legacy_targets_java_matches_the_toolchain_prefixes(self):
        entries = target_entries(LEGACY_WORKFLOW)
        self.assertEqual(24, len(entries), "legacy-targets.yml 的目標清單筆數變了")
        self.assertEqual(
            ["forge-legacy-1.12.2", "forge-legacy-1.8.9"],
            sorted(entry["target"] for entry in entries if entry["java"] is None),
            "legacy-targets.yml 只有兩個獨立 Forge 舊版目標不帶 java",
        )
        for entry in entries:
            if entry["java"] is None:
                continue
            self.assertEqual(
                expected_java("platform-" + entry["target"]),
                entry["java"],
                "legacy-targets.yml 的 %s 與 settings.gradle 的 toolchain 規則不一致" % entry["target"],
            )

    def test_toolchain_rule_is_delegated_and_not_copied(self):
        # C11-007 把「26.x ⇒ 25」收斂成 settings.gradle 的一份規則，build.gradle 只剩呼叫。若有人把
        # 前綴表抄回 build.gradle，兩份副本會各自漂移，而上面四個清單比對仍全綠——它們比的是
        # settings.gradle 那一份，所以漂移的是編譯器真正用的那一份時沒有東西會紅。
        text = BUILD.read_text(encoding="utf-8")
        self.assertIn(
            "gradle.ext.toolchainJavaFor",
            text,
            "build.gradle 必須透過 gradle.ext.toolchainJavaFor 取得 toolchain，不得自己再判斷",
        )
        for prefix in toolchain_25_prefixes():
            self.assertNotIn(
                '"%s"' % prefix,
                text,
                "build.gradle 又抄了一份 toolchain 前綴（%s）：規則本體只能在 settings.gradle" % prefix,
            )

    def test_every_forge_and_neoforge_project_is_built_or_declared(self):
        # 「settings.gradle 有這個專案、卻沒有被任何 workflow 清單建置」在三棵樹裡只有兩棵會叫：
        # Fabric 由 settings.gradle 的 undeclaredProjects throw、Forge 由 releaseOnlyForgeTargets 明列
        # 例外，NeoForge 兩者都沒有。於是「加一個 NeoForge 版本進 platformProjects 而漏掉 54／24／22
        # 三份清單」完全無聲：它永遠不建置、也不進 downloads/，而 AGENTS.md 記載的兩次事故
        # （26. 前綴漏接、4 個 26.x 從未建置成功）都正好在這個載入器上。
        settings = SETTINGS.read_text(encoding="utf-8")
        declared = set(
            FORGE_NEOFORGE_DECLARATION.findall(
                settings.split("def platformProjects = [", 1)[1].split("\n]", 1)[0]
            )
        )
        self.assertTrue(declared, "settings.gradle 的 platformProjects 找不到 Forge／NeoForge 專案")
        release_only = set(
            re.findall(
                r'"(platform-forge-[^"]+)"',
                settings.split("def releaseOnlyForgeTargets = [", 1)[1].split("]", 1)[0],
            )
        )
        # prepare-release 的 project 已經是 "platform-…"；build-targets.json 的 target 是裸名，補前綴。
        built = {
            entry["project"]
            for entry in target_entries(PREPARE_WORKFLOW, with_project=True)
            if entry["project"]
        } | {
            "platform-" + entry["target"]
            for entries in targets().values()
            for entry in entries
        }
        # 刻意不建置的專案只能明列，理由寫在 AGENTS.md：net.neoforged:neoforge:20.2.93 在
        # neoFormRuntimeDependenciesNeoForgeClasses 解析不到，所以它不屬於任何清單。
        self.assertEqual(
            {"platform-neoforge-1.20.2"},
            declared - built - release_only,
            "settings.gradle 的 Forge／NeoForge 專案既沒有被任何 workflow 清單建置、也不在 "
            "releaseOnlyForgeTargets：它會永遠不建置也不發布，而且沒有任何訊號（新增目標要同步 "
            "prepare-release.yml 的 TARGETS_JSON 或 build-targets.json）",
        )

    def test_release_bundle_calls_match_the_settings_table(self):
        # release-assets 的 -PtargetPlatform 與 8 個 verifyPreparedReleaseBundle 是 settings.gradle
        # fabricReleaseBundles 的第三份複本，而且完全手抄：漏抄一個名字那個 bundle 就沒有被 include，
        # 漏抄一個任務則是「任務存在、沒有呼叫點」（A12-002 的形狀：17 個已發布版本沒有任何覆蓋）。
        # 這條不跑 Gradle，只比對兩個文字檔，所以「加一個 bundle 只改 settings.gradle」在 lint 就紅。
        settings = SETTINGS.read_text(encoding="utf-8")
        declared = re.findall(
            r'"(platform-fabric-[^"]+)"',
            settings.split("fabricReleaseBundles = [", 1)[1].split("]", 1)[0],
        )
        self.assertTrue(declared, "settings.gradle 找不到 fabricReleaseBundles 的成員")
        block = "\n".join(job_block(workflow_text(), "release-assets"))
        selected = re.search(r"-PtargetPlatform=(\S+)", block)
        self.assertIsNotNone(selected, "release-assets 沒有 -PtargetPlatform")
        self.assertEqual(
            [name[len("platform-"):] for name in declared],
            selected.group(1).split(","),
            "build.yml 的 release-assets 呼叫面與 settings.gradle 的 fabricReleaseBundles 不一致",
        )
        for name in declared:
            self.assertIn(
                ":%s:verifyPreparedReleaseBundle" % name,
                block,
                "%s 沒有 verifyPreparedReleaseBundle 的呼叫點，那個 bundle 不會被驗證" % name,
            )


if __name__ == "__main__":
    unittest.main()
