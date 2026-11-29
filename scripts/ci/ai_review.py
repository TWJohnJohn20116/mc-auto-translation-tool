"""用 Anthropic 相容端點審查 PR，把結果貼成一則 PR 留言。

端點與金鑰來自環境變數（AI_RELAY_BASE／AI_RELAY_KEY），模型是 AI_RELAY_MODEL。
只依賴標準庫與 runner 內建的 gh，不碰 Gradle、不執行專案程式碼。

為什麼不用 claude-code-action：那個 Action 需要完整的 agentic tool loop，而中轉端點通常只保證
基本的 /v1/messages 協議。自己呼叫是最小依賴，也方便限制 diff 大小控制成本。
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

# 不設 diff 上限、輸出上限拉到模型允許的範圍：維護者明確要求不做成本控制。
# 代價是 token 用量隨 PR 大小線性成長。
MAX_OUTPUT_TOKENS = 32_000

# 中轉站前面掛了 Cloudflare：預設的 Python-urllib UA 會被它的 browser-integrity 檢查擋成
# 403 error code 1010（本機用 curl 打得到，是因為 curl 的 UA 被允許）。這裡固定用一般瀏覽器 UA。
DEFAULT_USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

PROMPT = '''你是程式碼審查者。以下是某個 PR 的 diff。

規則：
- 直接輸出最終審查意見。**不要輸出分析過程、不要輸出思考步驟、不要用英文。**
  （中轉的模型會把推理寫進 thinking block；只要照這裡的規則，text 就會是乾淨的結果。）
- 每則意見一行：`檔案:行號` — 問題、為什麼會壞、怎麼修。
- 只報真正的問題：正確性、邊界條件、資源洩漏、時序錯誤、專案慣例違反。
  不要列格式建議、不要讚美、不要寫總結。
- 沒有問題就只輸出：沒有發現問題

diff：
{diff}'''


def run(cmd: list[str], **kwargs) -> str:
    result = subprocess.run(cmd, capture_output=True, text=True, check=True, **kwargs)
    return result.stdout


def call_relay(base: str, key: str, model: str, diff: str) -> tuple[str, str]:
    """回傳（最終意見, 思考過程）。思考過程由呼叫端收進 <details>。"""
    body = {
        "model": model,
        "max_tokens": MAX_OUTPUT_TOKENS,
        "messages": [{"role": "user", "content": PROMPT.format(diff=diff)}],
    }
    request = urllib.request.Request(
        base.rstrip("/") + "/v1/messages",
        data=json.dumps(body).encode(),
        headers={
            "x-api-key": key,
            "anthropic-version": "2023-06-01",
            "content-type": "application/json",
            "user-agent": os.environ.get("AI_RELAY_USER_AGENT", DEFAULT_USER_AGENT),
        },
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=600) as response:
        payload = json.load(response)
    content = payload.get("content", [])
    text = "".join(b.get("text", "") for b in content if b.get("type") == "text").strip()
    thinking = "".join(b.get("thinking", "") for b in content if b.get("type") == "thinking").strip()
    return text, thinking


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
        # urllib 的例外字串會帶完整 URL，直接印等於把中轉位址寫進 log。
        print(f"::error::呼叫中轉失敗：{type(error).__name__}")
        return 1

    if not review:
        print("::error::中轉回了空的內容")
        return 1

    note = "<!-- ai-relay-review -->\n\n"
    note += f"### AI 審查（{model}）\n\n{review}\n"
    # 思考過程預設收合：它可能很長且多半是英文推理，展開會蓋掉真正的意見。
    if thinking:
        note += "\n<details>\n<summary>模型的思考過程</summary>\n\n" + thinking + "\n\n</details>\n"

    subprocess.run(["gh", "pr", "comment", number, "--body-file", "-"], input=note, text=True, check=True)
    print("已張貼審查留言")
    return 0


if __name__ == "__main__":
    sys.exit(main())