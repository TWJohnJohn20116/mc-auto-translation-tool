#!/usr/bin/env python3
"""產生 docs/releases/banner/<語言>/<版本>.webp：每一版三種語言各一張專屬橫幅。

    --version <版本>           產生三張圖，要一起提交
    --version <版本> --check   只核對：圖不存在，或圖上的版本號、日期不對就失敗

日期取自 CHANGELOG.md 的 `## <版本> - <日期>`，版本號含 - 或 _ 時用測試版的招牌。
背景在 docs/releases/banner/blank/，字型是網站的 Lantern Pixel。需要 Pillow。
"""

import argparse
import datetime
import re
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFont

import release_notes

ROOT = release_notes.ROOT
FONTS = ROOT / "website" / "public" / "fonts"
BLANK = ROOT / "docs" / "releases" / "banner" / "blank"
# 大字放不下時改用小字；門檻介於舊圖的 1.3.11-rc2（127 格）與 1.3.0-test.2（138 格）之間。
WIDEST_BIG, WIDEST = 132, 215
ZOOM = 8
VERSION_COLOR, DATE_COLOR, SHADOW = (249, 240, 215), (232, 219, 235), (26, 20, 50)


def release_date(version, changelog):
    match = re.search(rf"^## {re.escape(version)} - (\d{{4}}-\d{{2}}-\d{{2}})$", changelog, re.M)
    if not match:
        raise SystemExit(f"CHANGELOG.md 沒有「## {version} - 日期」，不知道橫幅要寫哪一天")
    try:
        datetime.date.fromisoformat(match[1])
    except ValueError:
        raise SystemExit(f"CHANGELOG.md 的 {version} 日期不存在：{match[1]}") from None
    return match[1]


def load_font(size):
    return ImageFont.truetype(str(FONTS / f"lantern-{size}.woff2"), size * ZOOM)


def text_width(text, font):
    unknown = bytes(font.getmask("\uffff"))
    missing = sorted({char for char in text if bytes(font.getmask(char)) == unknown})
    if missing:
        raise SystemExit(f"像素字型沒有這些字：{' '.join(missing)}")
    return round(font.getlength(text) / ZOOM)


def coverage(size, text, font, cell, x, y):
    """每個點陣格放大成 cell 像素；先畫兩倍大再縮小，半個像素的邊才會平均。"""
    large = Image.new("L", ((text_width(text, font) + 4) * ZOOM, 40 * ZOOM))
    ImageDraw.Draw(large).text((0, 0), text, font=font, fill=255)
    # NEAREST 取每格的中心點；直接用原尺寸畫會有幾格被捨入成別的形狀。
    glyphs = large.resize((large.width // ZOOM, large.height // ZOOM), Image.Resampling.NEAREST)
    glyphs = glyphs.point(lambda value: 255 if value > 127 else 0)
    scaled = glyphs.resize((int(glyphs.width * cell * 2), int(glyphs.height * cell * 2)), Image.Resampling.NEAREST)
    canvas = Image.new("L", (size[0] * 2, size[1] * 2))
    canvas.paste(scaled, (int(x * 2), int(y * 2)))
    return canvas.resize(size, Image.Resampling.BOX)


def write(image, text, font, cell, x, y, color, drop):
    mask = coverage(image.size, text, font, cell, x, y)
    image.paste(SHADOW, mask=ImageChops.offset(mask, 0, drop))
    image.paste(color, mask=mask)


def render(version, date, language):
    kind = "preview" if re.search(r"[-_]", version) else "stable"
    image = Image.open(BLANK / f"{language}-{kind}.webp").convert("RGB")
    font = load_font(24)
    width = text_width(version, font)
    if width > WIDEST:
        raise SystemExit(f"版本號太長，橫幅放不下：{version}")
    big = width <= WIDEST_BIG
    write(image, version, font, 4.5 if big else 3, 54, 118.5 if big else 141, VERSION_COLOR, 9)
    write(image, date, load_font(16), 1.5, 57, 267, DATE_COLOR, 3)
    return image


def differing_pixels(first, second):
    """明顯不同的像素數；壓縮造成的小差異不算。"""
    channels = ImageChops.difference(first.convert("RGB"), second.convert("RGB")).split()
    strongest = ImageChops.lighter(ImageChops.lighter(channels[0], channels[1]), channels[2])
    return sum(strongest.histogram()[96:])


def check(version, date, root=ROOT):
    """回傳有問題的圖。壓縮的誤差是 0，最相近的兩個日期數字也差 25 個像素。"""
    problems = []
    for language in release_notes.TEXT:
        path = release_notes.banner_path(version, language, root)
        if not path.is_file():
            problems.append(f"缺少 {path}")
            continue
        with Image.open(path) as image:
            expected = render(version, date, language)
            if image.size != expected.size or differing_pixels(image, expected) > 8:
                problems.append(f"{path} 的內容不是 {version}／{date}")
    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", required=True)
    parser.add_argument("--check", action="store_true", help="只核對，不寫檔")
    args = parser.parse_args()
    date = release_date(args.version, (ROOT / "CHANGELOG.md").read_text(encoding="utf-8"))
    if not args.check:
        for language in release_notes.TEXT:
            path = release_notes.banner_path(args.version, language)
            path.parent.mkdir(parents=True, exist_ok=True)
            render(args.version, date, language).save(path, quality=88, method=6)
            print(f"已產生 {path.relative_to(ROOT)}")
    problems = check(args.version, date)
    if problems:
        raise SystemExit("\n".join(problems + ["先執行 scripts/ci/release_banner.py --version 再提交"]))
    print(f"三種語言的橫幅都是 {args.version}／{date}")


if __name__ == "__main__":
    main()
