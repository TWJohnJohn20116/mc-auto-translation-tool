"""用 Anthropic 相容端點審查 PR：行內意見走 review API，摘要寫回 PR 描述。

端點與金鑰來自環境變數（AI_RELAY_BASE／AI_RELAY_KEY），模型是 AI_RELAY_MODEL。
只依賴標準庫與 runner 內建的 gh，不碰 Gradle、不執行專案程式碼。

為什麼用 streaming：中轉前面是 Cloudflare，非串流的長請求會 524（origin timeout 約 100 秒）。
"""

from __future__ import annotations

import fnmatch
from concurrent.futures import ThreadPoolExecutor
import json
import os
import pathlib
import re
import subprocess
import sys
import tomllib
import urllib.error
import urllib.request

# 思考與正文共用這個配額：大上下文會讓模型自發產生十萬字元級的思考，
# 32000 被吃掉後正文就是 0 字元。拉到 64000 讓思考完還有空間。
MAX_OUTPUT_TOKENS = 64_000
# 不要送 thinking／reasoning_effort 參數：
# - reasoning_effort 會讓中轉回應的 JSON 損壞；
# - 送 thinking.enabled 反而讓大 diff 的思考失控（實測 104813 字元思考、text 卻是 0 字元），
#   budget_tokens 也約束不住。預設行為（自然思考約 5000 字元）才是可用狀態。
MAX_DETAIL_CHARS = 40_000
# 不設 diff 上限，但上下文要避免單檔爆量：整份 repo 的變更檔可能很大。
MAX_FILE_CHARS = 200_000
# 上下文越大、模型思考越久。200k 字元已足夠判斷，再多只是餵它胡思亂想。
MAX_CONTEXT_CHARS = 200_000
MAX_KNOWLEDGE_CHARS = 8_000
# 低嚴重度只放摘要表，不貼行內，降低噪音。
INLINE_SEVERITIES = {"高", "中"}
# 這些路徑只做摘要：文件與產物不需要逐行意見。
SUMMARY_ONLY_PATHS = ("docs/", "downloads/", "README.md", "CHANGELOG.md", ".github/ISSUE_TEMPLATE/")
# 維護者在 PR 留言 `@ai-review ignore <檔案:行號>` 或 `<關鍵字>` 時，之後不再提同一則。
IGNORE_RE = re.compile(r"@ai-review\s+ignore\s+(\S+)")

DEFAULT_USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

BODY_START = "<!-- ai-review:start -->"
BODY_END = "<!-- ai-review:end -->"
STATE_PREFIX = "<!-- ai-review-state:"
STATE_RE = re.compile(r"<!-- ai-review-state:(.*?)-->", re.DOTALL)

PROMPT = '''你是這個倉庫的程式碼審查者。以下是某個 PR 的 diff，以及專案慣例與變更檔案的完整內容。

只輸出一個 JSON 物件，不要有其他文字、不要 markdown 程式碼圍欄：
{
  "summary": "一兩句話說明這個 PR 做了什麼",
  "risk": "一兩句話說明主要風險，沒有就寫「無」",
  "effort": 3,
  "minutes": 20,
  "walkthrough": [
    {"file": "相對路徑", "summary": "這個檔案改了什麼，一句話"}
  ],
  "findings": [
    {"file": "相對路徑", "line": 123, "severity": "高", "category": "bug", "problem": "問題", "fix": "怎麼修", "suggestion": "可直接取代該行的程式碼；不適合就空字串"}
  ],
  "suggested_tests": ["具體的測試案例；沒有就空陣列"],
  "title_suggestion": "PR 標題不清楚時給一個更好的；清楚就空字串",
  "changelog": "一行 CHANGELOG 條目（例如「- 修正 X 在 Y 情況下的行為」）；不值得記就空字串"
}

欄位說明：
- `effort` 是 1 到 5 的整數（1 很簡單、5 很複雜）。
- `minutes` 是估計的審查時間（整數，分鐘）。
- `walkthrough` 逐檔說明變更，每個變更檔案一項；只寫「改了什麼」，不要評價。
- `suggested_tests` 只在變更涉及邏輯但沒有對應測試時提出；沒有就空陣列。
- `suggestion` 是**可直接取代該行的完整程式碼**（含縮排），GitHub 會渲染成可一鍵套用的建議。
  只有當你確定整行該怎麼寫時才填；需要改多行、或只是方向性建議，就留空字串。
- `title_suggestion` 只在 PR 標題少於 10 字、或只是 fix／update 這種空泛標題時填。
- `changelog` 是給使用者看的那一行，不要寫內部重構。

規則：
- `line` 必須是**新檔案**的行號（diff 中 + 那一側），指到真正有問題的那一行。
- `severity` 只能是 高、中、低。
- `category` 只能是 bug、security、nitpick、question、test 其中一個：
  bug 是會壞的邏輯；security 是安全問題；nitpick 是可讀性與風格；
  question 是需要作者確認的設計疑問；test 是缺少的測試。
- 只報真正的問題：正確性、邊界條件、資源洩漏、時序錯誤、專案慣例違反。不要格式建議、不要讚美。
- **深入分析再輸出**：逐一看過每個變更檔案的邊界條件（空值、0、null、空集合）、錯誤路徑、
  併發與時序、以及與專案慣例的衝突，再決定哪些是真的問題。寧可少報，不要漏報。
- 沒有問題時 findings 是空陣列 []。
- 全部用繁體中文。不要輸出分析過程。
- **不要臆測外部套件或 action 的版本是否存在**：你的知識可能過期。
- **以下面的專案慣例與完整檔案為準**：它們比你的先驗知識可靠。不要回報已被慣例說明排除的問題。

'''


def group(title: str) -> None:
    """GitHub Actions 的可折疊區塊。"""
    print(f"::group::{title}", flush=True)


def endgroup() -> None:
    print("::endgroup::", flush=True)


def run(cmd: list[str], **kwargs) -> str:
    result = subprocess.run(cmd, capture_output=True, text=True, check=True, **kwargs)
    return result.stdout


def read_base_file(name: str) -> str:
    """優先讀 base 分支的檔案：PR 可以改它，不能讓它自己寫規則。"""
    base_ref = os.environ.get("BASE_REF", "").strip()
    if base_ref:
        try:
            return run(["git", "show", f"origin/{base_ref}:{name}"])
        except subprocess.CalledProcessError:
            pass
    try:
        return pathlib.Path(name).read_text(encoding="utf-8")
    except OSError:
        return ""


def load_config() -> dict:
    """讀 .ai-review.toml；壞掉時回空 dict，讓預設值接手。"""
    text = read_base_file(".ai-review.toml")
    if not text:
        return {}
    try:
        return tomllib.loads(text)
    except tomllib.TOMLDecodeError:
        print("::warning::.ai-review.toml 解析失敗，使用預設值")
        return {}


def load_ignore() -> list[str]:
    """讀 .ai-reviewignore（gitignore 語法，只支援 * 與 **）。"""
    text = read_base_file(".ai-reviewignore")
    patterns: list[str] = []
    for line in text.splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        patterns.append(line)
    return patterns


def is_ignored_path(path: str, patterns: list[str]) -> bool:
    return any(fnmatch.fnmatch(path, pattern) for pattern in patterns)


def load_knowledge() -> str:
    """從 AGENTS.md 抽出與審查相關的兩節，餵給模型減少誤報。

    優先讀 base 分支的版本：PR 可以改 AGENTS.md，用它當規則等於讓 PR 自己寫考題。
    """
    text = ""
    base_ref = os.environ.get("BASE_REF", "").strip()
    if base_ref:
        try:
            text = run(["git", "show", f"origin/{base_ref}:AGENTS.md"])
        except subprocess.CalledProcessError:
            text = ""
    if not text:
        try:
            text = pathlib.Path("AGENTS.md").read_text(encoding="utf-8")
        except OSError:
            return ""
    parts = []
    for title in ("## 修改 CI 的規則", "## 其他專案慣例"):
        match = re.search(rf"{re.escape(title)}\n(.*?)(?=\n## |\Z)", text, re.DOTALL)
        if match:
            parts.append(match.group(1).strip())
    return "\n\n".join(parts)[:MAX_KNOWLEDGE_CHARS]


def changed_files(diff: str) -> list[str]:
    return re.findall(r"^\+\+\+ b/(.+)$", diff, re.MULTILINE)


def load_context(diff: str) -> str:
    """附上變更檔案的完整內容，讓模型看得到呼叫端與型別。

    diff 的 +++ b/ 路徑來自 PR，可能是 ../../etc/passwd 這種穿越路徑，
    所以只接受解析後仍落在工作區內的檔案。
    """
    root = pathlib.Path.cwd().resolve()
    blocks: list[str] = []
    total = 0
    for path in changed_files(diff):
        try:
            candidate = (root / path).resolve()
        except (OSError, ValueError):
            continue
        if root not in candidate.parents:
            print(f"::warning::跳過工作區外的路徑：{path}")
            continue
        try:
            text = candidate.read_text(encoding="utf-8", errors="replace")
        except OSError:
            continue
        if len(text) > MAX_FILE_CHARS:
            text = text[:MAX_FILE_CHARS] + "\n…（檔案過長，已截斷）"
        block = f"### {path}\n```\n{text}\n```"
        if total + len(block) > MAX_CONTEXT_CHARS:
            blocks.append("（其餘檔案略）")
            break
        blocks.append(block)
        total += len(block)
    return "\n\n".join(blocks)


def call_relay(base: str, key: str, model: str, fixed: str, variable: str = "") -> tuple[str, str]:
    """回傳（模型輸出, 思考過程）。

    `fixed` 是跨請求不變的前綴（審查規則與專案慣例），標上 cache_control 讓中轉快取；
    `variable` 是每次不同的部分（檔案內容與 diff）。實測快取命中後 input_tokens 從 1018 降到 250。
    """
    if variable:
        content: object = [
            {"type": "text", "text": fixed, "cache_control": {"type": "ephemeral"}},
            {"type": "text", "text": variable},
        ]
    else:
        content = fixed
    body = {
        "model": model,
        "max_tokens": MAX_OUTPUT_TOKENS,
        "stream": True,

        "messages": [{"role": "user", "content": content}],
    }
    request = urllib.request.Request(
        base.rstrip("/") + "/v1/messages",
        data=json.dumps(body).encode(),
        headers={
            "x-api-key": key,
            "anthropic-version": "2023-06-01",
            "content-type": "application/json",
            "accept": "text/event-stream",
            "user-agent": os.environ.get("AI_RELAY_USER_AGENT", DEFAULT_USER_AGENT),
        },
        method="POST",
    )
    text_parts: list[str] = []
    think_parts: list[str] = []
    received = 0
    reported = 0
    with urllib.request.urlopen(request, timeout=1800) as response:
        for raw in response:
            line = raw.decode("utf-8", "replace").strip()
            if not line.startswith("data:"):
                continue
            payload = line[5:].strip()
            if payload == "[DONE]":
                break
            try:
                event = json.loads(payload)
            except json.JSONDecodeError:
                continue
            if event.get("type") != "content_block_delta":
                continue
            delta = event.get("delta", {})
            kind = delta.get("type")
            if kind == "text_delta":
                chunk = delta.get("text", "")
                text_parts.append(chunk)
                received += len(chunk)
            elif kind == "thinking_delta":
                chunk = delta.get("thinking", "")
                think_parts.append(chunk)
                received += len(chunk)
            if received - reported >= 20000:
                print(f"      串流中：已接收 {received} 字元…", flush=True)
                reported = received
    return "".join(text_parts).strip(), "".join(think_parts).strip()


def _iter_json_objects(text: str):
    """逐一產出 text 中語法上完整的 {...}，字串內的括號不算。"""
    for start, char in enumerate(text):
        if char != "{":
            continue
        depth = 0
        in_string = False
        escaped = False
        for index in range(start, len(text)):
            current = text[index]
            if in_string:
                if escaped:
                    escaped = False
                elif current == "\\":
                    escaped = True
                elif current == '"':
                    in_string = False
                continue
            if current == '"':
                in_string = True
            elif current == "{":
                depth += 1
            elif current == "}":
                depth -= 1
                if depth == 0:
                    yield text[start : index + 1]
                    break


def parse_report(text: str) -> dict | None:
    """從模型輸出找出含 findings 的 JSON 物件；容忍前後夾雜的推理。"""
    for chunk in _iter_json_objects(text):
        try:
            data = json.loads(chunk)
        except json.JSONDecodeError:
            continue
        if isinstance(data, dict) and "findings" in data:
            return data
    return None


def commentable_lines(diff: str) -> dict[str, set[int]]:
    """回傳每個檔案在新版本裡「GitHub 允許留言」的行號集合。"""
    allowed: dict[str, set[int]] = {}
    path = None
    new_line = 0
    for line in diff.splitlines():
        if line.startswith("+++ b/"):
            path = line[6:]
            allowed.setdefault(path, set())
            continue
        if line.startswith("@@"):
            match = re.match(r"@@ -\d+(?:,\d+)? \+(\d+)(?:,\d+)? @@", line)
            if match:
                new_line = int(match.group(1))
            continue
        if path is None:
            continue
        if line.startswith("+") and not line.startswith("+++"):
            allowed[path].add(new_line)
            new_line += 1
        elif line.startswith(" "):
            allowed[path].add(new_line)
            new_line += 1
    return allowed


def finding_key(item: dict) -> str:
    """跨輪比對用的鍵：行號可能漂移，所以用檔案＋問題前 40 字。"""
    return f"{item.get('file')}::{str(item.get('problem', ''))[:40]}"


def load_ignored(repo: str, number: str) -> set[str]:
    """讀 PR 的一般留言，收集 `@ai-review ignore ...` 的內容。"""
    if not repo:
        return set()
    try:
        out = run(["gh", "api", f"repos/{repo}/issues/{number}/comments?per_page=100", "--jq", "[.[].body]"])
    except subprocess.CalledProcessError:
        return set()
    try:
        bodies = json.loads(out)
    except json.JSONDecodeError:
        return set()
    ignored: set[str] = set()
    for body in bodies:
        for match in IGNORE_RE.finditer(str(body)):
            ignored.add(match.group(1).strip())
    return ignored


def is_ignored(item: dict, ignored: set[str]) -> bool:
    """位置或問題關鍵字被忽略就跳過。"""
    if not ignored:
        return False
    location = f"{item.get('file')}:{item.get('line')}"
    if location in ignored:
        return True
    problem = str(item.get("problem", ""))
    return any(token in problem for token in ignored if ":" not in token)


SEVERITY_ORDER = {"高": 3, "中": 2, "低": 1}

# 被刪除的 public／protected 方法簽名。
SIGNATURE_RE = re.compile(r"^-\s*(?:public|protected)\s+(?:static\s+)?(?:final\s+)?[\w<>\[\], .]+\s+(\w+)\s*\(")


def contract_scan(diff: str) -> list[str]:
    """被刪除的方法簽名、但 repo 其他檔案還在呼叫 → 可能是漏改的呼叫端。"""
    hits: list[str] = []
    checked = 0
    for line in diff.splitlines():
        if line.startswith("---"):
            continue
        match = SIGNATURE_RE.match(line)
        if not match:
            continue
        checked += 1
        if checked > 20:
            break
        name = match.group(1)
        try:
            found = subprocess.run(
                ["grep", "-rln", f"{name}(", "--include=*.java", "."],
                capture_output=True, text=True, timeout=20,
            ).stdout.strip()
        except (subprocess.SubprocessError, OSError):
            continue
        callers = [item for item in found.splitlines() if item.strip()]
        if len(callers) > 1:
            hits.append(f"`{name}()`：仍有 {len(callers)} 個檔案引用")
    return sorted(set(hits))[:10]


def grade(findings: list[dict]) -> str:
    """A（無問題）到 D（多個高嚴重度）。"""
    high = sum(1 for item in findings if item.get("severity") == "高")
    mid = sum(1 for item in findings if item.get("severity") == "中")
    if high >= 2:
        return "D"
    if high == 1 or mid >= 3:
        return "C"
    if mid:
        return "B"
    return "A"


def meets_threshold(severity: str, threshold: str) -> bool:
    """嚴重度是否達到貼行內的門檻。"""
    return SEVERITY_ORDER.get(severity, 0) >= SEVERITY_ORDER.get(threshold, 2)


def is_summary_only(path: str, paths: tuple[str, ...] = SUMMARY_ONLY_PATHS) -> bool:
    return any(path.startswith(prefix) or path == prefix for prefix in paths)


def load_previous(number: str) -> dict:
    """從 PR 描述讀出上一輪的狀態。"""
    body = run(["gh", "pr", "view", number, "--json", "body", "--jq", ".body"])
    match = STATE_RE.search(body)
    if not match:
        return {}
    try:
        return json.loads(match.group(1))
    except json.JSONDecodeError:
        return {}


def annotate(findings: list[dict], previous: dict) -> tuple[list[dict], list[dict]]:
    """標記新增／仍存在，並回傳已解決的清單。"""
    seen = {finding_key(item) for item in previous.get("findings", [])}
    current: list[dict] = []
    for item in findings:
        item["status"] = "仍存在" if finding_key(item) in seen else "新增"
        current.append(item)
    now = {finding_key(item) for item in current}
    resolved = [item for item in previous.get("findings", []) if finding_key(item) not in now]
    return current, resolved


def md_safe(text: str) -> str:
    """避免模型輸出破壞 markdown 結構（表格直線、程式碼圍欄、HTML 標籤）。"""
    cleaned = str(text).replace("```", "ʼʼʼ").replace("|", "\\|")
    return cleaned.replace("<", "&lt;").replace(">", "&gt;")


CATEGORY_LABELS = {
    "bug": "重要",
    "security": "安全",
    "nitpick": "吹毛求疵",
    "question": "待確認",
    "test": "測試",
}


def render_summary(report: dict, findings: list[dict], resolved: list[dict],
                   inline_count: int, extras: dict) -> str:
    """組出放在 PR 描述底部的摘要區塊。"""
    summary = str(report.get("summary", "")).strip() or "（模型未提供摘要）"
    risk = str(report.get("risk", "")).strip() or "無"
    lines = [
        "### 摘要",
        "| 項目 | 內容 |",
        "| --- | --- |",
        f"| 變更範圍 | {summary} |",
        f"| 主要風險 | {risk} |",
        f"| 意見 | {len(findings)} 則（行內 {inline_count} 則） |",
        f"| 評級 | {extras.get('grade', 'A')} |",
    ]
    effort = report.get("effort")
    minutes = report.get("minutes")
    if isinstance(effort, int) and 1 <= effort <= 5:
        lines.append(f"| 審查工作量 | {effort}/5（約 {minutes if isinstance(minutes, int) else '?'} 分鐘） |")
    impact = extras.get("impact") or []
    if impact:
        shown = "、".join(impact[:6]) + (f" 等 {len(impact)} 項" if len(impact) > 6 else "")
        lines.append(f"| 影響範圍 | {shown} |")
    if extras.get("size"):
        lines.append(f"| PR 大小 | {extras['size']} |")
    breaking = extras.get("breaking") or []
    if breaking:
        lines.append(f"| 破壞性變更 | {'、'.join(breaking)}（使用者升級後會失效） |")
    walkthrough = report.get("walkthrough")
    if isinstance(walkthrough, list) and walkthrough:
        lines += ["", "### 逐檔說明", "| 檔案 | 變更 |", "| --- | --- |"]
        for entry in walkthrough:
            if isinstance(entry, dict) and entry.get("file"):
                lines.append(f"| `{entry['file']}` | {entry.get('summary', '')} |")
    # 只列本輪新增，其餘收進 details，避免同一批意見每輪重複佔版面。
    fresh = [item for item in findings if item.get("status") == "新增"]
    carried = [item for item in findings if item.get("status") != "新增"]
    if fresh:
        lines += ["", "### 審查意見", "| 位置 | 嚴重度 | 類型 | 問題 | 修法 |", "| --- | --- | --- | --- | --- |"]
        for item in fresh:
            label = CATEGORY_LABELS.get(str(item.get("category", "")), "")
            lines.append(
                f"| `{item['file']}:{item['line']}` | {item['severity']} | {label} "
                f"| {md_safe(item['problem'])} | {md_safe(item['fix'])} |"
            )
    elif not carried:
        lines += ["", "### 審查意見", "沒有發現問題。"]
    if carried:
        lines += ["", f"<details><summary>前幾輪仍未處理的意見（{len(carried)} 則）</summary>", "",
                  "| 位置 | 嚴重度 | 問題 |", "| --- | --- | --- |"]
        for item in carried:
            lines.append(f"| `{item['file']}:{item['line']}` | {item['severity']} | {md_safe(item['problem'])} |")
        lines += ["", "</details>"]
    if resolved:
        lines += ["", "### 上一輪已解決", "| 位置 | 問題 |", "| --- | --- |"]
        for item in resolved:
            lines.append(f"| `{item['file']}:{item.get('line', '?')}` | {md_safe(item['problem'])} |")
    tests = report.get("suggested_tests")
    if isinstance(tests, list) and tests:
        lines += ["", "### 建議補的測試"]
        for test in tests:
            lines.append(f"- {test}")
    version_issues = extras.get("version_issues") or []
    if version_issues:
        lines += ["", "### 版本一致性", "| 問題 |", "| --- |"]
        for issue in version_issues:
            lines.append(f"| {issue} |")
    deps = extras.get("dependencies") or []
    if deps:
        lines += ["", "### 相依性版本變更", "| 項目 |", "| --- |"]
        for dep in deps:
            lines.append(f"| {dep} |")
    trace = extras.get("trace") or []
    if trace:
        lines += ["", "### 審查過程", "| 步驟 |", "| --- |"]
        for item in trace:
            lines.append(f"| {item} |")
    contracts = extras.get("contracts") or []
    if contracts:
        lines += ["", "### 可能的漏改呼叫端", "| 簽名 |", "| --- |"]
        for item in contracts:
            lines.append(f"| {item} |")
    failed = extras.get("failed") or []
    if failed:
        lines += ["", "### 未完成審查的檔案", "| 檔案 |", "| --- |"]
        for path in failed:
            lines.append(f"| `{path}` |")
        lines += ["", "> 這些檔案呼叫失敗或輸出格式錯誤，**不代表沒有問題**。"]
    title = str(report.get("title_suggestion", "")).strip()
    if title:
        lines += ["", "### 建議的 PR 標題", f"`{title}`"]
    changelog = str(report.get("changelog", "")).strip()
    if changelog:
        lines += ["", "### 建議的 CHANGELOG 條目", "```", changelog, "```"]
    return "\n".join(lines)


CONVENTIONAL_RE = re.compile(r"^(feat|fix|chore|docs|test|refactor|perf|build|ci)(\([^)]+\))?: .+")

SECURITY_PROMPT = """你是安全審查者。以下是某個 PR 的 diff。

只看安全問題：硬編碼的憑證或金鑰、注入（命令／SQL／模板）、路徑穿越、不安全的反序列化、
權限提升、未驗證的輸入、競態條件、資訊洩漏（把敏感值寫進 log 或錯誤訊息）。
不要提一般程式碼風格或可讀性。

只輸出 JSON：
{"findings": [{"file": "相對路徑", "line": 123, "severity": "高", "problem": "問題", "fix": "修法"}]}
沒有安全問題時 findings 是空陣列。全部用繁體中文。

diff：
"""


def apply_labels(repo: str, number: str, diff: str, mapping: dict) -> list[str]:
    """依變更路徑加 PR 標籤。"""
    if not mapping:
        return []
    files = changed_files(diff)
    labels = sorted({str(label) for prefix, label in mapping.items()
                     if any(path.startswith(prefix) for path in files)})
    if not labels:
        return []
    args = ["gh", "api", "-X", "POST", f"repos/{repo}/issues/{number}/labels"]
    for label in labels:
        args += ["-f", f"labels[]={label}"]
    try:
        subprocess.run(args, check=True, capture_output=True, text=True)
    except subprocess.CalledProcessError as error:
        print(f"::warning::加標籤失敗：{(error.stderr or '')[:150]}")
        return []
    return labels


def check_commits(repo: str, number: str) -> list[str]:
    """回傳不符合 Conventional Commits 的 commit 標題。"""
    try:
        out = run(["gh", "pr", "view", number, "--repo", repo, "--json", "commits"])
        commits = json.loads(out).get("commits", [])
    except (subprocess.CalledProcessError, json.JSONDecodeError):
        return []
    bad: list[str] = []
    for commit in commits:
        title = str(commit.get("messageHeadline", "")).strip()
        if title and not CONVENTIONAL_RE.match(title):
            bad.append(title)
    return bad


def fill_description(repo: str, number: str, report: dict) -> bool:
    """PR 描述幾乎空白時，用摘要補一份骨架；有內容就不動。"""
    try:
        body = run(["gh", "pr", "view", number, "--repo", repo, "--json", "body", "--jq", ".body"]).strip()
    except subprocess.CalledProcessError:
        return False
    if len(body) > 80:
        return False
    summary = str(report.get("summary", "")).strip()
    if not summary:
        return False
    filled = (
        f"## 變更\n\n{summary}\n\n"
        "<sub>由 AI 審查自動補上；原始描述保留在下方。</sub>\n\n"
        f"<details>\n<summary>原始描述</summary>\n\n{body or '（空白）'}\n\n</details>"
    )
    try:
        subprocess.run(["gh", "pr", "edit", number, "--repo", repo, "--body", filled],
                       check=True, capture_output=True, text=True)
    except subprocess.CalledProcessError:
        return False
    return True


def security_scan(base: str, key: str, model: str, diff: str) -> list[dict]:
    """額外跑一輪只看安全的審查，回傳附加的 findings。"""
    try:
        output, _ = call_relay(base, key, model, SECURITY_PROMPT, "\n" + diff)
    except Exception:  # noqa: BLE001
        return []
    report = parse_report(output)
    if not report:
        return []
    extra: list[dict] = []
    for item in report.get("findings", []):
        if isinstance(item, dict) and item.get("file"):
            item["problem"] = "（安全）" + str(item.get("problem", ""))
            extra.append(item)
    return extra


# 已知的設定鍵：diff 刪掉任何一個都算破壞性變更。
CONFIG_KEYS = (
    "translate-chat", "translate-other", "disabled-kinds",
    "target-language", "source-language", "quality-mode",
)


def load_platform_map() -> dict[str, str]:
    """從 settings.gradle 的 platformProjects 取出 {路徑: 專案名}。"""
    text = read_base_file("settings.gradle")
    match = re.search(r"def platformProjects = \[(.*?)\n\]", text, re.DOTALL)
    if not match:
        return {}
    mapping: dict[str, str] = {}
    for line in match.group(1).splitlines():
        line = line.split("//")[0]
        entry = re.match(r'\s*"([^"]+)"\s*:\s*"([^"]+)"', line)
        if entry:
            mapping[entry.group(2)] = entry.group(1)
    return mapping


def impact_analysis(diff: str, platform_map: dict[str, str]) -> list[str]:
    """哪些平台目標會受這次變更影響。"""
    files = changed_files(diff)
    hits: list[str] = []
    if any(path.startswith("translator-core/") for path in files):
        hits.append("translator-core（全部平台共用）")
    for path, project in platform_map.items():
        if any(f == path or f.startswith(path + "/") for f in files):
            hits.append(project)
    return sorted(set(hits))


def version_consistency() -> list[str]:
    """檢查 mod_version 與 UserAgent.java 是否同步。"""
    issues: list[str] = []
    try:
        props = pathlib.Path("gradle.properties").read_text(encoding="utf-8")
    except OSError:
        return issues
    match = re.search(r"^mod_version\s*=\s*(\S+)", props, re.MULTILINE)
    if not match:
        return issues
    version = match.group(1).strip()
    for path in pathlib.Path("translator-core/src/main/java").rglob("UserAgent.java"):
        try:
            text = path.read_text(encoding="utf-8")
        except OSError:
            continue
        found = re.search(r'VALUE\s*=\s*"([^"]+)"', text)
        if found and found.group(1) != version:
            issues.append(f"UserAgent.java 的版本 {found.group(1)} 與 mod_version {version} 不一致")
    return issues


def breaking_changes(diff: str) -> list[str]:
    """diff 刪掉的設定鍵（使用者升級後會失效）。"""
    hits: set[str] = set()
    for line in diff.splitlines():
        if not line.startswith("-") or line.startswith("---"):
            continue
        for key in CONFIG_KEYS:
            if key in line:
                hits.add(key)
    return sorted(hits)


def size_warning(diff: str) -> str:
    """PR 過大時給拆分建議。"""
    files = len(changed_files(diff))
    added = sum(1 for line in diff.splitlines() if line.startswith("+") and not line.startswith("+++"))
    if files > 20 or added > 800:
        return f"{files} 個檔案、{added} 行新增；建議拆成多個 PR"
    return ""


def file_history(diff: str) -> str:
    """變更檔案最近幾筆 commit，當作歷史脈絡餵給模型。"""
    blocks: list[str] = []
    for path in changed_files(diff)[:10]:
        try:
            log = run(["git", "log", "-3", "--oneline", "--", path]).strip()
        except subprocess.CalledProcessError:
            continue
        if log:
            blocks.append(f"### {path}\n{log}")
    return "\n\n".join(blocks)


def post_progress(repo: str, number: str) -> int | None:
    """貼一則「正在審查」的留言，回傳 comment id。預設關閉（見設定檔）。"""
    if not repo:
        return None
    note = "<!-- ai-review-progress -->\n\n### AI 審查\n\n正在審查…"
    try:
        out = run(["gh", "api", "-X", "POST", f"repos/{repo}/issues/{number}/comments",
                   "-f", f"body={note}"])
        return int(json.loads(out)["id"])
    except (subprocess.CalledProcessError, json.JSONDecodeError, KeyError, TypeError, ValueError):
        return None


def finish_progress(repo: str, comment_id: int | None, body: str) -> None:
    """把「正在審查」更新成結果。"""
    if not repo or comment_id is None:
        return
    try:
        subprocess.run(["gh", "api", "-X", "PATCH", f"repos/{repo}/issues/comments/{comment_id}",
                        "-f", f"body={body}"], check=True, capture_output=True, text=True)
    except subprocess.CalledProcessError:
        pass


DEP_PREFIXES = ("minecraft_", "loader_", "fabric_api_", "yarn_", "forge_version", "neoforge_version")


def path_instructions(config: dict, files: list[str]) -> str:
    """依變更路徑挑出對應的審查指令。"""
    table = config.get("path_instructions") or {}
    hits: list[str] = []
    for prefix, instruction in table.items():
        if any(path.startswith(prefix) for path in files):
            hits.append(f"- {prefix}：{instruction}")
    return "\n".join(hits)


def dependency_changes(diff: str) -> list[str]:
    """gradle.properties 之類的版本鍵變更（可能影響多個平台）。"""
    hits: list[str] = []
    for line in diff.splitlines():
        if line.startswith(("+++", "---")) or not line.startswith(("+", "-")):
            continue
        body = line[1:].strip()
        # 只認 gradle.properties 那種 `key=value`，排除 Java 程式碼（結尾是分號）。
        if body.startswith(DEP_PREFIXES) and "=" in body and not body.rstrip().endswith(";"):
            hits.append(body)
    return hits[:10]


def template_issues(repo: str, number: str) -> list[str]:
    """PR 描述有內容但缺關鍵區段。"""
    try:
        body = run(["gh", "pr", "view", number, "--repo", repo, "--json", "body", "--jq", ".body"]).strip()
    except subprocess.CalledProcessError:
        return []
    if len(body) < 80:
        return []
    missing = [section for section in ("## 變更", "## 測試") if section not in body]
    return [f"PR 描述缺少「{section}」區段" for section in missing]


def dismiss_old_verdicts(repo: str, number: str) -> None:
    """撤銷先前由機器人送出的 CHANGES_REQUESTED，避免永遠掛著。"""
    if not repo:
        return
    try:
        reviews = json.loads(run(["gh", "api", f"repos/{repo}/pulls/{number}/reviews?per_page=100"]))
    except (subprocess.CalledProcessError, json.JSONDecodeError):
        return
    for review in reviews:
        if str(review.get("state", "")) != "CHANGES_REQUESTED":
            continue
        login = str((review.get("user") or {}).get("login", ""))
        if not login.endswith("[bot]"):
            continue
        try:
            subprocess.run(["gh", "api", "-X", "PUT",
                            f"repos/{repo}/pulls/{number}/reviews/{review['id']}/dismissals",
                            "-f", "message=重新審查後撤銷"],
                           check=True, capture_output=True, text=True)
        except subprocess.CalledProcessError:
            continue


def post_verdict(repo: str, number: str, commit: str, summary: str, blocking: bool) -> None:
    """有阻擋性問題時送 REQUEST_CHANGES；單人 repo 可能被拒，退回不送。"""
    if not blocking or not repo:
        return
    payload = {"commit_id": commit, "body": summary, "event": "REQUEST_CHANGES"}
    try:
        subprocess.run(
            ["gh", "api", "-X", "POST", f"repos/{repo}/pulls/{number}/reviews", "--input", "-"],
            input=json.dumps(payload, ensure_ascii=False), text=True, check=True, capture_output=True,
        )
    except subprocess.CalledProcessError as error:
        detail = (error.stderr or "")[:160]
        print(f"::notice::REQUEST_CHANGES 送出失敗（自己的 PR 不允許），維持 COMMENT：{detail}")


def apply_label(repo: str, number: str, label: str, add: bool) -> None:
    """加上或移除標籤。"""
    if not repo:
        return
    if add:
        args = ["gh", "api", "-X", "POST", f"repos/{repo}/issues/{number}/labels", "-f", f"labels[]={label}"]
    else:
        args = ["gh", "api", "-X", "DELETE", f"repos/{repo}/issues/{number}/labels/{label}"]
    try:
        subprocess.run(args, check=True, capture_output=True, text=True)
        print(('已加上' if add else '已移除') + f'標籤 {label}')
    except subprocess.CalledProcessError:
        print(f"::warning::標籤操作失敗：{label}")


def has_label(repo: str, number: str, label: str) -> bool:
    """PR 是否帶有指定標籤（用來表達 pause）。"""
    if not repo:
        return False
    try:
        out = run(["gh", "pr", "view", number, "--repo", repo, "--json", "labels", "--jq", "[.labels[].name]"])
        return label in json.loads(out)
    except (subprocess.CalledProcessError, json.JSONDecodeError):
        return False


def has_blocking(findings: list[dict], threshold: str = "高") -> bool:
    return any(item.get("severity") == threshold for item in findings)


PLAN_PROMPT = """你是程式碼審查者。以下是某個 PR 的 diff。

先做整體判斷，不要逐行挑錯——下一階段會逐檔深入。

只輸出 JSON：
{
  "summary": "一兩句話說明這個 PR 做了什麼",
  "risk": "一兩句話說明主要風險，沒有就寫「無」",
  "effort": 3,
  "minutes": 20,
  "walkthrough": [{"file": "相對路徑", "summary": "這個檔案改了什麼"}],
  "focus": [{"file": "相對路徑", "reason": "為什麼要細看"}],
  "title_suggestion": "PR 標題不清楚時給一個更好的；清楚就空字串",
  "changelog": "一行 CHANGELOG 條目；不值得記就空字串"
}

規則：
- `focus` 列出所有值得逐行審查的檔案；瑣碎或純文件的可以不列。
- `effort` 是 1 到 5，`minutes` 是估計審查時間。
- 全部用繁體中文，不要輸出分析過程。
"""

FILE_PROMPT = """你是程式碼審查者。現在只看**一個檔案**。

只輸出 JSON：
{"findings": [{"file": "路徑", "line": 123, "severity": "高", "category": "bug", "problem": "問題", "fix": "怎麼修", "suggestion": "可直接取代該行的程式碼；不適合就空字串"}]}

規則：
- `line` 必須是新檔案的行號（diff 中 + 那一側）。
- `severity` 只能是 高、中、低；`category` 只能是 bug、security、nitpick、question、test。
- `suggestion` 只在確定整行該怎麼寫時填，必須是單行且不含反引號。
- 只報這個檔案裡真正的問題，不要提其他檔案，不要重述摘要。
- 沒有問題就回空陣列。全部用繁體中文。

專案慣例：
@@KNOWLEDGE@@
"""


def split_diff_by_file(diff: str) -> dict[str, str]:
    """把 diff 切成 {路徑: 該檔的 diff 片段}。"""
    parts: dict[str, str] = {}
    current: str | None = None
    buf: list[str] = []
    for line in diff.splitlines():
        if line.startswith("diff --git "):
            if current is not None:
                parts[current] = "\n".join(buf)
            current = None
            buf = [line]
        elif line.startswith("+++ b/"):
            current = line[6:]
            buf.append(line)
        else:
            buf.append(line)
    if current is not None:
        parts[current] = "\n".join(buf)
    return parts


def added_lines(part: str) -> int:
    """該檔在 diff 中的新增行數，用來排序重要性。"""
    return sum(1 for line in part.splitlines() if line.startswith("+") and not line.startswith("+++"))


def run_multiturn(base: str, key: str, model: str, diff: str, knowledge: str,
                  max_workers: int = 4, batch_size: int = 8) -> tuple[dict, list[dict], str, list[str]]:
    """多輪審查：先規劃，再逐檔分批並行，最後合併去重。

    回傳 (plan, findings, thinking, failed_files)。
    """
    plan_output, plan_thinking = call_relay(base, key, model, PLAN_PROMPT, "\n\ndiff：\n" + diff)
    plan = parse_report(plan_output) or {}
    print(f"      規劃階段：輸出 {len(plan_output)} 字元（思考 {len(plan_thinking)} 字元）", flush=True)

    parts = split_diff_by_file(diff)
    focus = [str(entry.get("file")) for entry in (plan.get("focus") or [])
             if isinstance(entry, dict) and entry.get("file")]
    candidates = [path for path in (focus or list(parts)) if path in parts]
    # 按新增行數排序：重要的先審，避免被批次順序擠掉。
    ordered = sorted(set(candidates), key=lambda path: -added_lines(parts[path]))
    if not ordered:
        ordered = sorted(parts, key=lambda path: -added_lines(parts[path]))
    print(f"      逐檔審查：{len(ordered)} 個檔案（每批 {batch_size}、並行 {max_workers}）", flush=True)

    fixed_file = FILE_PROMPT.replace("@@KNOWLEDGE@@", knowledge)

    root = pathlib.Path.cwd().resolve()

    def review_one(path: str) -> tuple[str, list[dict], str, bool]:
        file_diff = parts.get(path, "")
        # diff 的路徑來自 PR，只接受解析後仍在工作區內的檔案（與 load_context 一致）。
        content = ""
        try:
            candidate = (root / path).resolve()
        except (OSError, ValueError):
            candidate = None
        if candidate is not None and root in candidate.parents:
            try:
                content = candidate.read_text(encoding="utf-8", errors="replace")[:MAX_FILE_CHARS]
            except OSError:
                content = ""
        else:
            print(f"::warning::跳過工作區外的路徑：{path}", flush=True)
        variable = f"\n\n檔案：{path}\n\n完整內容：\n{content}\n\n該檔 diff：\n{file_diff}"
        try:
            out, think = call_relay(base, key, model, fixed_file, variable)
        except Exception:  # noqa: BLE001
            print(f"      {path}：呼叫失敗", flush=True)
            return path, [], "", False
        parsed = parse_report(out)
        if parsed is None:
            print(f"      {path}：輸出不是 JSON", flush=True)
            return path, [], "", False
        items = [item for item in parsed.get("findings", []) if isinstance(item, dict)]
        print(f"      {path}：{len(items)} 則意見", flush=True)
        return path, items, think, True

    findings: list[dict] = []
    thoughts: list[str] = [plan_thinking]
    failed: list[str] = []
    for start in range(0, len(ordered), batch_size):
        batch = ordered[start:start + batch_size]
        with ThreadPoolExecutor(max_workers=max_workers) as pool:
            for path, items, think, ok in pool.map(review_one, batch):
                if not ok:
                    failed.append(path)
                    continue
                findings.extend(items)
                if think:
                    thoughts.append(f"{path}：{think[:500]}")

    unique: list[dict] = []
    seen: set[str] = set()
    for item in findings:
        key = f"{item.get('file')}:{item.get('line')}:{str(item.get('problem', ''))[:30]}"
        if key in seen:
            continue
        seen.add(key)
        unique.append(item)

    if failed:
        print(f"::warning::{len(failed)} 個檔案審查失敗：{'、'.join(failed[:5])}", flush=True)

    return plan, unique, "\n\n".join(filter(None, thoughts)), failed


AGENT_PROMPT = """你是程式碼審查者。你可以呼叫工具取得資訊，一次只做一件事。

可用工具（每一步只輸出一個 JSON，不要其他文字）：
- {"tool":"read_file","path":"相對路徑"}：讀取檔案內容
- {"tool":"grep","pattern":"正則"}：在 java 與 gradle 檔中搜尋
- {"tool":"report","findings":[{"file":"路徑","line":1,"severity":"高","category":"bug","problem":"問題","fix":"怎麼修","suggestion":"可直接取代該行的程式碼或空字串"}]}：提交審查結果並結束

策略：先讀 diff，對可疑的地方用 read_file 看完整內容、用 grep 找呼叫端，
確認是真正的問題才寫進 report。不確定就繼續查，不要猜。
最多 100 步。看夠了就立刻用 report 結束，不要為了用完步數而多查。
不要重複讀同一個檔案；已經看過的內容不要再看。

severity 只能是 高、中、低；category 只能是 bug、security、nitpick、question、test。
全部用繁體中文。

專案慣例：
@@KNOWLEDGE@@
"""


def read_workspace_file(path: str, limit: int = 60_000) -> str:
    """讀取工作區內的檔案；越界或不存在都回說明字串。"""
    root = pathlib.Path.cwd().resolve()
    try:
        candidate = (root / path).resolve()
    except (OSError, ValueError):
        return "（路徑無效）"
    if root not in candidate.parents:
        return "（拒絕：路徑在工作區之外）"
    try:
        return candidate.read_text(encoding="utf-8", errors="replace")[:limit]
    except OSError as error:
        return f"（讀取失敗：{type(error).__name__}）"


def grep_workspace(pattern: str, limit: int = 40) -> str:
    """在工作區搜尋；輸出限制筆數，避免灌爆上下文。"""
    try:
        result = subprocess.run(
            ["grep", "-rn", "-E", "--include=*.java", "--include=*.gradle", "--include=*.py",
             "--include=*.yml", pattern, "."],
            capture_output=True, text=True, timeout=30,
        )
    except (subprocess.SubprocessError, OSError) as error:
        return f"（搜尋失敗：{type(error).__name__}）"
    lines = [line for line in result.stdout.splitlines() if line.strip()][:limit]
    if not lines:
        return "（沒有符合的結果）"
    return "\n".join(lines)


def call_messages(base: str, key: str, model: str, messages: list[dict]) -> tuple[str, str]:
    """用完整 messages 呼叫（工具迴圈用）；不啟用快取。"""
    body = {
        "model": model,
        "max_tokens": MAX_OUTPUT_TOKENS,
        "stream": True,
        "messages": messages,
    }
    request = urllib.request.Request(
        base.rstrip("/") + "/v1/messages",
        data=json.dumps(body).encode(),
        headers={
            "x-api-key": key,
            "anthropic-version": "2023-06-01",
            "content-type": "application/json",
            "accept": "text/event-stream",
            "user-agent": os.environ.get("AI_RELAY_USER_AGENT", DEFAULT_USER_AGENT),
        },
        method="POST",
    )
    text_parts: list[str] = []
    think_parts: list[str] = []
    with urllib.request.urlopen(request, timeout=1800) as response:
        for raw in response:
            line = raw.decode("utf-8", "replace").strip()
            if not line.startswith("data:"):
                continue
            payload = line[5:].strip()
            if payload == "[DONE]":
                break
            try:
                event = json.loads(payload)
            except json.JSONDecodeError:
                continue
            if event.get("type") != "content_block_delta":
                continue
            delta = event.get("delta", {})
            kind = delta.get("type")
            if kind == "text_delta":
                text_parts.append(delta.get("text", ""))
            elif kind == "thinking_delta":
                think_parts.append(delta.get("thinking", ""))
    return "".join(text_parts).strip(), "".join(think_parts).strip()


def run_agentic(base: str, key: str, model: str, diff: str, knowledge: str,
                max_steps: int = 100) -> tuple[list[dict], str, list[str]]:
    """工具迴圈：模型自己決定要看什麼檔案、搜什麼，最後用 report 收尾。

    回傳 (findings, thinking, trace)。
    """
    system = AGENT_PROMPT.replace("@@KNOWLEDGE@@", knowledge)
    messages: list[dict] = [{"role": "user", "content": system + "\n\nPR diff：\n" + diff}]
    findings: list[dict] = []
    thoughts: list[str] = []
    trace: list[str] = []
    repeat: dict[str, int] = {}

    for step in range(1, max_steps + 1):
        try:
            output, think = call_messages(base, key, model, messages)
        except Exception as error:  # noqa: BLE001
            print(f"      第 {step} 步呼叫失敗：{type(error).__name__}", flush=True)
            break
        if think:
            thoughts.append(think[:400])
        action = parse_report(output)
        if action is None:
            # report 之外的工具沒有 findings 欄位，這裡放寬成一般 JSON 解析。
            for chunk in _iter_json_objects(output):
                try:
                    candidate = json.loads(chunk)
                except json.JSONDecodeError:
                    continue
                if isinstance(candidate, dict) and candidate.get("tool"):
                    action = candidate
                    break
        if not isinstance(action, dict):
            print(f"      第 {step} 步輸出不是可辨識的 JSON，停止", flush=True)
            break

        tool = str(action.get("tool", ""))
        if tool == "report":
            items = action.get("findings") or []
            findings.extend([item for item in items if isinstance(item, dict)])
            trace.append(f"{step}. report（{len(items)} 則）")
            print(f"      第 {step} 步：回報 {len(items)} 則意見，結束", flush=True)
            break

        if tool == "read_file":
            target = str(action.get("path", ""))
            repeat[target] = repeat.get(target, 0) + 1
            if repeat[target] > 3:
                result = "（這個檔案已經讀過多次，改用其他方式查證，或直接用 report 結束）"
            else:
                result = read_workspace_file(target)
            trace.append(f"{step}. read_file {target}（{len(result)} 字元）")
            print(f"      第 {step} 步：讀 {target}（{len(result)} 字元）", flush=True)
        elif tool == "grep":
            pattern = str(action.get("pattern", ""))
            result = grep_workspace(pattern)
            trace.append(f"{step}. grep {pattern}（{len(result)} 字元）")
            print(f"      第 {step} 步：搜 {pattern}（{len(result)} 字元）", flush=True)
        else:
            print(f"      第 {step} 步：未知工具 {tool}，停止", flush=True)
            break

        messages.append({"role": "assistant", "content": output})
        messages.append({"role": "user", "content": "工具結果：\n" + result[:8000]})

    return findings, "\n\n".join(filter(None, thoughts)), trace


def build_section(model: str, summary_md: str, findings: int, resolved: int, thinking: str) -> str:
    """把摘要與思考過程包成一個可收合的 details 區塊。

    抽成獨立函式是為了讓測試能真的驗證「整段被包住」，而不是只檢查字串存在。
    """
    inner = summary_md
    if thinking:
        inner += "\n\n---\n\n**模型的思考過程**\n\n" + thinking[:MAX_DETAIL_CHARS]
    head = f"<details>\n<summary>AI 審查（{model}）：{findings} 則意見、{resolved} 則已解決</summary>"
    return head + "\n\n" + inner + "\n\n</details>"


def post_inline(repo: str, number: str, commit: str, comments: list[dict]) -> dict[str, int]:
    """逐則建立行內評論，回傳 {finding_key: comment_id}。"""
    posted: dict[str, int] = {}
    for comment in comments:
        try:
            result = subprocess.run(
                [
                    "gh", "api", "-X", "POST", f"repos/{repo}/pulls/{number}/comments",
                    "-f", f"body={comment['body']}",
                    "-f", f"path={comment['path']}",
                    "-F", f"line={comment['line']}",
                    "-f", "side=RIGHT",
                    "-f", f"commit_id={commit}",
                ],
                check=True,
                capture_output=True,
                text=True,
            )
            try:
                data = json.loads(result.stdout)
                posted[comment["_key"]] = int(data["id"])
            except (json.JSONDecodeError, KeyError, TypeError, ValueError):
                pass
        except subprocess.CalledProcessError as error:
            detail = (error.stderr or "")[:200]
            print(f"::warning::行內評論失敗 {comment['path']}:{comment['line']}：{detail}")
    return posted


def resolve_threads(repo: str, number: str, comment_ids: set[int]) -> int:
    """把指定行內評論所屬的 review thread 標記為已解決。"""
    if not comment_ids or not repo:
        return 0
    owner, _, name = repo.partition("/")
    query = (
        "query($owner:String!,$name:String!,$number:Int!){"
        "repository(owner:$owner,name:$name){pullRequest(number:$number){"
        "reviewThreads(first:100){nodes{id isResolved comments(first:1){nodes{databaseId}}}}}}}"
    )
    try:
        out = run(["gh", "api", "graphql", "-f", f"query={query}", "-f", f"owner={owner}",
                   "-f", f"name={name}", "-F", f"number={number}"])
        nodes = json.loads(out)["data"]["repository"]["pullRequest"]["reviewThreads"]["nodes"]
    except (subprocess.CalledProcessError, json.JSONDecodeError, KeyError, TypeError):
        return 0
    mutation = "mutation($id:ID!){resolveReviewThread(input:{threadId:$id}){thread{isResolved}}}"
    resolved = 0
    for node in nodes:
        if node.get("isResolved"):
            continue
        comments = (node.get("comments") or {}).get("nodes") or []
        if comments and comments[0].get("databaseId") in comment_ids:
            try:
                run(["gh", "api", "graphql", "-f", f"query={mutation}", "-f", f"id={node['id']}"])
                resolved += 1
            except subprocess.CalledProcessError:
                continue
    return resolved


def update_pr_body(number: str, section: str, state: dict) -> bool:
    """寫回 PR 描述：摘要區塊 + 供下一輪比對的隱藏狀態。"""
    body = run(["gh", "pr", "view", number, "--json", "body", "--jq", ".body"])
    pattern = re.compile(re.escape(BODY_START) + r".*?" + re.escape(BODY_END), re.DOTALL)
    cleaned = STATE_RE.sub("", pattern.sub("", body)).rstrip()
    state_json = json.dumps(state, ensure_ascii=False)
    merged = f"{cleaned}\n\n{BODY_START}\n{section}\n{BODY_END}\n{STATE_PREFIX}{state_json}-->"
    try:
        subprocess.run(["gh", "pr", "edit", number, "--body-file", "-"], input=merged, text=True, check=True, capture_output=True)
    except subprocess.CalledProcessError as error:
        print(f"::error::更新 PR 描述失敗（gh 退出碼 {error.returncode}），長度 {len(merged)}")
        return False
    return True


def main() -> int:
    key = os.environ.get("AI_RELAY_KEY", "").strip()
    base = os.environ.get("AI_RELAY_BASE", "").strip()
    model = os.environ.get("AI_RELAY_MODEL", "deepseek-v4.1-flash").strip()
    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    number = os.environ["PR_NUMBER"]

    if not key or not base:
        print("::warning::沒有 AI_RELAY_KEY／AI_RELAY_BASE（fork PR 或未設定），跳過審查")
        return 0

    config = load_config()
    platform_map = load_platform_map()
    ignore_patterns = load_ignore()
    extra = str(config.get("extra_instructions", "")).strip()
    threshold = str(config.get("severity_threshold", "中"))
    summary_paths = tuple(config.get("summary_only_paths") or SUMMARY_ONLY_PATHS)
    max_workers = int(config.get("max_workers", 4))
    batch_size = int(config.get("batch_size", 8))
    max_steps = int(config.get("max_steps", 100))

    if has_label(repo, number, "ai-review:paused"):
        print("已暫停（ai-review:paused），跳過審查")
        return 0
    if os.environ.get("IS_DRAFT", "").lower() == "true":
        threshold = "高"
        print("      草稿 PR：只報高嚴重度", flush=True)

    # 不做「同 commit 快取」：head_sha 存在 PR 描述裡，作者可以自行編輯偽造，
    # 而且草稿轉正式時 SHA 不變，會讓中性意見永遠消失。每次都完整審查。
    previous = load_previous(number)

    print(f"[1/5] 取得 PR #{number} 的 diff…", flush=True)
    diff = run(["gh", "pr", "diff", number])
    if not diff.strip():
        print("diff 是空的，跳過")
        return 0

    group("[2/5] 組裝專案慣例與檔案上下文")
    print("[2/5] 組裝專案慣例與檔案上下文…", flush=True)
    knowledge = load_knowledge()
    context = load_context(diff)
    history = file_history(diff)
    print(f"      慣例 {len(knowledge)} 字元、上下文 {len(context)} 字元、diff {len(diff)} 字元", flush=True)
    labels = apply_labels(repo, number, diff, config.get("labels") or {})
    if labels:
        print(f"      加上標籤：{'、'.join(labels)}", flush=True)
    progress_id = post_progress(repo, number) if config.get("progress_comment") else None

    # 用不會出現在檔案內容裡的佔位符：若用 {diff} 這種，被插入的內容本身含同樣字串就會被二次替換。
    # 直接拼接而不是字串替換：替換會讓「插入內容本身含佔位符」被二次處理。
    path_hint = path_instructions(config, changed_files(diff))
    # 前綴必須跨請求完全一致才命中快取，所以路徑指令放變動部分、固定部分只放規則與慣例。
    fixed_part = (
        PROMPT
        + ("\n\n專案說明：\n" + extra if extra else "")
        + "\n\n專案慣例（節錄自 AGENTS.md）：\n"
        + knowledge
    )
    variable_part = (
        ("\n\n路徑相關指令：\n" + path_hint if path_hint else "")
        + "\n\n變更檔案的完整內容（供判斷上下文；未變更的部分不必逐行審查）：\n"
        + context
        + ("\n\n變更檔案的最近 commit：\n" + history if history else "")
        + "\n\ndiff：\n"
        + diff
    )
    print(f"      固定前綴 {len(fixed_part)} 字元（可快取）、變動 {len(variable_part)} 字元", flush=True)
    endgroup()

    group("[3/5] 多輪審查（規劃 → 逐檔並行）")
    report: dict = {}
    multi_findings: list[dict] = []
    thinking = ""
    failed_files: list[str] = []
    trace: list[str] = []
    mode = str(config.get("mode", "agent"))
    try:
        if mode == "agent":
            # 先規劃拿摘要，再用工具迴圈深入——模型自己決定要看哪些檔案。
            plan_output, plan_thinking = call_relay(base, key, model, PLAN_PROMPT, "\n\ndiff：\n" + diff)
            report = parse_report(plan_output) or {}
            print(f"      規劃階段：輸出 {len(plan_output)} 字元", flush=True)
            agent_findings, agent_thinking, trace = run_agentic(
                base, key, model, diff, knowledge, max_steps
            )
            multi_findings = agent_findings
            thinking = plan_thinking + "\n\n" + agent_thinking
            if trace:
                print("      工具軌跡：" + "；".join(trace), flush=True)
        else:
            report, multi_findings, thinking, failed_files = run_multiturn(
                base, key, model, diff, knowledge, max_workers, batch_size
            )
    except Exception as error:  # noqa: BLE001
        print(f"::warning::多輪審查失敗（{type(error).__name__}），改用單次呼叫", flush=True)

    if not report and not multi_findings:
        print("      多輪沒有結果，改用單次呼叫…", flush=True)
        try:
            output, thinking = call_relay(base, key, model, fixed_part, variable_part)
        except Exception as error:  # noqa: BLE001
            print(f"::error::呼叫中轉失敗：{type(error).__name__}")
            return 1
        report = parse_report(output) or {}
        if not report:
            print("::error::模型輸出不是預期的 JSON，未張貼任何意見")
            print("::notice::原始輸出前 1500 字：" + output[:1500].replace("\n", " "))
            return 1
        multi_findings = list(report.get("findings") or [])

    report.setdefault("findings", [])
    report["findings"] = multi_findings
    print(f"[3/5] 共 {len(multi_findings)} 則意見、思考 {len(thinking)} 字元", flush=True)
    if failed_files:
        print(f"::warning::未審到的檔案：{'、'.join(failed_files[:8])}", flush=True)
    if fill_description(repo, number, report):
        print("      PR 描述原本過短，已補上摘要骨架", flush=True)

    if config.get("security_scan"):
        print("[3.5/5] 安全專項掃描…", flush=True)
        sec = security_scan(base, key, model, diff)
        if sec:
            report.setdefault("findings", []).extend(sec)
            print(f"      安全意見 {len(sec)} 則", flush=True)

    # 先剔除缺 file/line 的項目，否則它們會留在 findings 裡讓後面的摘要 KeyError。
    raw_findings: list[dict] = []
    for item in report.get("findings", []):
        if not isinstance(item, dict):
            continue
        try:
            item["file"] = str(item["file"]).strip()
            item["line"] = int(item["line"])
        except (KeyError, TypeError, ValueError):
            continue
        item["severity"] = str(item.get("severity", "中"))
        item["category"] = str(item.get("category", "bug"))
        item["problem"] = str(item.get("problem", "")).strip()
        item["fix"] = str(item.get("fix", "")).strip()
        raw_findings.append(item)
    # commit 意見要在 annotate 之前加入，否則下一輪會同時被算成「新增」與「已解決」。
    for issue in template_issues(repo, number):
        raw_findings.append(
            {
                "file": "（PR 描述）",
                "line": 0,
                "severity": "低",
                "category": "nitpick",
                "problem": issue,
                "fix": "補上對應區段，說明變更內容與測試方式",
            }
        )
    for title in check_commits(repo, number):
        raw_findings.append(
            {
                "file": "（commit）",
                "line": 0,
                "severity": "低",
                "category": "nitpick",
                "problem": f"commit 標題不符合 Conventional Commits：{title}",
                "fix": "改用 feat: ／ fix: ／ chore: 等前綴",
            }
        )
    findings, resolved = annotate(raw_findings, previous)
    ignored = load_ignored(repo, number)
    if ignored:
        findings = [item for item in findings if not is_ignored(item, ignored)]
        resolved = [item for item in resolved if not is_ignored(item, ignored)]
        print(f"      依留言忽略 {len(ignored)} 項", flush=True)
    if ignore_patterns:
        before = len(findings)
        findings = [item for item in findings if not is_ignored_path(str(item.get("file", "")), ignore_patterns)]
        if len(findings) != before:
            print(f"      依 .ai-reviewignore 略過 {before - len(findings)} 則", flush=True)

    allowed = commentable_lines(diff)
    inline: list[dict] = []
    for item in findings:
        try:
            path = str(item["file"]).strip()
            line = int(item["line"])
        except (KeyError, TypeError, ValueError):
            continue
        item["file"] = path
        item["line"] = line
        item["severity"] = str(item.get("severity", "中"))
        item["category"] = str(item.get("category", "bug"))
        item["problem"] = str(item.get("problem", "")).strip()
        item["fix"] = str(item.get("fix", "")).strip()
        if (
            meets_threshold(item["severity"], threshold)
            and not is_summary_only(path, summary_paths)
            and line in allowed.get(path, set())
        ):
            # 只接受單行、不含反引號的內容：多行會整段取代一行，含 ``` 會破壞 fence，
            # 非字串（null）會被 str() 變成 "None" 而寫進程式碼。
            raw_suggestion = item.get("suggestion")
            suggestion = raw_suggestion.strip() if isinstance(raw_suggestion, str) else ""
            if "\n" in suggestion or "```" in suggestion:
                suggestion = ""
            body = f"**{item['severity']}**（{item['status']}）\n\n" + md_safe(item["problem"])
            if suggestion:
                # GitHub 會把 suggestion 區塊渲染成「Commit suggestion」按鈕，一鍵套用。
                body += "\n\n```suggestion\n" + suggestion + "\n```"
            else:
                body += "\n\n**建議**：" + md_safe(item["fix"])
            inline.append(
                {
                    "path": path,
                    "line": line,
                    "body": body,
                    "_key": finding_key(item),
                }
            )

    # 整個審查區塊收進 details：摘要與意見表加起來可能很長，預設展開會把 PR 描述撐爆。
    extras = {
        "impact": impact_analysis(diff, platform_map),
        "version_issues": version_consistency(),
        "breaking": breaking_changes(diff),
        "size": size_warning(diff),
        "dependencies": dependency_changes(diff),
        "grade": grade(findings),
        "failed": failed_files,
        "contracts": contract_scan(diff),
        "trace": trace,
    }
    summary_md = build_section(
        model,
        render_summary(report, findings, resolved, len(inline), extras),
        len(findings),
        len(resolved),
        thinking,
    )

    endgroup()
    group("[4/5] 張貼意見")
    print(f"[4/5] 張貼行內意見 {len(inline)} 則（低嚴重度與無法定位的只放摘要）…", flush=True)
    commit = run(["gh", "pr", "view", number, "--json", "headRefOid", "--jq", ".headRefOid"]).strip()
    posted = post_inline(repo, number, commit, inline)
    print(f"      成功 {len(posted)} 則", flush=True)
    resolved_ids = {int(item["comment_id"]) for item in resolved if item.get("comment_id")}
    if resolved_ids:
        closed = resolve_threads(repo, number, resolved_ids)
        print(f"      已收掉 {closed} 條已解決的討論", flush=True)

    endgroup()
    group("[5/5] 更新 PR 描述")
    print("[5/5] 更新 PR 描述…", flush=True)
    state = {
        "findings": [
            {
                "file": item["file"],
                "line": item["line"],
                "problem": item["problem"],
                "comment_id": posted.get(finding_key(item)),
            }
            for item in findings
        ]
    }
    if not update_pr_body(number, summary_md, state):
        return 1
    dismiss_old_verdicts(repo, number)
    post_verdict(repo, number, commit, summary_md, has_blocking(findings))
    finish_progress(repo, progress_id, "<!-- ai-review-progress -->\n\n### AI 審查\n\n" + summary_md)
    stats = {
        "pr": number,
        "model": model,
        "findings": len(findings),
        "inline": len(posted),
        "resolved": len(resolved),
        "diff_chars": len(diff),
        "impact": extras.get("impact") or [],
    }
    try:
        pathlib.Path("review-stats.json").write_text(
            json.dumps(stats, ensure_ascii=False, indent=2), encoding="utf-8"
        )
    except OSError:
        pass
    endgroup()
    print(f"完成：{len(findings)} 則意見、{len(resolved)} 則已解決")
    return 0


def chat_main() -> int:
    """回答維護者對審查結果的追問（由 issue_comment 觸發）。"""
    key = os.environ.get("AI_RELAY_KEY", "").strip()
    base = os.environ.get("AI_RELAY_BASE", "").strip()
    model = os.environ.get("AI_RELAY_MODEL", "deepseek-v4.1-flash").strip()
    repo = os.environ.get("GITHUB_REPOSITORY", "").strip()
    number = os.environ.get("PR_NUMBER", "").strip()
    question = os.environ.get("COMMENT_BODY", "").strip()
    if not key or not base or not number or not question:
        print("::warning::缺少設定或留言為空，跳過對話")
        return 0

    association = os.environ.get("AUTHOR_ASSOCIATION", "").strip()
    trusted = association in ("OWNER", "MEMBER", "COLLABORATOR")
    if re.search(r"@ai-review\s+pause\b", question):
        if not trusted:
            print("::warning::只有維護者能暫停審查（author_association=" + association + "）")
            return 0
        apply_label(repo, number, "ai-review:paused", True)
        return 0
    if re.search(r"@ai-review\s+resume\b", question):
        if not trusted:
            print("::warning::只有維護者能恢復審查（author_association=" + association + "）")
            return 0
        apply_label(repo, number, "ai-review:paused", False)
        return 0
    if "create-issue" in question and not trusted:
        print("::warning::只有維護者能建立 issue")
        return 0
    if "create-issue" in question:
        title = re.sub(r".*create-issue\s*", "", question).strip()[:80] or "AI 審查建議"
        issue_body = "由 AI 審查的對話建立。\n\n" + question
        try:
            subprocess.run(["gh", "issue", "create", "--title", title, "--body", issue_body],
                           check=True, capture_output=True, text=True)
            print(f"已建立 issue：{title}")
        except subprocess.CalledProcessError:
            print("::warning::建立 issue 失敗")
        return 0

    print("[1/3] 取得先前的審查與 diff…", flush=True)
    body = run(["gh", "pr", "view", number, "--json", "body", "--jq", ".body"])
    match = re.search(re.escape(BODY_START) + r"(.*?)" + re.escape(BODY_END), body, re.DOTALL)
    context = match.group(1)[:20000] if match else "（尚無審查結果）"
    diff = run(["gh", "pr", "diff", number])[:20000]

    print("[2/3] 呼叫模型回答…", flush=True)
    prompt = (
        "你是這個 PR 的審查者。維護者對先前的審查提出問題，請根據審查結果與 diff 回答。\n"
        "直接回答、用繁體中文、不要客套，也不要重述整份審查。\n\n"
        "先前的審查：\n" + context + "\n\nPR diff：\n" + diff + "\n\n問題：\n" + question
    )
    try:
        answer, _ = call_relay(base, key, model, prompt)
    except Exception as error:  # noqa: BLE001
        print(f"::error::呼叫中轉失敗：{type(error).__name__}")
        return 1
    if not answer:
        print("::error::模型沒有輸出")
        return 1

    print("[3/3] 回覆留言…", flush=True)
    note = "<!-- ai-review-chat -->\n\n" + answer
    subprocess.run(["gh", "pr", "comment", number, "--body-file", "-"],
                   input=note, text=True, check=True)
    print("已回覆")
    return 0


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "chat":
        sys.exit(chat_main())
    sys.exit(main())