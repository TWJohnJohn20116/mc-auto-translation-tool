# Online translation API configuration

[Back to the user guide](USER_GUIDE.md) · [简体中文](../Zh-cn/ONLINE_APIS.md) · [繁體中文](../Zh-tw/ONLINE_APIS.md)

The current release supports `offline`, `libretranslate`, `baidu`, `tencent-tmt`, `tencent-hunyuan`,
`aliyun-mt`, `youdao`, `volcengine-mt`, `iflytek-niutrans`, `huawei-cloud-mt`, `deepseek`,
`dashscope`, `volcengine-ark`, `zhipu`, `openai-compatible`, `azure-openai`, `deepl`, `gemini`,
`claude`, and `custom-http-json` in `config/universal-translator.properties`.

Azure OpenAI, DeepL, Gemini and Claude speak their own protocols rather than the OpenAI-compatible
one, and each has its own property keys (`azure-openai-*`, `deepl-*`, `gemini-*`, `claude-*`).
All four are configured through the settings screen's "LLM API settings…" editor — endpoint, model
and key are stored per service — or directly in the configuration file. The connection test uses
each service's own protocol instead of posting an OpenAI chat request.

On Minecraft 1.12.2 and later the Engine tab has the fields of every service, so the file need not be
edited; only custom request headers (`custom-api-header.*`) and advanced options such as timeouts and
retries still belong in the configuration file.

The canonical list of provider-specific property names and safe custom-JSON examples is maintained in
the [Simplified Chinese API guide](../Zh-cn/ONLINE_APIS.md). Never publish real credentials. Remote
endpoints must use HTTPS; HTTP is allowed only for the exact loopback hosts `127.0.0.1`, `localhost`,
and `::1`. The custom provider accepts only POST or PUT, applies bounded templates and headers,
and never executes scripts or arbitrary code.

Common reliability settings are:

```properties
api-connect-timeout-ms=5000
api-read-timeout-ms=120000
api-max-attempts=3
api-min-request-interval-ms=60
```

Only network failures, timeouts, rate limits, and server errors are retried. Authentication and malformed
request errors fail immediately. Online providers send enabled visible text to the selected service; use
the separate chat and non-chat privacy switches to control that transmission.

## Custom services (Minecraft 1.12.2 and later)

At the end of the list of services on the Engine tab you can add up to 20 services of your own, each
with a name, an interface, an address, a key and a model. There are three interfaces: `openai`
(OpenAI-compatible), `anthropic` (the one Claude uses) and `gemini`. For `anthropic` and `gemini` an
empty address means the official one, and the host alone is enough for a relay; the path is added.

```properties
provider=custom-service-1
custom-service-1-name=My relay
custom-service-1-protocol=openai
custom-service-1-endpoint=https://example.com/v1
custom-service-1-api-key=
custom-service-1-model=model-name
```

Existing "OpenAI-compatible" settings turn into a custom service when the settings screen is opened and
are written to the file once you save. Other versions keep using `openai-compatible` and `llm-api-*`.
