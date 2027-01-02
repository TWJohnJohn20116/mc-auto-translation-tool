# MC Auto Translation Tool installation and usage guide

[简体中文](../Zh-cn/USER_GUIDE.md) · [繁體中文](../Zh-tw/USER_GUIDE.md) · [English](USER_GUIDE.md) · [Back to English README](README.md)

## Choose the correct file

Each Minecraft version requires its matching JAR. Do not mix them. The table below is the complete
set of 25 directly installable 1.4.1.2 JARs: one row per file or shared family JAR.

| Minecraft | Mod loader | Java | Also required |
| --- | --- | --- | --- |
| 1.13–1.13.2, 1.14–1.15.2, 1.16–1.16.5, 1.17–1.18.2, 1.19–1.19.4, 1.20–1.20.6, 1.21–1.21.11, 26.1–26.4.1 (single JAR, 53 exact implementations) | Fabric **Loader ≥ 0.19.3** | 8 / 17 / 21 / 25 depending on the game | Matching Fabric API on 1.16 and later |
| 1.8.9 | Forge 11.15.1.x | 8 | No additional mod |
| 1.12.2 | Forge 14.23.5.x | 8 | No additional mod |
| 1.16.5 | Forge 36.2.42 | 8 | No additional mod |
| 1.18.2 | Forge 40.2.21 | 17 | No additional mod |
| 1.19.2 | Forge 43.5.2 | 17 | No additional mod |
| 1.20.1 | Forge 47.4.10 | 17 | No additional mod |
| 1.21, 1.21.1, 1.21.3–1.21.5 | Forge family JAR (1.21＝51.0.33, 1.21.1＝52.1.16, 1.21.3＝53.1.12, 1.21.4＝54.1.18, 1.21.5＝55.1.12) | 21 | No additional mod; 1.21.2 has no implementation |
| 1.21.6–1.21.8 | Forge family JAR (1.21.6＝56.0.9, 1.21.7＝57.0.3, 1.21.8＝58.1.21) | 21 | No additional mod |
| 1.21.9–1.21.11 | Forge family JAR (1.21.9＝59.0.5, 1.21.10＝60.1.13, 1.21.11＝61.2.0) | 21 | No additional mod |
| 26.1–26.1.2 | Forge family JAR (26.1＝62.0.9, 26.1.1＝63.0.2, 26.1.2＝64.1.0) | 25 | No additional mod |
| 26.2 | Forge 65.1.1 | 25 | No additional mod |
| 26.3 | Forge 66.1.0 | 25 | No additional mod |
| 26.4–26.4.1 | Forge family JAR (26.4＝67.0.0, 26.4.1＝68.0.0) | 25 | No additional mod |
| 1.20.1 | NeoForge 47.1.106 | 17 | No additional mod |
| 1.20.4 | NeoForge 20.4.251 | 17 | No additional mod |
| 1.20.6 | NeoForge 20.6.139 | 21 | No additional mod |
| 1.21–1.21.1 | NeoForge family JAR (1.21＝21.0.167, 1.21.1＝21.1.248) | 21 | No additional mod |
| 1.21.2–1.21.5 | NeoForge family JAR (1.21.2＝21.2.1-beta, 1.21.3＝21.3.97, 1.21.4＝21.4.157, 1.21.5＝21.5.98) | 21 | No additional mod |
| 1.21.6–1.21.8 | NeoForge family JAR (1.21.6＝21.6.20-beta, 1.21.7＝21.7.25-beta, 1.21.8＝21.8.54) | 21 | No additional mod |
| 1.21.9–1.21.11 | NeoForge family JAR (1.21.9＝21.9.16-beta, 1.21.10＝21.10.64, 1.21.11＝21.11.45) | 21 | No additional mod |
| 26.1–26.1.2 | NeoForge family JAR (26.1＝26.1.0.19-beta, 26.1.1＝26.1.1.15-beta, 26.1.2＝26.1.2.95) | 25 | No additional mod |
| 26.2 | NeoForge 26.2.0.59 | 25 | No additional mod |
| 26.3 | NeoForge 26.3.0.115 | 25 | No additional mod |
| 26.4–26.4.1 | NeoForge family JAR (26.4＝26.4.0.2-beta, 26.4.1＝26.4.1.0-beta) | 25 | No additional mod |

Place the correct JAR in the game instance's `mods` folder. The server does not need this mod.
The single Fabric JAR accepts only the versions listed one by one above and requires Fabric Loader
≥ 0.19.3 on that instance (the floor the bundle's `fabric.mod.json` declares); on an older Loader it
fails during load with a dependency error. Minecraft 26.4's embedded member requires Fabric Loader 0.20.1
or newer; the bundle-level 0.19.3 floor only covers the older members. Forge family JARs declare a comma-separated union of exact
version restrictions listing only the versions that have an implementation, so 1.21.2 is not in it and
Forge refuses to load the JAR with a dependency error rather than loading it with a missing
implementation. Minecraft 26.4 and 26.4.1 share one Forge JAR because their payloads are identical.
NeoForge also shares one JAR only between versions whose payloads are byte-identical entry by entry after excluding `neoforge.mods.toml`: the `neoforge` dependency range is the union of the members' original ranges, and the Minecraft range lists only member versions as exact restrictions, so a JAR cannot be used across families. The three 1.20.x versions, 26.2, and 26.3 remain separate, and there is no 1.20.2, 1.20.3, or 1.20.5 download.

## First-time setup

The graphical steps below apply to Fabric, Forge, and NeoForge. Open the same
settings screen from the “Translation settings” button at the top-right of
Minecraft's title screen, by pressing `U` in-game, or from Mod Menu's mods list
when that mod is installed. Minecraft 1.12.2 and later have no button on the title
screen; use the speech-bubble icon to the right of the search box on the Language
screen, which you can also reach in-game from Options → Language.
The newly redesigned interface features a clean, tabbed layout organized into four categories (🌐 General, 🎯 Scopes, ⚡ Engine, 💬 Outgoing):

1. **🌐 General Tab**:
   - Master toggle for automatic translation.
   - Select “Target language” (Traditional Chinese, Simplified Chinese, English, Japanese, etc.) directly from the in-place picker.
   - Select “Display mode” (Translated only, Original + translated, etc.).
   - Configure “Translation color” (Aqua, Green, Yellow, etc., or keep original color).
   - Toggle “Local cache” and “UI style” (Animated / Classic).
   - Access full-width “Translation Diagnostics” button to verify status and engine connectivity.
2. **🎯 Scopes Tab**:
   - Granular translation scopes: Chat messages, other mod interfaces, vanilla UI, and player names.
   - Enable “Translate only English in mixed text” to avoid duplicate translations.
   - Configure “Ignored keywords” (comma-separated list skipped during translation).
3. **⚡ Engine Tab**:
   - Switch “Translation service”: Offline local model (llama.cpp), Google, Microsoft, Tencent, LLM (OpenAI/Ollama), or custom API.
   - In Offline mode, select model tier (Lite / Quality), auto-download, and online fallback.
   - In Online / Custom API / LLM modes, configure endpoints and advanced options.
4. **💬 Outgoing Tab**:
   - Enable or disable “Outgoing translation” (disabled by default).
   - Select outgoing target language (automatically disabled/greyed out when outgoing translation is off).
5. Click “Save and apply” at the bottom to commit your changes.

> Minecraft 1.12.2 and later use a new self-drawn screen: the tabs sit on the left with a separate HUD
> tab, every setting has its own row, longer choices open as a drop-down list, and the footer shows
> how many changes are unsaved. “Animated / Classic” is now an animation switch. The arrow keys, Tab,
> and Enter work throughout, and Esc closes an open list first. The General tab
> starts with a live preview that follows the language, the display mode, and the translation color, which
> is picked from swatches; the first one keeps the original color. The Scopes tab has eight cards, and lit
> ones are translated. A card with only some of its surfaces off, for example when the file names just
> `sign`, says “Partly on” and is switched on completely only when you press it. The text of the game's own
> screens is of the same kind as that of mod screens, so switching off “Mod screens” switches it off too.
> Under “Never translate”, press Enter or Add to turn a word into a tag and its × to remove it. The left side of
> the HUD tab shows the whole game screen and, below it, the part around the status in its actual size. Click a
> corner of the screen or drag the status to place it; the buttons in between choose which status to preview. On
> the right, “When” offers always, when it matters, while holding a key, and never, and “Look” sets the colour, the
> size, the distance from the edge, and whether to explain in words; a small window gets a plain list instead.
> In the game the indicator says what is going on: a check mark means all is well, blue dots that texts are
> being translated and how many, a yellow arrow that the offline model is being downloaded or started, a red
> exclamation mark why translation failed, and grey that it is switched off. Work that is over in a moment is not
> announced. The state is spelled out while “Explain in words” is on; without it, only a failure
> is. With “When it matters”, switching translation off is also shown for a few seconds. With “While holding a key”
> the indicator stays hidden until you hold its key, Left Alt by default; press the name of the key on that choice
> to pick another one, or change it under Options, Controls.
> A chat message that takes longer than half a second ends in “…”, and one that failed in “!” until it is
> retried after about 30 seconds. The same tab switches these marks off.
> The Engine tab starts with the service in use, and its Change button lists the others. Below it are the
> address, key, and model, then quality and speed, then the prompt sent to an AI model; a translation
> service has only its connection and speed, and the offline engine shows its model choices directly.
> The keys of every service can be entered here, and a stored key is never shown again. The connection
> test translates one greeting for real, so it uses a tiny amount of quota.
> The two buttons at the bottom left switch between dark and light and pick the accent color; both
> apply and are remembered at once. Other versions keep the screen described above.
>
> The “Cache” tab lists the stored translations, with a search box and the views “Recent”, “All” and
> “Edited”. Choose one to change its translation and press “Save text”, or press “Retranslate” to ask
> the current service again; both, and deleting, take effect at once without “Save and apply”. Your own
> translation comes first wherever the same sentence appears and stays valid when you switch services.
> `{0}` stands for a number or a name that changes and has to stay in the text. “Keep on disk” is the
> former local-cache switch; while it is off, your changes last until the game closes.

“Outgoing translation” is disabled by default. Enable it separately to translate messages you send
into the server's language, and choose the outgoing target from the in-place list. Commands are never
translated. If translation fails or exceeds that Minecraft version's chat length limit, the original
message is sent and a local warning is shown.

`F8` is the master translation toggle. Press it once to enable or disable translation without opening
the settings page. Both `U` and `F8` can be reassigned under “Options → Controls → Key Binds →
MC Auto Translation Tool.” About three seconds after joining a server, the chat area also displays
the key reminder once. The client inserts this reminder directly into the local chat interface; it
is not sent to the server as a player message.

## Offline translation (recommended)

Offline mode needs no API key and requires no service from the project or Minecraft server. New
installations use the following defaults:

```properties
provider=offline
display-mode=translated-only
translate-english-only=true
translated-text-color=original
offline-auto-download=true
offline-model=lite
api-fallback=false
animated-ui=true
```

When translatable text first appears, the mod downloads the llama.cpp engine for the current
platform (about 10–17 MB) and the Lite model (491,400,032 bytes) in the background. The game keeps
showing the original English text during the download and does not block rendering. If the network
disconnects, the `.part` file remains and the next request resumes it. A complete file is used only
after its size and SHA-256 both match. Model downloads prefer the official Qwen repository on
ModelScope for mainland China and fall back to the official Hugging Face source. Engine downloads
use an acceleration source and fall back to the official GitHub release asset.

The default `lite` model is suitable for initial testing. If the computer has at least about 4 GB
of available memory and you want better translation quality, press `U`, change “Offline model” to
`Quality`, and save. The translation service reinitializes immediately and downloads that model on
demand the next time translation is needed. You can also close the game and edit the setting:

```properties
offline-model=quality
```

The Quality model is 1,117,320,736 bytes and is downloaded automatically when needed. Both are
multilingual models, so common languages other than English do not require a separate JAR for each
language. The models and engine are stored in:

```text
config/universal-translator-offline/
```

On Minecraft 1.12.2 and later the Engine tab shows for both models whether they are downloaded and how much
space they take up. You can download, stop, continue and delete them there or open their folder. Closing
the settings does not interrupt a download. A model in use cannot be deleted; choose another model or
service and save first.

The mod starts a local child process that listens only on `127.0.0.1`. It stops the process when the
game exits or the configuration is reapplied. Its runtime log is
`config/universal-translator-offline/llama-server.log`.

“Translation diagnostics” on the settings screen shows the current service, target language,
offline model, model-file integrity, automatic-download setting, disk cache, and latest runtime
state. The diagnostics page never displays API endpoints, keys, or server text, and it updates
download and startup status while open. “Export log” writes a sanitized text report to
`config/universal-translator-diagnostics/`; chat text, translations, endpoints, and keys are
deliberately excluded, so that report can be attached to an issue.

To try an existing LibreTranslate API when offline installation or startup fails, enable “API
fallback.” Text may then be sent to the API; this option is disabled by default. Configure the
fallback provider with:

```properties
api-fallback=true
api-fallback-provider=libretranslate
```

### Tencent Hunyuan translation (legacy compatibility interface)

1. Complete identity verification in Tencent Cloud and activate Tencent Hunyuan.
2. Create a sub-account API key that can call only Hunyuan translation. Do not use a root-account key long term.
3. Keep the game closed and open `config/universal-translator.properties` from the game instance in a plain-text editor.
4. Change the following three lines. Enter your own values after the equals signs and do not share the configuration file or keys:

```properties
provider=tencent-hunyuan
tencent-secret-id=YOUR_SECRET_ID
tencent-secret-key=YOUR_SECRET_KEY
```

The default model is `hunyuan-translation-lite`. To use the full model, also set:

```properties
tencent-model=hunyuan-translation
```

Save the file, start the game, press `U`, confirm that the translation service is Tencent Hunyuan,
and enable automatic translation. Check current quota, billing status, and spending limits in the
Tencent Cloud console.

This option remains only for compatibility with 0.1.x configurations. The legacy Hunyuan platform
has announced shutdown on 2026-09-30. Creating long-lived keys for new installations is not
recommended; prefer Offline or LibreTranslate mode.

### How keys are stored

A key entered in the settings screen or typed into the file is saved in
`config/universal-translator.properties` as an encrypted value starting with `enc:v1:`. Keys typed by
hand, and clear-text keys left by older versions, are rewritten the next time the game starts. The
master key that decrypts them lives outside the game directory, in
`.universal-translator/secret.key` in your user home folder.

- **What this protects**: a configuration file, `config` folder, modpack or instance backup you give
  to someone else does not reveal your keys.
- **What it does not protect**: programs running as the same system user (other mods and malware
  included), and backups that copy your home folder as well. If the account may be compromised,
  revoke the key with the provider.
- **After moving to another computer or deleting `secret.key`**: the key shows as not set; enter it
  again. The old encrypted value stays in the file until you do.
- **If the home folder cannot be written** (some launchers or restricted environments): keys stay in
  clear text.
- **Going back to an older mod version**: it cannot read encrypted values, so enter the keys again.

No system keyring is used: Java 8 has no common API for one, each system needs its own native code,
and another mod in the same process could read the key just as well.

### LibreTranslate

The default address, `http://127.0.0.1:5000/translate`, refers only to a local service on the user's
computer. The project does not start a service on that port. If no translation service is
available, the game keeps showing the original text and remains responsive.

Remote services must use `https://`. If a service needs a key, close the game and set `api-key=`
locally in the game instance's `config/universal-translator.properties`. Do not share this file or
expose its key in chat, issues, or screenshots.

### Local or online LLM API

Select DeepSeek, Qwen, Volcengine Ark, Zhipu, or “LLM API” in the control panel, then open
“LLM API settings…” to enter that provider's endpoint, model, and API key in-game. The five
providers keep independent settings, so switching providers does not overwrite another provider's
credentials. “LLM API” accepts the OpenAI `/v1/chat/completions` format and can connect to an online
service or a user-run local compatible service such as llama.cpp or Ollama. Its default endpoint is:

```text
http://127.0.0.1:8080/v1/chat/completions
```

A local service may omit the API key; an online service must use `https://`. The settings screen
does not reveal a saved key: leave the field blank to keep it or enter a single `-` to clear it.
The endpoint, model name, and key are stored only in the current game instance's
`config/universal-translator.properties`. The mod does not install or start third-party LLM services.

The settings screen's “Fetch model list” button queries the configured endpoint's `/models` catalog
with the current address and key (the endpoint may be either `/v1` or `/v1/chat/completions`), then
lists the model names the server actually serves; click one to fill in the model field. The request
runs in the background, so the screen never freezes, and a failure reports its reason.

### Other online services and custom APIs

Version 1.4 includes adapters for Baidu, Tencent Cloud TMT, Alibaba Cloud MT, Youdao,
Volcengine MT, iFlytek, Huawei Cloud, DeepSeek, Qwen, Volcengine Ark, and Zhipu. Custom HTTPS or
loopback HTTP JSON request templates, headers, and response paths are supported as well. See the
[online API configuration guide](ONLINE_APIS.md) for provider IDs, properties, examples, and safety limits.

## Translation quality mode and custom system prompt

### Translation quality mode

`translation-quality` controls how long and how strict the system prompt sent to an LLM is. It
**changes the prompt only**: the model, the `temperature`, the output ceiling, the reasoning-budget
escalation and the batching protocol are untouched.

```properties
translation-quality=standard
```

| Value | Meaning |
| --- | --- |
| `fast` | Shortest prompt, fewest instructions, lowest latency. |
| `standard` | The default; character-for-character identical to the prompt used before this setting existed. |
| `high` | Adds strictness to the standard prompt: preserve tone and register, translate repeated game terms identically, never add, drop or reorder meaning, and keep line alignment. |

The in-game "diagnostics" screen has a quality-mode cycle button that switches and applies the
mode immediately. The setting can also be edited in the configuration file with the game closed.
Each mode uses its own cache key, so switching modes never returns a translation produced under
different instructions. `fast` and `high` only apply to LLM / OpenAI-compatible services;
LibreTranslate, Baidu and the other non-LLM services take no system prompt at all.

### Custom system prompt

A non-empty `custom-system-prompt` **replaces** the built-in prompt entirely, for every quality
mode:

```properties
custom-system-prompt=You are a Minecraft localization editor. Translate to {target}.
```

Supported placeholders:

| Placeholder | Expands to |
| --- | --- |
| `{target}` | Target language, e.g. `繁體中文 (zh-TW)` |
| `{source}` | Source language; `auto` expands to `auto-detect` |
| `{kind}` | Text kind, e.g. `CHAT`, `SCOREBOARD_LINE` |
| `{mode}` | Active quality mode, e.g. `high` |

Any other `{name}` is left untouched. A multi-line prompt is written with `\n` in
`.properties`, which `Properties.load` restores to real line breaks; the in-game diagnostics
field accepts `\n` as well.

**Guardrail and warning**: whatever the custom text says, a fixed requirement is appended to it —
"reply with only the translation" and "one output line per input line, in the same order, without
merging or omitting". A custom prompt therefore cannot switch off the restoration of player names,
URLs, numbers and `§` formatting codes, and cannot switch off line alignment. If your prompt asks
for something like "explain first, then translate" or "answer in JSON", the appended requirement
still applies and the translation will usually be worse; write it on the assumption that only the
translation and one line per input line may come back.

## Concurrency and batching (performance tuning)

The mod translates several texts at once by default so that waiting time stays short. All three
settings live in the game instance's `config/universal-translator.properties`:

```properties
translation-workers=4
batch-size=8
batch-window-ms=30
```

| Setting | Default | Range | Meaning |
| --- | --- | --- | --- |
| `translation-workers` | `4` | 1–16 | Concurrent translation threads; `1` runs everything one after another. |
| `batch-size` | `8` | 1–16 | How many texts one request may carry; `1` turns batching off (one request per text, the old behaviour). |
| `batch-window-ms` | `30` | 0–500 | How long a request waits for siblings to batch with, in milliseconds; `0` does not wait. |

A value outside its range is pulled to the nearest end of the range, and an unparseable one falls
back to the default: neither is ever rejected, and translation never fails because of them. The
diagnostics bundle reports the value actually in use, so a typo is visible there.

`batch-size=1` turns batching off completely: every text gets a request of its own and nothing
waits to fill a batch. `batch-window-ms=0` does not wait at all, so a request leaves immediately.

**The offline llama.cpp provider always uses one worker and a batch size of 1**, whatever these
settings say, because its local server is single-threaded.

The settings screen's “Engine” tab carries the “Workers:” and “Batch size:” buttons. They take
effect only after “Save and apply” is pressed: saving rebuilds the translation session and applies
the new worker count, so **no game restart is needed**. `batch-window-ms` has no in-game control
and is edited in the configuration file only.

## Translation statistics

The mod accumulates translation counters across sessions and stores them in:

```text
config/universal-translator-stats.properties
```

| Counter | Meaning |
| --- | --- |
| requests / success / failure | Provider requests actually issued, and how many succeeded |
| failure reasons | auth, rate limit, server, request, timeout, network, invalid output, other |
| cache | hits, misses and the resulting hit rate |
| latency | average and p95 over the most recent 512 requests |
| tokens | prompt and completion tokens the service reported (non-streamed responses only) |
| per provider | requests, successes, failures and average latency for each provider |

The file is read when the game starts, written every 60 seconds while it runs, and written once
more when the game exits. A failed write — a read-only configuration directory, for instance — is
ignored and never affects a translation, and the translation path performs no extra disk I/O.

On Fabric 1.20.1 and 1.21 the "diagnostics" screen switches between "Show statistics" and
"Show diagnostics", and "Reset statistics" clears the totals. Other platforms still record and
persist the counters, and they are appended to the file produced by "Export diagnostics"
(`config/universal-translator-diagnostics/`).

## Debug mode and the diagnostics bundle

"Debug mode" on the diagnostics screen turns the request trace on (it is off by default). While it
is on the mod appends requests to:

```text
config/universal-translator-debug.log
```

Each entry carries the time, provider, host-only endpoint, model, text kind, length and a truncated
preview (at most 120 characters), retries with their backoff in milliseconds, streaming events,
cache hits and misses, and the failure reason. Every value is redacted first: API keys, the
`Authorization` / `api-key` / `x-api-key` / `x-goog-api-key` headers, `sk-` tokens and long base64
runs are all replaced, and only the host of an endpoint survives. Once the file passes 2 MB it is
rotated once, to `universal-translator-debug.log.1`.

With the mode off nothing is written at all, so the translation path behaves exactly as before.

"Export bundle" writes a zip into `config/` (`universal-translator-diagnostics-<time>.zip`)
containing:

| Entry | Contents |
| --- | --- |
| `environment.txt` | Mod version, platform, Java version and vendor, operating system |
| `diagnostics.txt` | The diagnostics screen's lines plus the translation statistics |
| `config.properties` | The configuration, redacted — no key and no endpoint |
| `debug.log` | The debug log, redacted (a single note when the mode was off) |

Everything is exported as a redacted copy, so the configuration and log the game is using are never
altered.

## What can be translated

The mod works at the final text-rendering layer. Even before a world is joined it covers mod settings,
quest books, recipe/item interfaces, and custom modpack title screens that use Minecraft's font
renderer. In a world it also covers chat, scoreboards, the Tab list, Action Bar, titles, Boss Bar,
menu/container titles, item names and Lore, tooltips, books, signs, holographic text, and entity
names. Player names, the current server IP/domain and port,
URLs, numbers, percentages, time values, and Minecraft `§` formatting codes are separated locally.
Player names are protected by default; enabling “Player names” allows them to be translated, while
addresses, numbers, and formatting values remain protected from the translation model or API.

“Blocked keywords” accepts comma-, semicolon-, or line-separated entries and matches without regard
to case. If the source contains any entry, the entire text stays unchanged and is never sent to the
translation service. For example, `hello,advertisement` skips chat, UI text, and outgoing translation
that contains either keyword.

“Surfaces left untranslated” narrows the two coarse halves further. It accepts the group names
`chat`, `scoreboard`, `player-list`, `titles`, `items`, `world`, and `misc`, or a single surface
such as `sign`, `book`, `hologram`, `entity-name`, `container-title`, `item-name`, `item-lore`,
`tooltip`, `boss-bar`, `disconnect-reason`, `toast`, or `other`. A surface named there always keeps
its source text. The configuration key behind the field is `disabled-kinds`; Minecraft 1.12.2 and later switch the groups with
cards instead, and single surfaces can still be named in the file. The two coarse switches still come first: a surface has to be allowed by “Chat” or
“Other UI” before this list is consulted, so the list can only shrink the translated range and never
switches a disabled surface back on. Names that mean nothing are ignored rather than guessed at.

For mixed text such as “Welcome 欢迎,” only `Welcome` is sent to the translation service by
default. The existing Chinese text is reassembled locally without changes. This behavior can be
disabled in the settings. Translations are aqua by default; green, gold, light purple, yellow,
white, and original-color options are also available.

Text cannot be captured automatically when a server or modpack embeds it in an image or a third-party mod
bypasses the vanilla font renderer. Complex multicolored Text components may currently preserve
only the first style segment in the translation, but original click and hover data is never written
back or sent to the server.

## Cache and privacy

- Source text is not written to cache files in plaintext; cache keys are SHA-256 hashes.
- Player names do not enter model requests by default; they participate only after “Player names” is enabled.
- Text matching a blocked keyword never enters a model request.
- Server addresses, numbers, and existing Chinese do not enter model requests and are reassembled locally. With Traditional Chinese as the target, Simplified characters are converted locally as well.
- Translations are stored locally to reduce repeated requests and scoreboard refresh latency.
- The cache tab of Minecraft 1.12.2 and later shows source text, but keeps it in memory only, so it is gone
  when the game closes. Translations from earlier sessions say “Original not kept” until their sentence
  appears again. Translations you changed are stored in plaintext in the cache file, like all others.
- The disk cache can be disabled in settings; a runtime-only memory cache still exists until restart.
- Disabling “Chat content” prevents chat HUD text from reaching the service; disabling “Other interfaces” blocks server interfaces, mod menus, and modpack content.
- “Outgoing translation” independently controls normal chat sent by the player; it is disabled by default and commands are never translated.
- No new translation request is created after the master switch is turned off.

## Troubleshooting

**Text is never translated**

Confirm that the master switch is enabled. First-time offline use downloads about 502 MB. Press `U`
again to inspect the status and check
`config/universal-translator-offline/llama-server.log`. A `.part` file means the download is not
complete; stay online and join the server again to resume it. In API mode, also confirm that the
endpoint is reachable and that remote addresses use HTTPS. A new sentence first appears in its
original form and is replaced on later frames after background processing finishes.

**The server is lagging. Does the project need access to it for testing?**

No. The mod runs entirely on the client, and development and most tests do not depend on a server.
Final compatibility testing can use a normal test server. A laggy server is useful only for a later,
dedicated high-latency scenario test.

**Does outgoing translation affect chat signatures or require server-side installation?**

The server does not need the mod. When outgoing translation is disabled, outgoing messages are not
modified. When enabled, normal chat is translated locally in the background and sent through the
vanilla chat path so the game signs it normally. Commands remain unchanged. Servers with additional
chat verification may impose their own restrictions, which is why the feature is disabled by default.

## Current version

This guide covers the `1.4.1.2` release. Fifty-four release build targets are packaged into 25
installable JARs. Every target must pass clean builds, shared-core tests, and release-structure checks;
the Fabric bundles also run real Loader selection checks, while Forge and NeoForge family JARs verify
that member payloads are identical entry by entry and that metadata declares only member versions. Minecraft 26.4 for Fabric, Forge 67.0.0, and
NeoForge 26.4.0.2-beta passed the existing CI build and prepare-release validation. The new Minecraft 26.4.1 targets (Fabric, Forge 68.0.0, and NeoForge 26.4.1.0-beta) are included in this release, with build and release validation subject to this release CI result.
Back up the configuration before updating.
When reporting untranslated
interface text, include the Minecraft version, loader version, interface location, and `latest.log`,
but omit API keys and private chat content.