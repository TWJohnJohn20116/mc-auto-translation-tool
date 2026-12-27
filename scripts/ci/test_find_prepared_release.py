"""Selection rules for the prepared-release Actions artifact handoff."""

import pathlib
import sys
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))

from find_prepared_release import select_run_id  # noqa: E402

NAME = "prepared-release-1.5"


def artifact(run_id, created, *, name=NAME, expired=False, artifact_id=1, branch="main"):
    return {
        "id": artifact_id,
        "name": name,
        "expired": expired,
        "created_at": created,
        "workflow_run": {"id": run_id, "head_branch": branch},
    }


class SelectRunIdTest(unittest.TestCase):
    def test_newest_non_expired_artifact_with_exact_name_wins(self):
        pages = [
            {"artifacts": [
                artifact(10, "2026-12-27T01:00:00Z", artifact_id=1),
                artifact(11, "2026-12-27T03:00:00Z", artifact_id=2),
                artifact(12, "2026-12-27T04:00:00Z", expired=True, artifact_id=3),
                artifact(13, "2026-12-27T05:00:00Z", name="prepared-release-1.5-other", artifact_id=4),
            ]},
            {"artifacts": [
                artifact(14, "2026-12-27T02:00:00Z", artifact_id=5),
                artifact(15, "2026-12-27T06:00:00Z", name="release-assets", artifact_id=6),
            ]},
        ]
        self.assertEqual(11, select_run_id(pages, NAME))

    def test_tie_on_timestamp_uses_higher_artifact_id(self):
        pages = [{"artifacts": [
            artifact(20, "2026-12-27T03:00:00Z", artifact_id=7),
            artifact(21, "2026-12-27T03:00:00Z", artifact_id=8),
        ]}]
        self.assertEqual(21, select_run_id(pages, NAME))

    def test_missing_or_expired_only_is_an_error(self):
        with self.assertRaises(LookupError):
            select_run_id([{"artifacts": [artifact(30, "2026-12-27T03:00:00Z", expired=True)]}], NAME)
        with self.assertRaises(LookupError):
            select_run_id([], NAME)

    def test_allowed_branches_reject_newer_artifacts_from_feature_branches(self):
        pages = [{"artifacts": [
            artifact(40, "2026-12-27T01:00:00Z", artifact_id=11, branch="main"),
            artifact(41, "2026-12-27T05:00:00Z", artifact_id=12, branch="release/prepare-1.5-99"),
            artifact(42, "2026-12-27T06:00:00Z", artifact_id=13, branch="feature/unreviewed"),
        ]}]
        self.assertEqual(41, select_run_id(pages, NAME, {"main", "release/prepare-1.5-99"}))
        self.assertEqual(40, select_run_id(pages, NAME, {"main"}))
        self.assertEqual(42, select_run_id(pages, NAME, {"main", "feature/unreviewed"}))
        with self.assertRaises(LookupError):
            select_run_id(pages, NAME, {"other"})

    def test_artifact_without_workflow_run_is_ignored(self):
        broken = artifact(31, "2026-12-27T09:00:00Z", artifact_id=9)
        broken["workflow_run"] = {}
        pages = [{"artifacts": [broken, artifact(32, "2026-12-27T03:00:00Z", artifact_id=10)]}]
        self.assertEqual(32, select_run_id(pages, NAME))


if __name__ == "__main__":
    unittest.main()
