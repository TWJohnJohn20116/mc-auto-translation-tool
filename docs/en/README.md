![MC Auto Translation Tool: a pixel cube with multilingual speech bubbles](../readme-hero.svg)

<h1 align="center">MC Auto Translation Tool</h1>
<p align="center"><strong>Every in-game word, in the language you know best.</strong><br>Public-benefit · Open source · Client-side · Full-interface translation for Minecraft: Java Edition</p>

<p align="center">
  <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml"><img src="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml/badge.svg" alt="Build"></a>
  <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases"><img src="https://img.shields.io/github/v/release/TWJohnJohn20116/mc-auto-translation-tool?include_prereleases&amp;label=release&amp;style=flat-square&amp;color=14b8a6" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/license-MIT-22c55e?style=flat-square" alt="MIT License">
  <img src="https://img.shields.io/badge/Minecraft-Java-0ea5e9?style=flat-square" alt="Minecraft Java">
</p>

[简体中文](../Zh-cn/README.md) · [繁體中文](../Zh-tw/README.md) · [English](README.md) · [Repository home](../../README.md)

**MC Auto Translation Tool** is a public-benefit, open-source, client-only full-interface translation mod for Minecraft: Java Edition. Servers do not need to install it and receive no extra mod packets. From chat and quest books to mod menus, item descriptions, and signs, the text players see can be read in a language they know.

> **Maintenance note:** Project permissions for the mod have been transferred to 瓜瓜 (Guagua). 小张 (Xiao Zhang), the original author, no longer handles day-to-day maintenance; links for the original author and current maintainer are at the end of this page.

[⬇️ Browse Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) · [📖 Install and use](USER_GUIDE.md) · [🧭 Compatibility matrix](COMPATIBILITY.md) · [📝 Changelog](../../CHANGELOG.md)

> [!NOTE]
> The download links on this page point to **v1.4.1-beta3 (pre-release)**. See [GitHub Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) for the latest version and publication date, and use only the JAR that matches your Minecraft version and mod loader.

## Why use it

| | Feature | What it gives you |
| :---: | --- | --- |
| 🌐 | **Full-interface translation** | Covers chat, quest and recipe screens, mod menus, scoreboards, Tab, titles, boss bars, containers, item names and lore, books, signs, holograms, and more. |
| 🖥️ | **Client-only** | Minecraft servers do not need the mod and receive no extra mod packets. |
| 📴 | **Local offline mode** | The recommended built-in offline mode needs no API key. The first run downloads the platform engine and selected model; the model and translations stay on your computer. |
| 🔌 | **Multiple providers** | Built-in machine-translation and LLM services, plus LibreTranslate, OpenAI-compatible, and custom HTTP JSON APIs. |
| ⚡ | **Smooth and resilient** | Translation runs in the background; unfinished requests and service failures keep the original text without blocking rendering. |
| 🛡️ | **Privacy protection** | Player names are separated locally by default and can be translated only when you explicitly enable it. Server addresses, URLs, numbers, and formatting codes always remain unchanged. |
| 🚫 | **Blocked keywords** | Add your own skip-translation keywords; a matching passage stays unchanged and never reaches the offline model or an online API. |
| 🎚️ | **Per-surface switches** | Narrow “Chat” and “Other UI” down to individual surfaces; naming `chat`, `titles`, or `sign` turns that surface off on its own. |
| ♻️ | **Local cache** | Coalesces identical requests and caches translations to reduce repeated latency and remote-service costs. |
| 💬 | **Optional outgoing translation** | Translate ordinary chat and send it in order; this is off by default and commands always remain unchanged. |

## Quick start

1. Check the **Minecraft version, mod loader, and Java version** of the instance.
2. Open [Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) and pick the matching JAR from [Downloads and version selection](#downloads-and-version-selection) below.
3. Remove every older `MCAutoTranslationTool-*` copy from that instance's `mods` folder (the wildcard covers all older releases, whatever their version number), then add exactly one JAR matching your Minecraft version and loader. Fabric also needs the matching Fabric API.
4. Launch the game. Press `F8` to toggle automatic translation and `U` to open settings. You can also use the “Translation settings” button at the top-right of the title screen, or open the same screen from the mods list when Mod Menu is installed.
5. On first use, choose **Offline** and **Translated only**. See the [installation and usage guide](USER_GUIDE.md) for the full walkthrough.

| Shortcut | Default key |
| --- | :---: |
| Turn automatic translation on or off | `F8` |
| Open translation settings | `U` |

> [!TIP]
> Fabric, Forge, and NeoForge all open graphical settings with `U`, where you can edit blocked keywords, player-name translation, and more.
>
> Fabric 1.0–1.13.2 has no key-binding API. If you build one of those early targets from source, set `settings-key` and `toggle-key` in the instance's `config/universal-translator.properties`, for example to `F7` and `J`.

## Downloads and version selection

Pick your loader first, then the JAR for your Minecraft version. This release packages **54 build artifacts** into **37 directly installable JARs**. These links are updated here whenever a new release is published.

The source tree also contains Ornithe and early Fabric targets that are not included in the current GitHub release; see the Fabric notes below.

| Loader | How to choose | Coverage |
| --- | --- | --- |
| **Fabric** | One all-version JAR | 53 exact-version implementations |
| **Forge** | Pick a family JAR by Minecraft version | 14 JARs, limited to the versions listed individually below |
| **NeoForge** | One separate JAR per Minecraft version | 22 versions, each with its own JAR |

### Fabric: one JAR for every listed version

This JAR embeds **53 exact-version implementations**: 1.13, 1.13.1, 1.13.2; 1.14–1.14.4, 1.15–1.15.2; 1.16–1.16.5; 1.17, 1.17.1, 1.18, 1.18.1, 1.18.2; 1.19–1.19.4; 1.20–1.20.6; 1.21–1.21.11; 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1. A game version outside that list has no implementation to select.

**[⬇️ Download the Fabric JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-fabric-all.jar)**

> [!IMPORTANT]
> **Fabric Loader 0.19.3 or newer is required.** The bundle's `fabric.mod.json` declares `fabricloader >= 0.19.3`. On an older Loader (for example Legacy Fabric 0.16.10 as commonly used on 1.13.2, or a launcher still pinned to 0.18.1 on 1.20.1 or 1.21.11), the whole mod fails to load with `requires fabric loader 0.19.3 or later`. Raise that instance's Loader to 0.19.3 or newer first.
>
> **The embedded members for Minecraft 26.4 and 26.4.1 require Fabric Loader 0.20.1 or newer**; the bundle-level 0.19.3 floor only covers the older members.

Java follows the game: 8, 17, 21, or 25. Minecraft 1.14–1.14.2 ships only a bootstrap implementation because Yarn cannot remap those versions; the full settings UI starts at 1.14.3.

Fabric / Ornithe for 1.3.1–1.12.2 is not shipped in this release: the 26 versions in 1.3.1–1.8.8 and the 15 versions in 1.8.9–1.12.2 can be built from source, while 1.0.0–1.2.5, 1.6.2, 1.7.3, 1.7.5, and 1.7.7 have no target project at all. Do not use `fabric-all` on a game version that is not listed as included.

### Forge: choose by Minecraft version

Forge shares a JAR only between adjacent versions with verified compatibility; it has no Fabric-style nested implementation selection. A family JAR declares a comma-separated union of exact version restrictions in `mods.toml` (for example `[1.21,1.21],[1.21.1,1.21.1],[1.21.3,1.21.3]`) and lists only the versions that actually have an implementation: **1.21.2 is not in that union, so Forge refuses to load the JAR with a dependency error** instead of loading it without an implementation. Only the versions listed individually below are supported.

| Minecraft | Java | Download |
| --- | ---: | :---: |
| 1.8.9 | 8 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.8.9-forge.jar) |
| 1.12.2 | 8 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.12.2-forge.jar) |
| 1.16.5 | 8 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.16.5-forge.jar) |
| 1.18.2 | 17 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.18.2-forge.jar) |
| 1.19.2 | 17 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.19.2-forge.jar) |
| 1.20.1 | 17 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-forge.jar) |
| 1.21、1.21.1、1.21.3–1.21.5 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-1.21.5-forge.jar) |
| 1.21.6–1.21.8 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-1.21.8-forge.jar) |
| 1.21.9–1.21.11 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-1.21.11-forge.jar) |
| 26.1–26.1.2 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-26.1.2-forge.jar) |
| 26.2 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-forge.jar) |
| 26.3 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-forge.jar) |
| 26.4 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-forge.jar) |
| 26.4.1 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-forge.jar) |

### NeoForge: one separate JAR per game version

NeoForge / FML **cannot** nest several implementations that share the same `modId` and enable only the one matching the current game, the way Fabric Loader does: duplicate mod IDs fail to load, and Jar-in-Jar is for embedding libraries. Java and API generations also differ — for example, 1.20.1 (Java 17, NeoForge 47) is incompatible with 1.21.1, 1.21.3, and 1.21.11 (Java 21, NeoForge 21.1, 21.3, and 21.11) — so this release provides a separate JAR for each Minecraft version: there are 22 NeoForge versions, each with its own JAR. Only the 22 versions in the table below are supported. 1.20.2 cannot resolve its coordinates, and 1.20.3 and 1.20.5 have no target; none of the three is available for download.

| Minecraft | NeoForge | Java | Download |
| --- | --- | ---: | :---: |
| 1.20.1 | 47.1.106–47.1.x | 17 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-neoforge.jar) |
| 1.20.4 | 20.4.251 | 17 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.4-neoforge.jar) |
| 1.20.6 | 20.6.139 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.6-neoforge.jar) |
| 1.21 | 21.0.167 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-neoforge.jar) |
| 1.21.1 | 21.1.248 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.1-neoforge.jar) |
| 1.21.2 | 21.2.1-beta | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.2-neoforge.jar) |
| 1.21.3 | 21.3.97 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.3-neoforge.jar) |
| 1.21.4 | 21.4.157 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.4-neoforge.jar) |
| 1.21.5 | 21.5.98 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.5-neoforge.jar) |
| 1.21.6 | 21.6.20-beta | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-neoforge.jar) |
| 1.21.7 | 21.7.25-beta | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.7-neoforge.jar) |
| 1.21.8 | 21.8.54 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.8-neoforge.jar) |
| 1.21.9 | 21.9.16-beta | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-neoforge.jar) |
| 1.21.10 | 21.10.64 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.10-neoforge.jar) |
| 1.21.11 | 21.11.45 | 21 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.11-neoforge.jar) |
| 26.1 | 26.1.0.19-beta | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-neoforge.jar) |
| 26.1.1 | 26.1.1.15-beta | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.1-neoforge.jar) |
| 26.1.2 | 26.1.2.95 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.2-neoforge.jar) |
| 26.2 | 26.2.0.59 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-neoforge.jar) |
| 26.3 | 26.3.0.115 | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-neoforge.jar) |
| 26.4 | 26.4.0.2-beta | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-neoforge.jar) |
| 26.4.1 | 26.4.1.5-beta | 25 | [⬇️ Download JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-neoforge.jar) |

> [!WARNING]
> **Do not mix loaders or use a JAR outside the range shown in its filename.** Adjacent Minecraft releases may change rendering APIs and Mixin targets. Release metadata includes only versions that completed validation.

[View this release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta3) · [View all releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) · [View actual validation coverage](COMPATIBILITY.md)

## Translation methods and privacy

| Method | API key required | Text leaves the computer | Best for |
| --- | :---: | :---: | --- |
| Offline Lite / Quality | No | No | Recommended; downloads the platform engine and selected model on first use |
| Local LibreTranslate | Depends on service | No | Users already running LibreTranslate locally |
| Remote LibreTranslate | Depends on service | Yes | A trusted HTTPS translation service |
| Local OpenAI-compatible API | Depends on service | No | A compatible service you run yourself, such as llama.cpp or Ollama |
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

Tencent Cloud credentials and other advanced options can still be set in the instance's `config/universal-translator.properties`. See [online API configuration](ONLINE_APIS.md) for built-in services and custom requests, and the [installation and usage guide](USER_GUIDE.md) for other settings, model downloads, and troubleshooting.

## Current validation status

This release contains 54 build targets packaged as **37 directly installable JARs**: the all-version Fabric JAR embeds **53 exact-version implementations**, Forge uses family JARs as listed above, and NeoForge ships one JAR per version. `v1.4.1-beta3` has been published as a pre-release; the [release-assets workflow](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/51958271531) succeeded and the [Release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta3) provides 38 assets.

Build, release validation, client launch, and in-game manual regression are recorded separately; **“it builds” does not mean “in-game manual regression is complete.”** NeoForge 1.20.1 currently has a recorded client launch and mod initialization; see the [compatibility matrix](COMPATIBILITY.md) for the validation level and progress of every version.

## Documentation

| What you need | Start here |
| --- | --- |
| Installation, first-run setup, offline models, and troubleshooting | [Installation and usage guide](USER_GUIDE.md) |
| Actual validation level for each Minecraft and loader target | [Compatibility matrix](COMPATIBILITY.md) |
| Development environment, Gradle tasks, and release JAR validation | [Building guide](BUILDING.md) |
| Built-in services, custom HTTP JSON, timeouts, retries, and security limits | [Online API configuration](ONLINE_APIS.md) |
| Shared core, platform adapters, translation flow, and caching | [Architecture](ARCHITECTURE.md) |
| Connecting a local translation service you run yourself | [Third-party offline services](THIRD_PARTY_OFFLINE.md) |
| Stable and test release changes | [Changelog](../../CHANGELOG.md) |
| Simplified Chinese, Traditional Chinese, and English documentation | [Multilingual documentation index](../README.md) |

## Community, authorship, and license

- **QQ community group:** `1054795488`
- **Afdian:** [Support “我小张7272635”](https://afdian.com/a/XiaoZhangGG)
- **Original author:** [Bilibili “我小张7272635”](https://space.bilibili.com/3546631091783712)
- **Current maintainer:** [Bilibili profile](https://space.bilibili.com/3546554256328745)
- **License:** [MIT License](../../LICENSE)

> Sponsorship is entirely optional. The project will remain public-benefit, open source, and free to download. When redistributing, republishing, or adapting it, please retain the original author attribution and the MIT License copyright notice.
