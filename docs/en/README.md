# MC Auto Translation Tool

[![主要建置](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml/badge.svg)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml)

**MC Auto Translation Tool** is a charity-driven, open-source, client-only full-interface translation mod
for Minecraft Java Edition. The server does not need the mod; it translates player-visible text such as
chat, quest books, mod menus, scoreboards, item descriptions, and signs.

[简体中文](../Zh-cn/README.md) · [繁體中文](../Zh-tw/README.md) · [English](README.md) · [Repository home](../../README.md)

[⬇️ Download the latest release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/latest) ·
[📖 Install and use](USER_GUIDE.md) ·
[✅ Compatibility matrix](COMPATIBILITY.md) ·
[📝 Changelog](../../CHANGELOG.md)

> See [GitHub Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/latest) for the
> current stable version and publication date. Use only the JAR matching your Minecraft version and mod loader.

## Why use it

| Feature | Description |
| --- | --- |
| Full-interface translation | Covers chat, quest and recipe screens, mod menus, scoreboards, Tab, titles, boss bars, containers, item names and lore, books, signs, holograms, and more |
| Client-only | Minecraft servers do not need the mod and receive no extra mod network packets |
| Local offline mode | The recommended built-in mode requires no API key; its model and translation content remain on the user's computer |
| Multiple providers | Built-in Chinese MT and LLM services, plus LibreTranslate, OpenAI-compatible, and custom HTTP JSON APIs |
| Responsive and resilient | Translation runs in the background; unfinished requests and service failures keep the original text without blocking rendering |
| Privacy protection | Player names are separated locally by default and can be translated only when explicitly enabled; server addresses, URLs, numbers, and formatting codes remain protected |
| Per-surface switches | Narrow “Chat” and “Other UI” per surface; naming `chat`, `titles`, or `sign` turns that one surface off |
| Blocked keywords | Custom skip-translation keywords; matching text stays original and is never sent to the offline model or an online API |
| Local cache | Coalesces identical requests and caches translations to reduce latency and remote-service costs |
| Optional outgoing translation | Can translate normal chat and send it in order; this is off by default and commands always remain unchanged |

## Quick start

1. Check the **Minecraft version, mod loader, and Java version** used by the game instance.
2. Open the [latest release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/latest) and select a JAR from the table below.
3. Remove every older `MCAutoTranslationTool-*` copy from that instance's `mods` folder (the wildcard already covers all older releases, whatever their version number), then add exactly one JAR matching your Minecraft version and loader. Fabric also requires the matching version of Fabric API.
4. Start the game. Press `F8` to toggle automatic translation. Open settings from the title-screen “Translation settings” button, by pressing `U`, or from the mods list if Mod Menu is installed.On Fabric 1.0–1.13.2 there is no key-binding API, so both keys are configured in `config/universal-translator.properties` (`settings-key` / `toggle-key`, for example `F7` and `J`).
5. For a first run, choose **Offline** and **Translated only**. See the [installation and usage guide](USER_GUIDE.md) for details.

Fabric, Forge, and NeoForge all open the graphical settings with `U`, including blocked keywords
and the player-name switch. Fabric instances with Mod Menu can also open that same screen from
the mods list. Tencent credentials and other advanced provider keys can still be
edited in `config/universal-translator.properties`.

## Downloads and version selection

Pick the loader first, then the matching JAR. The stable release turns 54 build artifacts into
**37 directly installable JARs**. These links are updated with the README whenever a new stable
version is published.

The source tree also contains Ornithe / early Fabric targets (26 releases in 1.3.1–1.8.8, plus
1.8.9–1.12.2). Those targets are not packed into the current GitHub stable download.

### Fabric: one JAR

This JAR embeds **53 exact-version implementations**: 1.13, 1.13.1, 1.13.2; 1.14–1.14.4,
1.15–1.15.2; 1.16–1.16.5; 1.17, 1.17.1, 1.18, 1.18.1, 1.18.2; 1.19–1.19.4; 1.20–1.20.6;
1.21–1.21.11; 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1. A game version outside that list has no
implementation to select.

**Requirement: Fabric Loader ≥ 0.19.3.** That is the floor the bundle's `fabric.mod.json` declares
for `fabricloader`. An instance on an older Loader (for example Legacy Fabric 0.16.10 as commonly
used on 1.13.2, or a launcher still pinned to 0.18.1 on 1.20.1 / 1.21.11) fails during load with
`requires fabric loader 0.19.3 or later`, and the mod does not load at all. Raise the instance's
Loader to 0.19.3 or newer first. For Minecraft 26.4 specifically, the embedded member requires Fabric
Loader 0.20.1 or newer; the bundle-level 0.19.3 floor only covers the older members.

Java is 8, 17, 21, or 25 depending on the game. 1.14–1.14.2 only ship a bootstrap implementation
because Yarn cannot remap those snapshots; the full settings UI starts at 1.14.3.

[Download the Fabric JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-fabric-all.jar)

1.3.1–1.12.2 (Fabric / Ornithe) is not shipped in this release: the 26 releases in 1.3.1–1.8.8 and
the 15 releases in 1.8.9–1.12.2 can still be built from source, while 1.0.0–1.2.5, 1.6.2, 1.7.3,
1.7.5, and 1.7.7 have no target project at all. Do not use `fabric-all` on a game version that is
not listed as included.

### Forge: choose by Minecraft version

Forge shares a JAR only between adjacent versions with verified compatibility. It has no Fabric-style
nested implementation selection. A family JAR declares a comma-separated union of exact version
restrictions in `mods.toml` (for example `[1.21,1.21],[1.21.1,1.21.1],[1.21.3,1.21.3]`) and lists only
the versions that actually have an implementation: **1.21.2 is not in that union, so Forge refuses to
load the JAR with a dependency error** instead of loading it and missing an implementation. Only the
versions listed row by row below are actually supported.

| Minecraft | Java | Download |
| --- | ---: | --- |
| 1.8.9 | 8 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.8.9-forge.jar) |
| 1.12.2 | 8 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.12.2-forge.jar) |
| 1.16.5 | 8 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.16.5-forge.jar) |
| 1.18.2 | 17 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.18.2-forge.jar) |
| 1.19.2 | 17 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.19.2-forge.jar) |
| 1.20.1 | 17 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-forge.jar) |
| 1.21, 1.21.1, 1.21.3–1.21.5 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-1.21.5-forge.jar) |
| 1.21.6–1.21.8 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-1.21.8-forge.jar) |
| 1.21.9–1.21.11 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-1.21.11-forge.jar) |
| 26.1–26.1.2 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-26.1.2-forge.jar) |
| 26.2 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-forge.jar) |
| 26.3 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-forge.jar) |
| 26.4 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-forge.jar) |
| 26.4.1 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-forge.jar) |

### NeoForge: one JAR per game version

NeoForge / FML **cannot** nest several implementations that share the same `modId` and then enable
only the one matching the current game, the way Fabric Loader does. Duplicate mod IDs fail to load,
and Jar-in-Jar is for embedding libraries. 1.20.1 (Java 17, NeoForge 47) is also incompatible with
1.21.1 / 1.21.3 / 1.21.11 (Java 21, NeoForge 21.1 / 21.3 / 21.11), so the stable release ships one separate
JAR per game version, twenty-two in total. NeoForge ships only the twenty-two versions in the table
below: 1.20.2 cannot resolve its coordinates, and 1.20.3 and 1.20.5 have no target, so none of them is downloadable.

| Minecraft | NeoForge | Java | Download |
| --- | --- | ---: | --- |
| 1.20.1 | 47.1.106–47.1.x | 17 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-neoforge.jar) |
| 1.20.4 | 20.4.251 | 17 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.4-neoforge.jar) |
| 1.20.6 | 20.6.139 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.6-neoforge.jar) |
| 1.21 | 21.0.167 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-neoforge.jar) |
| 1.21.1 | 21.1.248 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.1-neoforge.jar) |
| 1.21.2 | 21.2.1-beta | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.2-neoforge.jar) |
| 1.21.3 | 21.3.97 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.3-neoforge.jar) |
| 1.21.4 | 21.4.157 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.4-neoforge.jar) |
| 1.21.5 | 21.5.98 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.5-neoforge.jar) |
| 1.21.6 | 21.6.20-beta | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-neoforge.jar) |
| 1.21.7 | 21.7.25-beta | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.7-neoforge.jar) |
| 1.21.8 | 21.8.54 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.8-neoforge.jar) |
| 1.21.9 | 21.9.16-beta | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-neoforge.jar) |
| 1.21.10 | 21.10.64 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.10-neoforge.jar) |
| 1.21.11 | 21.11.45 | 21 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.11-neoforge.jar) |
| 26.1 | 26.1.0.19-beta | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-neoforge.jar) |
| 26.1.1 | 26.1.1.15-beta | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.1-neoforge.jar) |
| 26.1.2 | 26.1.2.95 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.2-neoforge.jar) |
| 26.2 | 26.2.0.59 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-neoforge.jar) |
| 26.3 | 26.3.0.115 | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-neoforge.jar) |
| 26.4 | 26.4.0.2-beta | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-neoforge.jar) |
| 26.4.1 | 26.4.1.5-beta | 25 | [Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-neoforge.jar) |

> **Do not mix loaders or use a JAR outside the range in its filename.** Adjacent Minecraft releases may
> change rendering APIs and Mixin targets. Release metadata includes only versions that completed validation.

[View the latest release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/latest) ·
[View all releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) ·
[View actual validation coverage](COMPATIBILITY.md)

## Translation methods and privacy

| Method | API key required | Text leaves the computer | Best for |
| --- | --- | --- | --- |
| Offline Lite / Quality | No | No | Recommended; downloads the platform engine and selected model on first use |
| Local LibreTranslate | Depends on service | No | Users already running LibreTranslate locally |
| Remote LibreTranslate | Depends on service | Yes | A trusted HTTPS translation service |
| Local OpenAI-compatible API | Depends on service | No | A user-run compatible service such as llama.cpp or Ollama |
| Online OpenAI-compatible API | Usually | Yes | A user-selected HTTPS LLM service |
| Dedicated MT / LLM APIs | Usually | Yes | Baidu, Tencent Cloud, Alibaba Cloud, Youdao, Volcengine, iFlytek, Huawei Cloud, DeepSeek, Qwen, Zhipu, and others |
| Custom HTTP JSON API | Depends on service | Depends on endpoint | User-defined safe request templates, authentication headers, and nested response paths |
| Tencent-compatible interface | Yes | Yes | Legacy configuration compatibility only |

- Offline mode runs only on a loopback address; server, mod, and modpack text is not sent to the project.
- With a remote API, visible text allowed for translation is sent to the user-configured service. The project does not hold API keys.
- API keys are stored only in the current game instance's configuration file. Remote endpoints must use HTTPS.
- Chat content, other interfaces, and player-initiated outgoing translation can be disabled separately. Outgoing translation is off by default.
- Cache keys use SHA-256; original text is not written to the cache file in plaintext.
- Blocked keywords keep matching text on the local computer; it is never sent to a translation service.

See [online API configuration](ONLINE_APIS.md) for built-in services and custom requests, and the
[installation and usage guide](USER_GUIDE.md) for other settings, model downloads, and troubleshooting.

## Current validation status

This release contains 54 build targets: 52 previously verified targets and the two new Minecraft 26.4.1 Forge and NeoForge targets. The all-version Fabric JAR contains 53 exact implementations; Loader selection tests passed for existing Fabric 26.x and historical versions.
Minecraft 26.4 for Fabric, Forge 67.0.0, and NeoForge 26.4.0.2-beta passed the existing CI core, website, three-loader build, and prepare-release validation for 52 targets.
The new Minecraft 26.4.1 targets (Fabric, Forge 68.0.2, and NeoForge 26.4.1.5-beta) are included in 1.4.1-beta3. Their build and prepare-release validation for 54 targets will be confirmed by this release workflow, with that CI run as the authority; results from 26.4 or beta2 are not carried over.
In-game manual regression remains tracked per version in the compatibility matrix. NeoForge 1.20.1 has also completed a real client launch and mod initialization.

“Builds successfully” does not mean “completed an in-server manual regression.” Build, launch, and manual
validation levels are recorded separately in the [compatibility matrix](COMPATIBILITY.md).

## Documentation

| Document | Contents |
| --- | --- |
| [Installation and usage guide](USER_GUIDE.md) | Installation, first-run setup, offline models, API configuration, and troubleshooting |
| [Compatibility matrix](COMPATIBILITY.md) | Actual validation level for each Minecraft and loader target |
| [Building guide](BUILDING.md) | Development environment, Gradle tasks, and release JAR validation |
| [Online API configuration](ONLINE_APIS.md) | Built-in services, custom HTTP JSON, timeouts, retries, and security constraints |
| [Architecture](ARCHITECTURE.md) | Shared core, platform adapters, translation flow, and caching |
| [Third-party offline services](THIRD_PARTY_OFFLINE.md) | Connecting a local translation service run by the user |
| [Changelog](../../CHANGELOG.md) | Stable and test release changes |
| [Multilingual documentation index](../README.md) | Simplified Chinese, Traditional Chinese, and English documentation |

## Community, authorship, and license

- QQ community group: `1054795488`
- Afdian: [Support “我小张7272635”](https://afdian.com/a/XiaoZhangGG)
- Original author: [Bilibili creator “我小张7272635”](https://space.bilibili.com/3546631091783712)
- License: [MIT License](../../LICENSE)

Sponsorship is entirely optional. The project will remain charity-driven, open source, and free to download.
Please retain the original author attribution and MIT License copyright notice when redistributing,
republishing, or adapting this project.
