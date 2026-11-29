"""用 Anthropic 相容端點審查 PR，把結果貼成一則 PR 留言。

端點與金鑰來自環境變數（AI_RELAY_BASE／AI_RELAY_KEY），模型是 AI_RELAY_MODEL。
只依賴標準庫與 runner 內建的 gh，不碰 Gradle、不執行專案程式碼。

為什麼用 streaming：中轉站前面是 Cloudflare，非串流的長請求會被 524（origin timeout，
上限約 100 秒）。改成 stream 後只要持續有 token 輸出就不會被判定超時，所以 diff 不需要截斷。
"""

from __future__ import annotations

import json
import os
import re
import subprocess
import sys
import urllib.error
import urllib.request

# 不設 diff 上限、輸出上限拉到模型允許的範圍：維護者明確要求不做成本控制。
MAX_OUTPUT_TOKENS = 32_000

# GitHub 的 PR 描述上限是 65536 字元；思考過程可能很長，超過就截斷而不是讓 gh pr edit 失敗。
MAX_DETAIL_CHARS = 40_000

# 中轉站前面掛了 Cloudflare：預設的 Python-urllib UA 會被 browser-integrity 擋成 403/1010。
DEFAULT_USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

PROMPT = '''你是程式碼審查者。以下是某個 PR 的 diff。

輸出規則（嚴格遵守）：
1. 先單獨輸出一行：<!-- review-start -->
2. 然後輸出審查報告，用下列 Markdown 結構：
   ### 摘要
   | 項目 | 內容 |
   | --- | --- |
   | 變更範圍 | 一兩句話 |
   | 主要風險 | 一兩句話或「無」 |

   ### 審查意見
   | 位置 | 嚴重度 | 問題 | 修法 |
   | --- | --- | --- | --- |
   | `檔案:行號` | 高/中/低 | ... | ... |

   沒有問題時，「審查意見」下只寫：沒有發現問題
3. 最後單獨輸出一行：<!-- review-end -->
4. 報告內全部用繁體中文。不要輸出分析過程、不要用英文。
5. 只報真正的問題：正確性、邊界條件、資源洩漏、時序錯誤、專案慣例違反。
   不要列格式建議、不要讚美。
6. **不要臆測外部套件或 action 的版本是否存在。** 你的知識可能過期：本倉庫已在用
   `actions/checkout@v7`、`actions/setup-python@v7`，它們存在且可用。除非 diff 本身顯示
   明確的版本衝突，否則不要回報「版本不存在」。同理，不要假設任何未出現在 diff 的檔案內容。

diff：
{diff}'''

# PR 描述裡的審查區塊用這兩個標記界定，每次取代上一次的內容，不會愈積愈長。
BODY_START = "<!-- ai-review:start -->"
BODY_END = "<!-- ai-review:end -->"

# 報告用哨兵標記包住：中間可以放表格與排版，標記外的推理一律收進 details。
REPORT_RE = re.compile(r"<!--\s*review-start\s*-->(.*?)<!--\s*review-end\s*-->", re.DOTALL)
# 模型沒遵守標記時的退路：抽「檔案:行號」開頭的行。
FINDING_RE = re.compile(r"^[\w./\\-]+\.\w+:\d+", re.MULTILINE)


def run(cmd: list[str], **kwargs) -> str:
    result = subprocess.run(cmd, capture_output=True, text=True, check=True, **kwargs)
    return result.stdout


def call_relay(base: str, key: str, model: str, diff: str) -> tuple[str, str]:
    """回傳（最終意見, 思考過程）。用 stream 避免 Cloudflare 的 524 超時。"""
    body = {
        "model": model,
        "max_tokens": MAX_OUTPUT_TOKENS,
        "stream": True,
        "messages": [{"role": "user", "content": PROMPT.format(diff=diff)}],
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


def extract_report(text: str) -> tuple[str, str]:
    """把輸出拆成（哨兵內的報告, 哨兵外的雜訊）。"""
    match = REPORT_RE.search(text)
    if match:
        body = match.group(1).strip()
        outside = (text[: match.start()] + "\n" + text[match.end() :]).strip()
        return body, outside
    # 沒標記就退回逐行抽取，至少不要讓推理蓋掉意見。
    hits = [line.strip() for line in text.splitlines() if FINDING_RE.match(line.strip())]
    if hits:
        kept = set(hits)
        rest = "\n".join(l for l in text.splitlines() if l.strip() and l.strip() not in kept)
        return "\n".join(hits), rest
    return "", text


def update_pr_body(number: str, section: str) -> bool:
    """把審查結果附加到 PR 描述最下面，並取代上一次的區塊。失敗回 False。"""
    body = run(["gh", "pr", "view", number, "--json", "body", "--jq", ".body"])
    pattern = re.compile(re.escape(BODY_START) + r".*?" + re.escape(BODY_END), re.DOTALL)
    cleaned = pattern.sub("", body).rstrip()
    merged = f"{cleaned}\n\n{BODY_START}\n{section}\n{BODY_END}\n"
    try:
        subprocess.run(["gh", "pr", "edit", number, "--body-file", "-"], input=merged, text=True, check=True)
    except subprocess.CalledProcessError as error:
        # 描述超長或 API 拒絕時，回報而不是讓 traceback 蓋掉真正的原因。
        print(f"::error::更新 PR 描述失敗（gh 退出碼 {error.returncode}），描述長度 {len(merged)}")
        return False
    return True


def main() -> int:
    key = os.environ.get("AI_RELAY_KEY", "").strip()
    base = os.environ.get("AI_RELAY_BASE", "").strip()
    model = os.environ.get("AI_RELAY_MODEL", "deepseek-v4.1-flash").strip()
    number = os.environ["PR_NUMBER"]

    # fork PR 拿不到 repo secret；這時不審查，也不要讓檢查變紅。
    if not key or not base:
        print("::warning::沒有 AI_RELAY_KEY／AI_RELAY_BASE（fork PR 或未設定），跳過審查")
        return 0

    diff = run(["gh", "pr", "diff", number])
    if not diff.strip():
        print("diff 是空的，跳過")
        return 0

    try:
        review, thinking = call_relay(base, key, model, diff)
    except urllib.error.HTTPError as error:
        print(f"::error::中轉回 HTTP {error.code}：{error.read()[:500]!r}")
        return 1
    except Exception as error:  # noqa: BLE001
        # 只印型別：端點屬於內部資訊，而這個 repo 的 Actions log 是公開的。
        print(f"::error::呼叫中轉失敗：{type(error).__name__}")
        return 1

    findings, noise = extract_report(review)
    if not findings:
        findings = "（模型的輸出沒有 `review-start` 標記，也未符合 `檔案:行號` 格式，原始內容收在下方）"

    section = f"### AI 審查（{model}）\n\n{findings}\n"
    detail = "\n\n".join(part for part in (noise, thinking) if part)
    if len(detail) > MAX_DETAIL_CHARS:
        detail = detail[:MAX_DETAIL_CHARS] + "\n\n（思考過程過長，已截斷）"
    if detail:
        # 推理過程預設收合：它可能很長，展開會蓋掉真正的意見。
        section += "\n<details>\n<summary>模型的思考過程與原始輸出</summary>\n\n" + detail + "\n\n</details>\n"

    if not update_pr_body(number, section):
        return 1
    print("已更新 PR 描述")
    return 0


if __name__ == "__main__":
    sys.exit(main())