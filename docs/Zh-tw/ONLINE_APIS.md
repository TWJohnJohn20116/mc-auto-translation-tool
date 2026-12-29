# 線上翻譯 API 設定

[返回使用指南](USER_GUIDE.md) · [简体中文完整設定表](../Zh-cn/ONLINE_APIS.md) · [English](../en/ONLINE_APIS.md)

本版支援 `offline`、`libretranslate`、`baidu`、`tencent-tmt`、`tencent-hunyuan`、
`aliyun-mt`、`youdao`、`volcengine-mt`、`iflytek-niutrans`、`huawei-cloud-mt`、`deepseek`、
`dashscope`、`volcengine-ark`、`zhipu`、`openai-compatible`、`azure-openai`、`deepl`、
`gemini`、`claude` 與 `custom-http-json`。

Azure OpenAI、DeepL、Gemini 與 Claude 使用各自的原生協定，而非 OpenAI 相容介面，因此各有
自己的設定鍵（`azure-openai-*`、`deepl-*`、`gemini-*`、`claude-*`）。四者都能在設定頁的
「LLM API 設定…」填寫端點、模型與金鑰（各自獨立保存），也可以直接寫在設定檔；設定頁的
「測試連線」會用各自的協定發送最小請求，而不是一律送出 OpenAI 聊天請求。

Minecraft 26.1–26.4.1 的引擎分頁可以填寫所有服務的欄位，不必修改檔案；只有自訂請求頭
（`custom-api-header.*`）與逾時、重試等進階選項仍需寫在設定檔中。

所有服務專用欄位、自訂 JSON 範本及安全限制請參閱
[簡體中文完整 API 設定表](../Zh-cn/ONLINE_APIS.md)。請勿公開真實密鑰。遠端端點必須使用
HTTPS；HTTP 只允許 `127.0.0.1`、`localhost` 與 `::1`。自訂模式只允許 POST 或 PUT，
會限制範本及請求頭大小，而且不會執行腳本或任意程式碼。

```properties
api-connect-timeout-ms=5000
api-read-timeout-ms=120000
api-max-attempts=3
api-min-request-interval-ms=60
```

只有網路錯誤、逾時、限流及伺服器錯誤會重試；鑑權與請求格式錯誤會立即停止。

## 自訂服務商（Minecraft 26.1–26.4.1）

引擎分頁的服務清單最下方可以新增最多 20 個自己的服務商，各自有名稱、介面、位址、金鑰與模型。
介面有三種：`openai`（OpenAI 相容）、`anthropic`（Claude 使用的介面）與 `gemini`。`anthropic` 與
`gemini` 的位址留空就用官方位址；填中轉站位址時可以只填網域，路徑會自動補上。

```properties
provider=custom-service-1
custom-service-1-name=我的中轉站
custom-service-1-protocol=openai
custom-service-1-endpoint=https://example.com/v1
custom-service-1-api-key=
custom-service-1-model=模型名稱
```

原本的「OpenAI 相容」設定在開啟設定頁時會自動轉成一個自訂服務商，按下儲存後寫入檔案。其他版本仍使用
`openai-compatible` 與 `llm-api-*`。
