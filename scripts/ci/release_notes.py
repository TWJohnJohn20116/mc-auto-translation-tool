#!/usr/bin/env python3
"""把 docs/releases/source/<版本>.md 變成三份獨立的語言文件，以及 GitHub Release 說明。

    --write           產生 docs/releases/{zh-cn,zh-tw,en}/<版本>.md，要一起提交
    --output <檔案>   產生 Release 說明（簡中），語言按鈕連到上面三份文件

寫法見 docs/agent/CHANGELOG.md。下載區只從傳入的資產清單產生，不手寫第二份檔名；
缺語言、三語不對齊、清單重複或認不出 JAR 都會直接失敗。
"""

import argparse
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPO = "https://github.com/TWJohnJohn20116/mc-auto-translation-tool"
RAW = "https://raw.githubusercontent.com/TWJohnJohn20116/mc-auto-translation-tool/main/docs/"
BLOB = f"{REPO}/blob/main/docs/"
RELATIVE = "../../"  # 從 docs/releases/<語言>/ 回到 docs/
DOWNLOAD = "<!-- download -->"
FIELDS = {"fabric", "loader", "loader-from-26.4", "prev", "record"}
LOADERS = (("fabric", "Fabric"), ("forge", "Forge"), ("neoforge", "NeoForge"))
ICONS = ("lamp", "screen", "shield", "speech", "chest")

TEXT = {
    "zh-cn": {
        "name": "简体中文", "current": "（当前语言）", "docs": "Zh-cn", "brand": "MC 自动翻译工具",
        "kinds": ("正式版", "测试版"), "record": "完整技术记录",
        "headings": ("新内容", "更快更顺", "修好的问题", "升级前先看", "下载"),
        "pick": "先看你的游戏用哪个加载器，再点 Minecraft 版本。**只需要一个文件。**",
        "fabric_all": "下载 Fabric 通用版",
        "range": "支持 {}，会自动对应你的版本。", "api": "还要安装对应版本的 Fabric API。",
        "loader": "需要 Fabric Loader {} 或更高。", "loader_26_4": "Minecraft 26.4 起需要 {}。",
        "gap": "不支持 1.21.2。", "shared": "1.20.1 的文件由 Forge 与 NeoForge 共用。",
        "steps": ("删掉 `mods` 文件夹里旧的 `MCAutoTranslationTool-*.jar`。",
                  "把刚下载的 `.jar` 放进 `mods` 文件夹。", "进入游戏，按 `F8` 开关翻译，按 `U` 打开设置。"),
        "skip": "页面底部的 Source code 是源代码，SHA256SUMS.txt 用来核对文件，都不用下载。",
        "guide": "安装说明", "diff": "与 {} 的代码差异", "history": "所有版本", "group": "QQ 群 1054795488",
    },
    "zh-tw": {
        "name": "繁體中文", "current": "（目前語言）", "docs": "Zh-tw", "brand": "MC 自動翻譯工具",
        "kinds": ("正式版", "測試版"), "record": "完整技術紀錄",
        "headings": ("新內容", "更快更順", "修好的問題", "升級前先看", "下載"),
        "pick": "先看你的遊戲用哪個載入器，再點 Minecraft 版本。**只需要一個檔案。**",
        "fabric_all": "下載 Fabric 通用版",
        "range": "支援 {}，會自動對應你的版本。", "api": "還要安裝對應版本的 Fabric API。",
        "loader": "需要 Fabric Loader {} 或更高。", "loader_26_4": "Minecraft 26.4 起需要 {}。",
        "gap": "不支援 1.21.2。", "shared": "1.20.1 的檔案由 Forge 與 NeoForge 共用。",
        "steps": ("刪掉 `mods` 資料夾裡舊的 `MCAutoTranslationTool-*.jar`。",
                  "把剛下載的 `.jar` 放進 `mods` 資料夾。", "進入遊戲，按 `F8` 開關翻譯，按 `U` 開啟設定。"),
        "skip": "頁面底部的 Source code 是原始碼，SHA256SUMS.txt 用來核對檔案，都不用下載。",
        "guide": "安裝說明", "diff": "與 {} 的程式碼差異", "history": "所有版本", "group": "QQ 群 1054795488",
    },
    "en": {
        "name": "English", "current": " (current language)", "docs": "en", "brand": "MC Auto Translation Tool",
        "kinds": ("full release", "test version"), "record": "Full technical record (in Chinese)",
        "headings": ("What's new", "Smoother play", "Fixed", "Before you update", "Download"),
        "pick": "Check which loader your game uses, then click your Minecraft version. **You only need one file.**",
        "fabric_all": "Download for Fabric",
        "range": "Supports {} and matches your version by itself. ", "api": "Fabric API for your version is also required. ",
        "loader": "Needs Fabric Loader {} or later. ", "loader_26_4": "Minecraft 26.4 and later need {}. ",
        "gap": "1.21.2 is not supported. ", "shared": "Forge and NeoForge share the 1.20.1 file. ",
        "steps": ("Delete the old `MCAutoTranslationTool-*.jar` from your `mods` folder.",
                  "Put the new `.jar` in the `mods` folder.",
                  "In game, press `F8` to toggle translation and `U` to open settings."),
        "skip": "Source code at the bottom of the page is not the mod, and SHA256SUMS.txt is only for "
                "verifying files. You need neither.",
        "guide": "Installation guide", "diff": "Code changes since {}", "history": "All versions",
        "group": "QQ group 1054795488",
    },
}


def changelog_section(version, text):
    match = re.search(
        rf"^## {re.escape(version)}(?: - [^\n]*)?\n(.*?)(?=^## |\Z)", text, re.S | re.M)
    return match.group(1).strip() if match else ""


def outline(language, body):
    """三語必須一致的骨架：段落順序、條目與表格列數、版本號、程式碼片段與連結。"""
    known = TEXT[language]["headings"]
    headings = []
    for title in re.findall(r"^## (.+)$", body, re.M):
        if title not in known:
            raise SystemExit(f"{language} 用了未定義的段落標題：{title}")
        headings.append(known.index(title))
    prose = re.sub(r"\(https?://[^)]+\)|src=\"[^\"]+\"", "", body)
    return {
        "段落順序": headings,
        "條目數": len(re.findall(r"^(?:- |\d+\. )", body, re.M)),
        "表格列數": len(re.findall(r"^\|", body, re.M)),
        "圖示": re.findall(r'src="([^"]+)"', body),
        "提示框": re.findall(r"^> \[!(\w+)\]$", body, re.M),
        "版本號": sorted(set(re.findall(r"\d+(?:\.\d+)+", prose))),
        "程式碼片段": sorted(re.findall(r"`[^`]+`", body)),
        "連結": sorted(re.findall(r"\]\((https?://[^)]+)\)", body)),
    }


def read_source(version, root=ROOT):
    """回傳 (欄位, {語言: 內文})，順便驗證三語都在而且對得上。"""
    path = root / "docs" / "releases" / "source" / f"{version}.md"
    if not path.is_file():
        raise SystemExit(f"缺少 {path}：每一版都要有三語日誌，寫法見 docs/agent/CHANGELOG.md")
    match = re.fullmatch(r"---\n(.*?)---\n(.*)", path.read_text(encoding="utf-8"), re.S)
    if not match:
        raise SystemExit(f"{path} 開頭必須是 --- 包住的欄位")
    fields = dict(line.split(": ", 1) for line in match[1].splitlines() if line.strip())
    if set(fields) - FIELDS:
        raise SystemExit(f"{path} 有認不得的欄位：{sorted(set(fields) - FIELDS)}")
    chunks = re.split(r"^<!-- lang: (\S+) -->$", match[2], flags=re.M)
    if chunks[1::2] != list(TEXT):
        raise SystemExit(f"{path} 必須依序有 {'、'.join(TEXT)} 三段")
    bodies = {language: body.strip() for language, body in zip(chunks[1::2], chunks[2::2])}
    expected = outline("zh-cn", bodies["zh-cn"])
    for language, body in bodies.items():
        if not body.startswith("### ") or body.count(DOWNLOAD) != 1:
            raise SystemExit(f"{path} 的 {language} 必須以 ### 重點開頭，且剛好有一個 {DOWNLOAD}")
        actual = outline(language, body)
        for key, value in expected.items():
            if actual[key] != value:
                raise SystemExit(f"{path} 的 {language} 與 zh-cn 不對齊，{key}：{actual[key]} ≠ {value}")
    return fields, bodies


def version_key(label):
    return [int(number) for number in re.findall(r"\d+", label)]


def group_jars(version, names):
    prefix = f"MCAutoTranslationTool-{version}-"
    jars = [name for name in names if name.endswith(".jar")]
    if len(set(jars)) != len(jars):
        raise SystemExit("資產清單有重複的 JAR")
    groups = {key: [] for key, _ in LOADERS}
    for name in jars:
        target = name[len(prefix):-len(".jar")] if name.startswith(prefix) else ""
        match = re.fullmatch(r"mc([0-9][0-9.x-]*?)-(fabric|forge|neoforge|forge-neoforge)", target)
        if target == "fabric-all":
            groups["fabric"].append(("", name))
        elif match and match[2] == "forge-neoforge":
            groups["forge"].append((match[1], name))
            groups["neoforge"].append((match[1], name))
        elif match:
            groups[match[2]].append((match[1], name))
        else:
            raise SystemExit(f"認不出的可安裝 JAR：{name}")
    return {key: sorted(rows, key=lambda row: version_key(row[0])) for key, rows in groups.items()}


def download_section(version, names, fields, language, assets):
    text = TEXT[language]
    groups = group_jars(version, names)
    comma = ", " if language == "en" else "、"
    rows = []
    for key, title in LOADERS:
        if not groups[key]:
            continue
        links = []
        for label, name in groups[key]:
            shown = label.replace("-", "&nbsp;–&#8288;&nbsp;") if label else text["fabric_all"]
            links.append(f'<a href="{REPO}/releases/download/v{version}/{name}"><b>{shown}</b></a>')
        notes = []
        if key == "fabric":
            if fields.get("fabric"):
                notes.append(text["range"].format(fields["fabric"].replace("–", " – ").replace(", ", comma)))
            notes.append(text["api"])
            if fields.get("loader"):
                notes.append(text["loader"].format(fields["loader"]))
            if fields.get("loader-from-26.4"):
                notes.append(text["loader_26_4"].format(fields["loader-from-26.4"]))
        if key == "forge" and any(label == "1.21-1.21.5" for label, _ in groups[key]):
            notes.append(text["gap"])
        if any(name.endswith("-forge-neoforge.jar") for _, name in groups[key]):
            notes.append(text["shared"])
        note = f"<br><sub>{''.join(notes).strip()}</sub>" if notes else ""
        rows.append(
            f'<tr>\n<td width="130" align="center"><img src="{assets}readme/loader-{key}.svg" width="40" alt="">'
            f"<br><b>{title}</b></td>\n<td>{' · '.join(links)}{note}</td>\n</tr>")
    if not rows:
        raise SystemExit(f"{version} 沒有任何可安裝 JAR")
    steps = [f"{number}. {step}" for number, step in enumerate(text["steps"], 1)]
    return "\n".join([f"## {text['headings'][-1]}", "", text["pick"], "", "<table>", *rows, "</table>", "",
                      *steps, "", f"<sub>{text['skip']}</sub>"])


def language_tabs(version, language, assets, pages):
    """和 README 同一排按鈕；目前語言是亮起的，點其他語言會打開那份獨立文件。"""
    tabs = []
    for key, text in TEXT.items():
        selected = key == language
        label = text["name"] + (text["current"] if selected else "")
        tabs.append(f"[![{label}]({assets}readme/lang-{key}-{'on' if selected else 'off'}.svg)]"
                    f"({pages}releases/{key}/{version}.md)")
    return " ".join(tabs)


def changelog_anchor(version, text):
    """GitHub 標題錨點：轉小寫、去掉標點、空白換成連字號。"""
    heading = re.search(rf"^## ({re.escape(version)}(?: - [^\n]*)?)$", text, re.M)
    return re.sub(r"[^\w\- ]", "", heading[1].strip().lower()).replace(" ", "-")


def banner_path(version, language, root=ROOT):
    return root / "docs" / "releases" / "banner" / language / f"{version}.webp"


def missing_banners(version, root=ROOT):
    """缺少專屬橫幅的語言；這些頁面會退回沒有版本號的通用圖。"""
    return [language for language in TEXT if not banner_path(version, language, root).is_file()]


def render(version, names, changelog, language, *, release=False, root=ROOT):
    """release=True 時是 Release 說明：網址用絕對路徑，技術紀錄直接收在頁尾。"""
    fields, bodies = read_source(version, root)
    text, body = TEXT[language], bodies[language]
    assets, pages = (RAW, BLOB) if release else (RELATIVE, RELATIVE)
    preview = re.search(r"[-_]", version) is not None
    banner = version
    if not banner_path(version, language, root).is_file():
        banner = "preview" if preview else "stable"

    body = body.replace(DOWNLOAD, download_section(version, names, fields, language, assets))
    body = body.replace('src="../readme/', f'src="{assets}readme/')
    for title, icon in zip(text["headings"], ICONS):
        body = body.replace(f"\n## {title}\n",
                            f'\n## <img src="{assets}readme/icon-{icon}.svg" width="26" alt=""> {title}\n')
    parts = [
        f'<p align="center"><img src="{assets}releases/banner/{language}/{banner}.webp" width="900" '
        f'alt="{text["brand"]} {version} {text["kinds"][preview]}"></p>',
        language_tabs(version, language, assets, pages), body,
    ]

    record = changelog_section(version, changelog) if fields.get("record") != "no" else ""
    links = [f"[{text['guide']}]({pages}{text['docs']}/USER_GUIDE.md)"]
    if record and release:
        parts.append(f"<details>\n<summary><b>{text['record']}</b></summary>\n\n{record}\n\n</details>")
    elif record:
        links.insert(0, f"[{text['record']}]({pages}../CHANGELOG.md#{changelog_anchor(version, changelog)})")
    if fields.get("prev"):
        links.append(f"[{text['diff'].format(fields['prev'])}]({REPO}/compare/v{fields['prev']}...v{version})")
    links += [f"[{text['history']}]({REPO}/releases)", text["group"]]
    parts.append("---\n\n" + " · ".join(links))
    return "\n\n".join(parts) + "\n"


def render_page(version, names, changelog, language, root=ROOT):
    notice = f"<!-- 由 scripts/ci/release_notes.py 產生，請改 docs/releases/source/{version}.md -->\n\n"
    return notice + render(version, names, changelog, language, root=root)


def page_path(version, language, root=ROOT):
    return root / "docs" / "releases" / language / f"{version}.md"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", required=True)
    parser.add_argument("--assets", type=Path, required=True, help="每行一個檔名的可安裝清單")
    action = parser.add_mutually_exclusive_group(required=True)
    action.add_argument("--write", action="store_true", help="產生三份語言文件")
    action.add_argument("--output", type=Path, help="產生 Release 說明")
    args = parser.parse_args()
    names = [line.strip() for line in args.assets.read_text(encoding="utf-8").splitlines() if line.strip()]
    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    for language in TEXT:
        path = page_path(args.version, language)
        page = render_page(args.version, names, changelog, language)
        if args.write:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(page, encoding="utf-8", newline="\n")
            print(f"已產生 {path.relative_to(ROOT)}")
        elif not path.is_file() or path.read_text(encoding="utf-8") != page:
            # Release 上的按鈕會連到這三份文件；不存在或內容過期時不能發布。
            raise SystemExit(f"{path.relative_to(ROOT)} 不存在或已過期，先執行 release_notes.py --write 並提交")
    # 通用圖不會讓頁面破圖，所以缺圖不擋發布；但要說出來，否則會一直沒人發現。
    for language in missing_banners(args.version):
        print(f"::warning::缺少專屬橫幅 docs/releases/banner/{language}/{args.version}.webp，"
              "改用沒有版本號的通用圖")
    if args.output:
        release = render(args.version, names, changelog, "zh-cn", release=True)
        args.output.write_text(release, encoding="utf-8", newline="\n")
        print(f"Release 說明已產生，列出 {sum(n.endswith('.jar') for n in names)} 顆可安裝 JAR")


if __name__ == "__main__":
    main()
