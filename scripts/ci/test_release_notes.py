"""三語日誌：每一版都要能組出說明、三語對齊，下載連結必須與資產清單一致。"""

import pathlib
import re
import sys
import tempfile
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import release_notes  # noqa: E402

ROOT = pathlib.Path(__file__).resolve().parents[2]
CHANGELOG = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
SAMPLE = """---
prev: 9.8
---

<!-- lang: zh-cn -->

### 重点

## 新内容

- 支持 1.8.9

<!-- download -->

<!-- lang: zh-tw -->

### 重點

## 新內容

- 支援 1.8.9

<!-- download -->

<!-- lang: en -->

### Headline

## What's new

- Supports 1.8.9

<!-- download -->
"""


def jar(version, target):
    return f"MCAutoTranslationTool-{version}-{target}.jar"


class ReleaseNotesTest(unittest.TestCase):
    def build_sample(self, source, **options):
        with tempfile.TemporaryDirectory() as directory:
            root = pathlib.Path(directory)
            (root / "docs" / "releases" / "source").mkdir(parents=True)
            (root / "docs" / "releases" / "source" / "9.9.md").write_text(source, encoding="utf-8")
            return release_notes.render("9.9", [jar("9.9", "mc1.8.9-forge")], "", "en", root=root, **options)

    def test_committed_pages_match_their_source(self):
        sources = sorted((ROOT / "docs" / "releases" / "source").glob("*.md"))
        self.assertTrue(sources)
        for source in sources:
            for language in release_notes.TEXT:
                with self.subTest(f"{source.stem} {language}"):
                    page = release_notes.page_path(source.stem, language).read_text(encoding="utf-8")
                    # 舊版的資產清單不在倉庫裡，檔名取自頁面本身；三語檔名是否一致由下一個測試檢查。
                    names = list(dict.fromkeys(re.findall(r'/releases/download/[^/"]+/([^"]+)"', page)))
                    self.assertEqual(page, release_notes.render_page(source.stem, names, CHANGELOG, language),
                                     "改了 source 或 CHANGELOG 後要重新執行 release_notes.py --write")
                    for target in re.findall(r'(?:src="|\]\()(\.\./[^"#)]+)', page):
                        self.assertTrue((release_notes.page_path(source.stem, language).parent / target).resolve().is_file(), target)

    def test_languages_offer_the_same_files(self):
        for source in (ROOT / "docs" / "releases" / "source").glob("*.md"):
            links = [re.findall(r'/releases/download/[^"]+', release_notes.page_path(source.stem, language)
                                .read_text(encoding="utf-8")) for language in release_notes.TEXT]
            with self.subTest(source.stem):
                self.assertTrue(links[0])
                self.assertTrue(all(item == links[0] for item in links))

    def test_current_release_links_every_installable_jar(self):
        properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
        version = re.search(r"^mod_version\s*=\s*(\S+)", properties, re.M)[1]
        manifest = ROOT / "downloads" / version / "release-assets.txt"
        if not manifest.is_file():
            self.skipTest(f"{version} 還沒有準備發布資產")
        names = [line.strip() for line in manifest.read_text(encoding="utf-8").splitlines() if line.strip()]
        for language in release_notes.TEXT:
            page = release_notes.page_path(version, language).read_text(encoding="utf-8")
            links = re.findall(r'href="[^"]*/releases/download/v([^/"]+)/([^"]+)"', page)
            self.assertEqual(sorted(links), sorted((version, name) for name in names if name.endswith(".jar")))

    def test_language_buttons_open_the_dedicated_pages(self):
        release = self.build_sample(SAMPLE, release=True)
        for language in release_notes.TEXT:
            self.assertIn(f"({release_notes.BLOB}releases/{language}/9.9.md)", release)
            self.assertIn(f"(../../releases/{language}/9.9.md)", self.build_sample(SAMPLE))
        self.assertNotIn("../", release)

    def test_new_version_uses_the_generic_banner(self):
        self.assertIn("releases/banner/en/stable.webp", self.build_sample(SAMPLE))

    def test_missing_banners_are_named(self):
        self.assertEqual(list(release_notes.TEXT), release_notes.missing_banners("9.9"))
        self.assertEqual([], release_notes.missing_banners("1.4.1.2"))

    def test_languages_that_drift_apart_are_rejected(self):
        broken = {
            "少一種語言": SAMPLE.split("<!-- lang: en -->")[0],
            "版本號不同": SAMPLE.replace("Supports 1.8.9", "Supports 1.12.2"),
            "少一個條目": SAMPLE.replace("- 支援 1.8.9\n", "支援 1.8.9\n"),
            "段落標題不對": SAMPLE.replace("## What's new", "## News"),
            "少了下載區": SAMPLE.replace("- Supports 1.8.9\n\n<!-- download -->", "- Supports 1.8.9"),
            "欄位拼錯": SAMPLE.replace("prev: 9.8", "previous: 9.8"),
        }
        for reason, source in broken.items():
            with self.subTest(reason), self.assertRaises(SystemExit):
                self.assertNotEqual(source, SAMPLE)
                self.build_sample(source)

    def test_missing_log_duplicate_or_unknown_jars_are_rejected(self):
        with tempfile.TemporaryDirectory() as empty, self.assertRaises(SystemExit):
            release_notes.read_source("9.9", pathlib.Path(empty))
        with self.assertRaises(SystemExit):
            release_notes.group_jars("9.9", [jar("9.9", "fabric-all")] * 2)
        with self.assertRaises(SystemExit):
            release_notes.group_jars("9.9", ["Other-9.9.jar"])


if __name__ == "__main__":
    unittest.main()
