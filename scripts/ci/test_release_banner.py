"""專屬橫幅：日期取自 CHANGELOG，圖上寫錯版本號或日期、缺圖都要抓得到。"""

import pathlib
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import release_banner  # noqa: E402
import release_notes  # noqa: E402

ROOT = release_notes.ROOT
CHANGELOG = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")


class ReleaseBannerTest(unittest.TestCase):
    def write_banners(self, root, version, date):
        for language in release_notes.TEXT:
            path = release_notes.banner_path(version, language, root)
            path.parent.mkdir(parents=True, exist_ok=True)
            release_banner.render(version, date, language).save(path, quality=88, method=6)

    def test_date_comes_from_the_changelog(self):
        self.assertEqual("2026-12-28", release_banner.release_date("1.4.1.2", CHANGELOG))
        for text in ("", "## 9.9\n", "## 9.9.1 - 2026-12-28\n", "## 9.9 - 2026-02-30\n"):
            with self.subTest(text), self.assertRaises(SystemExit):
                release_banner.release_date("9.9", text)

    def test_committed_banners_match_their_version(self):
        for version in ("1.4.1", "1.4.1.1", "1.4.1.2"):
            with self.subTest(version):
                date = release_banner.release_date(version, CHANGELOG)
                self.assertEqual([], release_banner.check(version, date))

    def test_new_drawing_reproduces_an_original_banner(self):
        # 1.4 與 beta4 是改用程式之前做的圖：大字與小字、正式版與測試版的背景各比一張。
        for version in ("1.4", "1.4.1-beta4"):
            date = release_banner.release_date(version, CHANGELOG)
            for language in release_notes.TEXT:
                with self.subTest(f"{version} {language}"), \
                        release_banner.Image.open(release_notes.banner_path(version, language)) as original:
                    drawn = release_banner.render(version, date, language)
                    self.assertLess(release_banner.differing_pixels(original, drawn), 20)

    def test_wrong_version_or_date_is_reported(self):
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory)
            self.assertEqual(3, len(release_banner.check("2.0", "2027-01-09", root)))
            self.write_banners(root, "2.0", "2027-01-09")
            self.assertEqual([], release_banner.check("2.0", "2027-01-09", root))
            # 9 與 0 是最相近的兩個數字。
            self.assertEqual(3, len(release_banner.check("2.0", "2027-01-00", root)))
            for language in release_notes.TEXT:
                release_notes.banner_path("2.0", language, root).rename(
                    release_notes.banner_path("2.1", language, root))
            self.assertEqual(3, len(release_banner.check("2.1", "2027-01-09", root)))

    def test_text_that_cannot_be_drawn_is_rejected(self):
        for version in ("1.4龘", "1.4.1-" + "beta" * 20):
            with self.subTest(version), self.assertRaises(SystemExit):
                release_banner.render(version, "2026-12-28", "en")


if __name__ == "__main__":
    unittest.main()
