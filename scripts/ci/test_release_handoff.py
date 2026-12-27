"""Static contract for the #229 release handoff: git carries manifests, artifacts carry JARs."""

import pathlib
import unittest

ROOT = pathlib.Path(__file__).resolve().parents[2]
WORKFLOWS = ROOT / ".github" / "workflows"


def workflow(name):
    return (WORKFLOWS / name).read_text(encoding="utf-8")


class ReleaseHandoffTest(unittest.TestCase):
    def test_prepare_release_stages_outside_downloads_and_hands_off_one_artifact(self):
        text = workflow("prepare-release.yml")
        self.assertIn('target_dir="build/prepared-release/$VERSION"', text)
        self.assertNotIn('target_dir="downloads/$VERSION"', text)
        self.assertNotIn("from release_layout import PART_SIZE", text)
        self.assertNotIn("write_bytes(data[", text)
        self.assertIn("name: prepared-release-${{ needs.plan.outputs.version }}", text)
        self.assertIn("retention-days: 30", text)
        self.assertIn('cp "$RUNNER_TEMP/release-assets.txt" "downloads/$VERSION/release-assets.txt"', text)
        self.assertIn("git add -A downloads", text)
        self.assertNotIn("git add -A build", text)
        self.assertIn("if: needs.plan.outputs.full == 'true' && github.ref == 'refs/heads/main'", text)

    def test_publish_release_downloads_artifact_and_compares_both_manifests(self):
        text = workflow("publish-release.yml")
        self.assertIn("  actions: read", text)
        self.assertIn("scripts/ci/find_prepared_release.py", text)
        self.assertIn("branch_args=(--branch main --branch \"$CURRENT_BRANCH\")", text)
        self.assertIn("gh run download", text)
        self.assertIn('cmp "$PREP_DIR/release-assets.txt" "$RELEASE_DIR/release-assets.txt"', text)
        self.assertIn('cmp "$ASSET_DIR/release-assets.txt" "$RELEASE_DIR/release-assets.txt"', text)
        self.assertIn("steps.version.outputs.dry_run != 'true'", text)
        self.assertIn("steps.mode.outputs.mode == 'notes'", text)
        self.assertNotIn("steps.diff", text)
        self.assertNotIn("part-aa", text)

    def test_build_restores_the_prepared_artifact_for_the_existing_gradle_checks(self):
        text = workflow("build.yml")
        self.assertIn("scripts/ci/find_prepared_release.py", text)
        self.assertIn("branch_args=(--branch main --branch \"$CURRENT_BRANCH\")", text)
        self.assertIn("verifyPublishedRelease", text)
        self.assertIn("verifyPreparedReleaseBundle", text)
        self.assertIn("downloads/${release_version}/release-assets.txt", text)
        self.assertIn('cp "$PREP_DIR/"*.jar "$target/"', text)
        self.assertIn("release_version: ${{ steps.resolve.outputs.release_version }}", text)


if __name__ == "__main__":
    unittest.main()
