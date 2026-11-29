"""守住 AI 審查的自架設定。

2026-11-29 起審查改由 .github/workflows/ai-review.yml 直接呼叫 Anthropic 相容的中轉端點，
不再依賴 CodeRabbit（無 BYOK）或 PR-Agent（已移除）。這些測試只讀本機檔案。
"""

import pathlib
import re
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
WORKFLOW = ROOT / ".github" / "workflows" / "ai-review.yml"
SCRIPT = ROOT / "scripts" / "ci" / "ai_review.py"

RETIRED_FILES = (
    ".pr_agent.toml",
    ".github/pr-agent/zh-tw.toml",
    "scripts/ci/apply-pr-agent-zh-tw.sh",
)


class AiReviewTest(unittest.TestCase):
    def test_endpoint_and_key_come_from_secrets(self):
        text = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn("secrets.AI_RELAY_KEY", text)
        self.assertIn("secrets.AI_RELAY_BASE", text)

    def test_no_credential_or_endpoint_is_committed(self):
        # 這個 repo 是 public：Actions log 與所有檔案都公開。金鑰與中轉位址只能存在 repo secret。
        for path in (WORKFLOW, SCRIPT):
            with self.subTest(path=path.name):
                text = path.read_text(encoding="utf-8")
                self.assertNotRegex(text, r"sk-[A-Za-z0-9]{20,}", "金鑰不得寫進檔案")
                self.assertNotRegex(text, r"https://api\.[a-z0-9.-]+", "端點不得寫進檔案")

    def test_job_name_matches_branch_protection(self):
        # 分支保護的必要檢查名必須與這裡一致，改名就要同步改保護設定。
        text = WORKFLOW.read_text(encoding="utf-8")
        self.assertRegex(text, re.compile(r"^    name: AI 審查$", re.MULTILINE))

    def test_findings_become_inline_review_comments(self):
        # 行內意見逐則建立（create-review 的 comments 陣列實測不生效）。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("pulls/{number}/comments", text)
        self.assertIn("side=RIGHT", text)
        self.assertIn("commentable_lines", text)

    def test_review_gets_project_knowledge_and_file_context(self):
        # 只看 diff 會誤判；要餵 AGENTS.md 的慣例與變更檔案的完整內容。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("load_knowledge", text)
        self.assertIn("load_context", text)
        self.assertIn("AGENTS.md", text)

    def test_findings_are_tracked_across_runs(self):
        # 狀態存在 PR 描述的隱藏註解，下一輪才能標記「仍存在／已解決」。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("ai-review-state", text)
        self.assertIn("annotate", text)

    def test_low_severity_stays_out_of_inline(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("INLINE_SEVERITIES", text)

    def test_failure_analysis_workflow_exists(self):
        # CI 紅燈時自動分析：取失敗 job 的 log 與 PR diff，判斷是否與變更相關。
        path = ROOT / ".github" / "workflows" / "ci-failure-analysis.yml"
        text = path.read_text(encoding="utf-8")
        self.assertIn("workflow_run", text)
        self.assertIn("conclusion == 'failure'", text)
        script = ROOT / "scripts" / "ci" / "ci_failure_analysis.py"
        self.assertTrue(script.exists())

    def test_project_config_files_exist(self):
        # 審查設定與 ignore 清單獨立於 AGENTS.md，PR 可改但會從 base 讀。
        self.assertTrue((ROOT / ".ai-review.toml").exists())
        self.assertTrue((ROOT / ".ai-reviewignore").exists())

    def test_script_reads_project_config(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("load_config", text)
        self.assertIn("load_ignore", text)
        self.assertIn("tomllib", text)

    def test_walkthrough_effort_and_tests_are_rendered(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("walkthrough", text)
        self.assertIn("effort", text)
        self.assertIn("suggested_tests", text)

    def test_labels_and_commit_convention(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("apply_labels", text)
        self.assertIn("check_commits", text)
        self.assertIn("CONVENTIONAL_RE", text)

    def test_security_scan_exists(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("security_scan", text)
        self.assertIn("SECURITY_PROMPT", text)

    def test_chat_mode_is_wired(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("chat_main", text)
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn("issue_comment", workflow)
        self.assertIn("對話回覆", workflow)

    def test_rule_based_analyses_exist(self):
        # 影響分析、版本一致性、破壞性變更、大小、歷史都是規則判定，不靠模型。
        text = SCRIPT.read_text(encoding="utf-8")
        for name in ("load_platform_map", "impact_analysis", "version_consistency",
                     "breaking_changes", "size_warning", "file_history"):
            with self.subTest(name=name):
                self.assertIn(name, text)

    def test_findings_have_category(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("CATEGORY_LABELS", text)
        self.assertIn('"category"', text)

    def test_only_new_findings_are_listed_first(self):
        # 舊意見收進 details，避免同一批每輪重複佔版面。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("carried", text)

    def test_progress_and_stats_are_wired(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("post_progress", text)
        self.assertIn("review-stats.json", text)
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn("upload-artifact", workflow)

    def test_create_issue_command(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("create-issue", text)

    def test_suggestion_and_grading(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("```suggestion", text)
        self.assertIn("def grade(", text)
        self.assertIn("title_suggestion", text)
        self.assertIn("changelog", text)

    def test_review_commands_and_pause(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("apply_label", text)
        self.assertIn("ai-review:paused", text)

    def test_verdict_and_cache(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("post_verdict", text)
        self.assertIn("REQUEST_CHANGES", text)
        self.assertIn("head_sha", text)

    def test_path_instructions_and_deps(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("path_instructions", text)
        self.assertIn("dependency_changes", text)
        self.assertIn("template_issues", text)
        cfg = (ROOT / ".ai-review.toml").read_text(encoding="utf-8")
        self.assertIn("[path_instructions]", cfg)

    def test_draft_uses_high_threshold(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("IS_DRAFT", text)
        workflow = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn("IS_DRAFT", workflow)

    def test_grade_and_blocking_behaviour(self):
        module = self._load_script()
        self.assertEqual(module.grade([]), "A")
        self.assertEqual(module.grade([{"severity": "中"}]), "B")
        self.assertEqual(module.grade([{"severity": "高"}]), "C")
        self.assertEqual(module.grade([{"severity": "高"}, {"severity": "高"}]), "D")
        self.assertTrue(module.has_blocking([{"severity": "高"}]))
        self.assertFalse(module.has_blocking([{"severity": "中"}]))

    def test_dependency_changes_ignores_java_code(self):
        module = self._load_script()
        diff = (
            "+++ b/gradle.properties\n"
            "+loader_1_21_version=0.16.0\n"
            "-loader_1_21_version=0.15.9\n"
            "+++ b/A.java\n"
            "+    minecraft_version = compute();\n"
        )
        hits = module.dependency_changes(diff)
        self.assertTrue(any("loader_1_21_version" in hit for hit in hits))
        self.assertFalse(any("compute" in hit for hit in hits))

    def test_path_instructions_match_prefix(self):
        module = self._load_script()
        config = {"path_instructions": {"platforms/neoforge/": "注意 mixin"}}
        hint = module.path_instructions(config, ["platforms/neoforge/26.3/build.gradle"])
        self.assertIn("mixin", hint)
        self.assertEqual(module.path_instructions(config, ["docs/readme.md"]), "")

    def test_config_scalar_keys_survive_toml_tables(self):
        # TOML 的純量鍵若寫在表格之後，會被解析成表格成員——extra_instructions 就整段失效。
        import tomllib
        cfg = tomllib.loads((ROOT / ".ai-review.toml").read_text(encoding="utf-8"))
        self.assertTrue(str(cfg.get("extra_instructions", "")).strip())
        self.assertNotIn("extra_instructions", cfg.get("path_instructions", {}))
        self.assertIn("platforms/neoforge/", cfg.get("path_instructions", {}))

    def test_multiturn_review_exists(self):
        # 單次大呼叫會讓思考吃掉輸出配額；改成先規劃再逐檔並行。
        text = SCRIPT.read_text(encoding="utf-8")
        for name in ("run_multiturn", "PLAN_PROMPT", "FILE_PROMPT",
                     "split_diff_by_file", "ThreadPoolExecutor"):
            with self.subTest(name=name):
                self.assertIn(name, text)

    def test_split_diff_by_file(self):
        module = self._load_script()
        diff = ("diff --git a/a.py b/a.py\n+++ b/a.py\n@@ -1 +1 @@\n-x\n+y\n"
                "diff --git a/b.py b/b.py\n+++ b/b.py\n@@ -1 +1 @@\n-p\n+q\n")
        parts = module.split_diff_by_file(diff)
        self.assertEqual(sorted(parts), ["a.py", "b.py"])
        self.assertIn("+y", parts["a.py"])
        self.assertNotIn("+q", parts["a.py"])

    def test_multiturn_batches_and_reports_failures(self):
        # 超過上限要分批、失敗要回報，不能靜默丟棄。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("batch_size", text)
        self.assertIn("failed", text)
        self.assertIn("added_lines", text)
        self.assertIn("contract_scan", text)
        cfg = (ROOT / ".ai-review.toml").read_text(encoding="utf-8")
        self.assertIn("max_workers", cfg)
        self.assertIn("batch_size", cfg)

    def test_added_lines_counts_only_additions(self):
        module = self._load_script()
        part = "+++ b/a.py\n@@ -1 +1 @@\n-x\n+y\n+x\n context\n"
        self.assertEqual(module.added_lines(part), 2)

    def test_agent_mode_exists(self):
        # 工具迴圈：模型自己決定讀哪個檔案、搜什麼。
        text = SCRIPT.read_text(encoding="utf-8")
        for name in ("run_agentic", "call_messages", "read_workspace_file",
                     "grep_workspace", "AGENT_PROMPT"):
            with self.subTest(name=name):
                self.assertIn(name, text)
        cfg = (ROOT / ".ai-review.toml").read_text(encoding="utf-8")
        self.assertIn("max_steps", cfg)
        self.assertIn("mode", cfg)

    def test_read_workspace_file_blocks_traversal(self):
        module = self._load_script()
        self.assertIn("拒絕", module.read_workspace_file("../../etc/passwd"))

    def test_workflow_runs_script_from_base_branch(self):
        # PR 分支的腳本拿不到 secret：必須從 base 分支取。
        text = WORKFLOW.read_text(encoding="utf-8")
        self.assertIn("base_ref", text)
        self.assertIn("RUNNER_TEMP", text)

    def test_result_goes_into_pr_body_not_a_new_comment(self):
        # 審查結果寫回 PR 描述（用標記取代舊區塊），不發新留言。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("ai-review:start", text)
        self.assertIn("update_pr_body", text)


    def _load_script(self):
        """載入審查腳本本體，用來直接測它的純函式。"""
        import importlib.util

        spec = importlib.util.spec_from_file_location("ai_review_under_test", SCRIPT)
        module = importlib.util.module_from_spec(spec)
        spec.loader.exec_module(module)
        return module

    def test_section_is_fully_collapsed(self):
        # 整段（摘要 + 意見 + 思考）都要被 details 包住；只包思考過程不算收合。
        module = self._load_script()
        section = module.build_section("m", "### 摘要\n內容", 3, 1, "思考內容")
        self.assertTrue(section.startswith("<details>"))
        self.assertIn("<summary>AI 審查（m）：3 則意見、1 則已解決</summary>", section)
        self.assertTrue(section.rstrip().endswith("</details>"))
        self.assertIn("### 摘要", section)
        self.assertIn("思考內容", section)

    def test_section_without_thinking_is_still_collapsed(self):
        module = self._load_script()
        section = module.build_section("m", "### 摘要", 0, 0, "")
        self.assertTrue(section.startswith("<details>"))
        self.assertNotIn("模型的思考過程", section)

    def test_script_calls_the_messages_endpoint(self):
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertIn("/v1/messages", text)
        self.assertIn("anthropic-version", text)

    def test_script_does_not_truncate_the_diff(self):
        # 維護者明確要求不做成本控制：diff 不截斷，避免大 PR 只審到前段。
        text = SCRIPT.read_text(encoding="utf-8")
        self.assertNotIn("MAX_DIFF_CHARS", text)

    def test_coderabbit_config_is_gone(self):
        self.assertFalse((ROOT / ".coderabbit.yaml").exists(), "CodeRabbit 不支援 BYOK，已改用自架")

    def test_legacy_pr_agent_assets_are_gone(self):
        for relative_path in RETIRED_FILES:
            with self.subTest(path=relative_path):
                path = ROOT / relative_path
                self.assertFalse(path.exists() or path.is_symlink(), relative_path)

    def test_no_workflow_reintroduces_the_legacy_merge_gate(self):
        workflows = ROOT / ".github" / "workflows"
        for path in sorted(workflows.iterdir()):
            if path.suffix not in {".yaml", ".yml"}:
                continue
            with self.subTest(workflow=path.name):
                for line in path.read_text(encoding="utf-8").splitlines():
                    if line.lstrip().startswith("#"):
                        continue
                    self.assertNotIn("ai-review/pass", line)
                    for retired_file in RETIRED_FILES:
                        self.assertNotIn(retired_file, line)


if __name__ == "__main__":
    unittest.main()