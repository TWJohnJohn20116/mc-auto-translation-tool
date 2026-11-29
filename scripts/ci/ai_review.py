"""用 Anthropic 相容端點審查 PR：行內意見走 review API，摘要寫回 PR 描述。

端點與金鑰來自環境變數（AI_RELAY_BASE／AI_RELAY_KEY），模型是 AI_RELAY_MODEL。
只依賴標準庫與 runner 內建的 gh，不碰 Gradle、不執行專案程式碼。

為什麼用 streaming：中轉前面是 Cloudflare，非串流的長請求會 524（origin timeout 約 100 秒）。
"""

from __future__ import annotations

import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request

MAX_OUTPUT_TOKENS = 32_000
MAX_DETAIL_CHARS = 40_000

DEFAULT_USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

BODY_START = "<!-- ai-review:start -->"
BODY_END = "<!-- ai-review:end -->"

PROMPT = '''你是程式碼審查者。以下是某個 PR 的 diff。

只輸出一個 JSON 物件，不要有其他文字、不要 markdown 程式碼圍欄：
{
  "summary": "一兩句話說明這個 PR 做了什麼",
  "risk": "一兩句話說明主要風險，沒有就寫「無」",
  "findings": [
    {"file": "相對路徑", "line": 123, "severity": "高", "problem": "問題", "fix": "怎麼修"}
  ]
}

規則：
- `line` 必須是**新檔案**的行號（diff 中 + 那一側），指到真正有問題的那一行。
- `severity` 只能是 高、中、低。
- 只報真正的問題：正確性、邊界條件、資源洩漏、時序錯誤、專案慣例違反。不要格式建議、不要讚美。
- 沒有問題時 findings 是空陣列 []。
- 全部用繁體中文。不要輸出分析過程。
- **不要臆測外部套件或 action 的版本是否存在**：你的知識可能過期，本倉庫已在用
  actions/checkout@v7、actions/setup-python@v7，它們存在。不要假設 diff 以外的檔案內容。

diff：
{diff}'''


def run(cmd: list[str], **kwargs) -> str:
    result = subprocess.run(cmd, capture_output=True, text=True, check=True, **kwargs)
    return result.stdout


def call_relay(base: str, key: str, model: str, diff: str) -> tuple[str, str]:
    """回傳（模型輸出, 思考過程）。用 stream 避免 Cloudflare 的 524 超時。"""
    body = {
        "model": model,
        "max_tokens": MAX_OUTPUT_TOKENS,
        "stream": True,
        # 不能用 str.format：prompt 內的 JSON 範例含大量 { }，會被當成佔位符而 KeyError。
        "messages": [{"role": "user", "content": PROMPT.replace("{diff}", diff)}],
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


def render_summary(report: dict, inline_count: int, body_only: list[dict]) -> str:
    """組出放在 PR 描述底部的摘要區塊。"""
    summary = str(report.get("summary", "")).strip() or "（模型未提供摘要）"
    risk = str(report.get("risk", "")).strip() or "無"
    lines = [
        "### 摘要",
        "| 項目 | 內容 |",
        "| --- | --- |",
        f"| 變更範圍 | {summary} |",
        f"| 主要風險 | {risk} |",
        f"| 行內意見 | {inline_count} 則 |",
    ]
    if body_only:
        lines += ["", "### 無法定位到行號的意見", "| 位置 | 嚴重度 | 問題 | 修法 |", "| --- | --- | --- | --- |"]
        for item in body_only:
            lines.append(f"| `{item['file']}:{item['line']}` | {item['severity']} | {item['problem']} | {item['fix']} |")
    if inline_count == 0 and not body_only:
        lines += ["", "### 審查意見", "沒有發現問題。"]
    return "\n".join(lines)


def post_inline(repo: str, number: str, commit: str, comments: list[dict]) -> int:
    """逐則建立行內評論，回傳成功數。

    不用 create-review 的 comments 陣列：實測那條路徑會回 200 卻不建立任何行內評論，
    而單則 /pulls/{n}/comments 是可靠的。逐則處理也讓單一失敗不影響其餘意見。
    """
    posted = 0
    for comment in comments:
        try:
            subprocess.run(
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
            posted += 1
        except subprocess.CalledProcessError as error:
            detail = (error.stderr or "")[:200]
            print(f"::warning::行內評論失敗 {comment['path']}:{comment['line']}：{detail}")
    return posted


def update_pr_body(number: str, section: str) -> bool:
    """把審查結果附加到 PR 描述最下面，並取代上一次的區塊。"""
    body = run(["gh", "pr", "view", number, "--json", "body", "--jq", ".body"])
    pattern = re.compile(re.escape(BODY_START) + r".*?" + re.escape(BODY_END), re.DOTALL)
    cleaned = pattern.sub("", body).rstrip()
    merged = f"{cleaned}\n\n{BODY_START}\n{section}\n{BODY_END}\n"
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

    print(f"[1/4] 取得 PR #{number} 的 diff…", flush=True)
    diff = run(["gh", "pr", "diff", number])
    if not diff.strip():
        print("diff 是空的，跳過")
        return 0
    print(f"      diff {len(diff)} 字元，開始呼叫 {model}（streaming）…", flush=True)

    try:
        output, thinking = call_relay(base, key, model, diff)
    except urllib.error.HTTPError as error:
        print(f"::error::中轉回 HTTP {error.code}：{error.read()[:500]!r}")
        return 1
    except Exception as error:  # noqa: BLE001
        print(f"::error::呼叫中轉失敗：{type(error).__name__}")
        return 1

    print(f"[2/4] 收到輸出 {len(output)} 字元（思考 {len(thinking)} 字元），解析 JSON…", flush=True)
    report = parse_report(output)
    if report is None:
        print("::error::模型輸出不是預期的 JSON，未張貼任何意見")
        print("::notice::原始輸出前 1500 字：" + output[:1500].replace("\n", " "))
        return 1

    allowed = commentable_lines(diff)
    inline: list[dict] = []
    body_only: list[dict] = []
    for item in report.get("findings", []):
        try:
            path = str(item["file"]).strip()
            line = int(item["line"])
        except (KeyError, TypeError, ValueError):
            continue
        entry = {
            "file": path,
            "line": line,
            "severity": str(item.get("severity", "中")),
            "problem": str(item.get("problem", "")).strip(),
            "fix": str(item.get("fix", "")).strip(),
        }
        if line in allowed.get(path, set()):
            inline.append(
                {
                    "path": path,
                    "line": line,
                    "side": "RIGHT",
                    "body": f"**{entry['severity']}**\n\n{entry['problem']}\n\n**建議**：{entry['fix']}",
                }
            )
        else:
            body_only.append(entry)

    summary_md = render_summary(report, len(inline), body_only)
    if thinking:
        detail = thinking[:MAX_DETAIL_CHARS]
        summary_md += (
            "\n\n<details>\n<summary>模型的思考過程</summary>\n\n" + detail + "\n\n</details>"
        )

    print(f"[3/4] 張貼行內意見：{len(inline)} 則（另有 {len(body_only)} 則只在摘要）…", flush=True)
    commit = run(["gh", "pr", "view", number, "--json", "headRefOid", "--jq", ".headRefOid"]).strip()
    posted = post_inline(repo, number, commit, inline)
    print(f"      成功 {posted} 則", flush=True)
    print("[4/4] 更新 PR 描述…", flush=True)
    if not update_pr_body(number, summary_md):
        return 1
    print(f"已張貼 {len(inline)} 則行內意見、{len(body_only)} 則摘要意見")
    return 0


if __name__ == "__main__":
    sys.exit(main())