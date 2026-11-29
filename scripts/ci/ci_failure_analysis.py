"""分析「主要建置」失敗的 run，判斷紅燈是否與本次 PR 變更相關。

由 .github/workflows/ci-failure-analysis.yml 以 workflow_run 觸發。
只讀 log 與 diff，不執行專案程式碼。
"""

from __future__ import annotations

import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

MAX_LOG_CHARS = 40_000
MAX_DIFF_CHARS = 40_000
# 輸出上限。失敗分析要貼 log 與判斷，留寬一點。
MAX_OUTPUT_TOKENS = 16_000

DEFAULT_USER_AGENT = (
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
    "(KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
)

PROMPT = """以下是某個 PR 的變更，以及 CI 失敗的 job 名稱與 log 尾部。

判斷：這次紅燈是否與 PR 變更相關？
- 若相關：指出是哪個檔案或行為造成，並給修法。
- 若無關（環境、依賴解析、限流、暫態故障）：說明判斷依據，建議重跑。

輸出格式（繁體中文，不要輸出分析過程、不要英文）：
**判定**：與本次變更相關／與本次變更無關
**原因**：一兩句話
**建議**：具體動作

"""


def run(cmd: list[str], **kwargs) -> str:
    result = subprocess.run(cmd, capture_output=True, text=True, check=True, **kwargs)
    return result.stdout


def call_relay(base: str, key: str, model: str, fixed: str, variable: str = "") -> str:
    """串流呼叫，取最終文字（思考過程丟棄）。固定前綴標 cache_control 以命中快取。"""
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
    parts: list[str] = []
    with urllib.request.urlopen(request, timeout=900) as response:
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
            if delta.get("type") == "text_delta":
                parts.append(delta.get("text", ""))
    return "".join(parts).strip()


def main() -> int:
    key = os.environ.get("AI_RELAY_KEY", "").strip()
    base = os.environ.get("AI_RELAY_BASE", "").strip()
    model = os.environ.get("AI_RELAY_MODEL", "deepseek-v4.1-flash").strip()
    repo = os.environ.get("REPO", "").strip()
    run_id = os.environ.get("RUN_ID", "").strip()

    if not key or not base or not repo or not run_id:
        print("::warning::缺少設定，跳過失敗分析")
        return 0

    print(f"[1/3] 取得 run {run_id} 的關聯 PR…", flush=True)
    try:
        info = json.loads(run(["gh", "api", f"repos/{repo}/actions/runs/{run_id}"]))
    except (subprocess.CalledProcessError, json.JSONDecodeError):
        print("::warning::讀不到 run 資訊，跳過")
        return 0
    prs = info.get("pull_requests") or []
    if not prs:
        print("這個 run 沒有關聯 PR，跳過")
        return 0
    number = str(prs[0]["number"])

    print("[2/3] 收集失敗 job 與 log…", flush=True)
    try:
        jobs = json.loads(run(["gh", "run", "view", run_id, "--repo", repo, "--json", "jobs"]))
    except (subprocess.CalledProcessError, json.JSONDecodeError):
        print("::warning::讀不到 job 清單，跳過")
        return 0
    failed = [job["name"] for job in jobs.get("jobs", []) if job.get("conclusion") == "failure"]
    if not failed:
        print("沒有失敗的 job，跳過")
        return 0
    try:
        log = run(["gh", "run", "view", run_id, "--repo", repo, "--log-failed"])
    except subprocess.CalledProcessError:
        log = ""
    log = log[-MAX_LOG_CHARS:]
    diff = run(["gh", "pr", "diff", number, "--repo", repo])[:MAX_DIFF_CHARS]

    variable = (
        "\n\n失敗的 job：\n" + "、".join(failed)
        + "\n\nlog 尾部：\n" + (log or "（取不到 log）")
        + "\n\nPR diff：\n" + (diff or "（取不到 diff）")
    )
    try:
        answer = call_relay(base, key, model, PROMPT, variable)
    except urllib.error.HTTPError as error:
        print(f"::error::中轉回 HTTP {error.code}")
        return 1
    except Exception as error:  # noqa: BLE001
        print(f"::error::呼叫中轉失敗：{type(error).__name__}")
        return 1

    if not answer:
        print("::error::模型沒有輸出")
        return 1

    print("[3/3] 貼上分析…", flush=True)
    note = (
        "<!-- ci-failure-analysis -->\n\n"
        f"### CI 失敗分析（{model}）\n\n{answer}\n\n"
        f"<sub>run {run_id}；失敗的 job：{'、'.join(failed)}</sub>\n"
    )
    subprocess.run(["gh", "pr", "comment", number, "--repo", repo, "--body-file", "-"],
                   input=note, text=True, check=True)
    print("已張貼失敗分析")
    return 0


if __name__ == "__main__":
    sys.exit(main())