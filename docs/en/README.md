<div align="center">

[![Before and after pressing F8: harbour lamps light up one by one while the quest board, chat, scoreboard and name tag change from Chinese to English](../readme/hero-en.webp)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

# MC Auto Translation Tool

**Full-interface translation for Minecraft: Java Edition**<br>
Chat, quest books, item descriptions, signs and mod menus in a language you can read.<br>
It runs on your computer only; the server needs nothing.

[![Build status](https://img.shields.io/github/actions/workflow/status/TWJohnJohn20116/mc-auto-translation-tool/build.yml?branch=main&label=build&style=for-the-badge&labelColor=2a1e18)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml) [![Latest release](https://img.shields.io/github/v/release/TWJohnJohn20116/mc-auto-translation-tool?include_prereleases&label=release&style=for-the-badge&labelColor=2a1e18&color=ffc65c)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![Downloads](https://img.shields.io/github/downloads/TWJohnJohn20116/mc-auto-translation-tool/total?label=downloads&style=for-the-badge&labelColor=2a1e18&color=38a9a3)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![MIT License](https://img.shields.io/badge/license-MIT-d9604f?style=for-the-badge&labelColor=2a1e18)](../../LICENSE)

[![Get the mod](../readme/button-get-en.svg)](#download) [![Install in 3 steps](../readme/button-install-en.svg)](#install) [![Try F8](../readme/button-try-en.svg)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

[![简体中文](../readme/lang-zh-cn-off.svg)](../Zh-cn/README.md) [![繁體中文](../readme/lang-zh-tw-off.svg)](../Zh-tw/README.md) [![English (current language)](../readme/lang-en-on.svg)](README.md)

<sub>Illustration. Choose “Try F8” to switch translation on and off yourself on the website.</sub>

</div>

## What it does

<table>
<tr>
<td width="33%" align="center" valign="top">

![Speech bubbles](../readme/icon-speech.svg)

**Translates the text you see**

Chat, quest books, recipes, mod menus, scoreboards, Tab, titles, boss bars, item names and lore, books, signs and holograms

</td>
<td width="33%" align="center" valign="top">

![Computer screen](../readme/icon-screen.svg)

**Client only**

Servers install nothing and receive no extra mod packets

</td>
<td width="33%" align="center" valign="top">

![Lantern](../readme/icon-lamp.svg)

**Works offline**

Uses a local model by default. No API key, and translation happens on your computer

</td>
</tr>
<tr>
<td width="33%" align="center" valign="top">

![Stack of books](../readme/icon-books.svg)

**Online services too**

Baidu, Tencent Cloud, DeepL, DeepSeek, Gemini, Claude and more, plus OpenAI-compatible and custom HTTP JSON APIs

</td>
<td width="33%" align="center" valign="top">

![Shield](../readme/icon-shield.svg)

**Names and addresses stay put**

Player names stay local by default; server addresses, links, numbers and formatting codes are never touched

</td>
<td width="33%" align="center" valign="top">

![Chest](../readme/icon-chest.svg)

**Remembers its work**

Repeated text is translated once and cached on your computer, saving time and API costs

</td>
</tr>
</table>

Translation runs in the background. While it is unfinished, or if a service fails, the game keeps showing the original text and never freezes the screen.

<details>
<summary><b>More you can adjust</b></summary>

<br>

- **Blocked keywords:** any passage containing one stays as it is and never reaches a translation service.
- **Per-surface switches:** enter names such as `chat`, `titles` or `sign` to turn off just that kind of text.
- **Display:** show the translation alone or alongside the original, and choose its color.
- **Outgoing translation:** translate your own chat before it is sent. Off by default; commands are never translated.
- **Player-name translation:** off by default, available if you want it.

</details>

## Download

![A shopkeeper behind the storehouse counter asks: which version?](../readme/download-en.webp)

Find your Minecraft version, then your loader. **You only need one file.**

| Minecraft | Java | ![Fabric](../readme/loader-fabric.svg)<br>Fabric | ![Forge](../readme/loader-forge.svg)<br>Forge | ![NeoForge](../readme/loader-neoforge.svg)<br>NeoForge |
| :--- | :---: | :---: | :---: | :---: |
| **26.4–26.4.1** | 25 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-neoforge.jar) |
| **26.3** | 25 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-neoforge.jar) |
| **26.2** | 25 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-neoforge.jar) |
| **26.1–26.1.2** | 25 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-neoforge.jar) |
| **1.21.9–1.21.11** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-neoforge.jar) |
| **1.21.6–1.21.8** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-neoforge.jar) |
| **1.21.3–1.21.5** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21.2** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21–1.21.1** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.1-neoforge.jar) |
| **1.20.6** | 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.6-neoforge.jar) |
| **1.20.4** | 17 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.4-neoforge.jar) |
| **1.20.1** | 17 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-forge.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-neoforge.jar) |
| **1.19.2** | 17 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.19.2-forge.jar) | — |
| **1.18.2** | 17 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.18.2-forge.jar) | — |
| **1.16.5** | 8 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.16.5-forge.jar) | — |
| Every other version in 1.13–1.20.5 | 8 / 17 / 21 | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | — |
| **1.12.2** | 8 | — | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.12.2-forge.jar) | — |
| **1.8.9** | 8 | — | [Download](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.8.9-forge.jar) | — |

“—” means there is no file for that combination. Do not use a JAR made for another loader or version.

> [!IMPORTANT]
> **On Fabric, check two things first:**
>
> 1. You need Fabric Loader **0.19.3 or newer**, or **0.20.1 or newer** for Minecraft 26.4 and 26.4.1. The mod will not load on an older Loader.
> 2. Install the **Fabric API** build for your game version as well.
>
> Forge and NeoForge need no other mods.

> [!NOTE]
> These links point to **v1.4.1-beta4 (pre-release)**. See [Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) for other versions, the [release notes](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta4) for changes, and [SHA256SUMS.txt](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/SHA256SUMS.txt) for checksums.

<details>
<summary><b>Why Fabric uses the same file for every version</b></summary>

<br>

This JAR contains **53 exact-version implementations**: 1.13, 1.13.1, 1.13.2; 1.14–1.14.4, 1.15–1.15.2; 1.16–1.16.5; 1.17, 1.17.1, 1.18, 1.18.1, 1.18.2; 1.19–1.19.4; 1.20–1.20.6; 1.21–1.21.11; 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1. A game version outside that list has no implementation to load. Fabric Loader picks the matching one at startup.

- 1.14–1.14.2 has only a bootstrap implementation without the full settings screen. Use 1.14.3 or newer if you can.
- Fabric / Ornithe for 1.3.1–1.12.2 is not part of this release. You can build 41 of those versions from source; see the [building guide](BUILDING.md).

</details>

<details>
<summary><b>Why Forge and NeoForge have so many files</b></summary>

<br>

Unlike Fabric, these loaders cannot hold several implementations in one JAR and pick the right one. Adjacent versions share a file only when their compiled contents are identical. Each file declares only the versions it really supports, and the loader rejects any other version at startup.

- **Forge** has 13 files. There is none for 1.21.2.
- **NeoForge** has 11 files covering 22 versions. There is none for 1.20.2, 1.20.3 or 1.20.5.

This release packages **54 build artifacts** into **25 directly installable JARs**. The [installation and usage guide](USER_GUIDE.md) lists the loader version for each file.

</details>

## Install

<table>
<tr>
<td width="33%" align="center" valign="top">

![A chest holding a block marked with the character 文](../readme/step-1.webp)

**1. Put it in your `mods` folder**

Delete every older `MCAutoTranslationTool-*` first. No unzipping, no renaming

</td>
<td width="33%" align="center" valign="top">

![A large key marked U](../readme/step-2.webp)

**2. Press <kbd>U</kbd> in game**

Pick your language, then save and apply. After that, <kbd>F8</kbd> turns translation on and off

</td>
<td width="33%" align="center" valign="top">

![A glowing progress grid, almost full](../readme/step-3.webp)

**3. Let the model download**

The first run downloads about 502 MB in the background. Keep playing; you will see the original text until it is ready

</td>
</tr>
</table>

| Key | Action |
| :---: | --- |
| <kbd>F8</kbd> | Turn translation on or off |
| <kbd>U</kbd> | Open translation settings |

You can change both keys in the game's key-binding settings (on Fabric 1.13–1.13.2, edit `settings-key` and `toggle-key` in `config/universal-translator.properties`). The “Translation settings” button at the top right of the title screen opens the same page, and so does the mods list if you have Mod Menu.

## Privacy

![A welcome message is split up: the player name and server address stay as they are, only the remaining words are translated, and the pieces are joined again](../readme/privacy-en.webp)

Text is split on your computer first. Player names and server addresses stay where they are, and only the remaining words are translated. Whether those words leave your computer depends on the method you choose:

| Method | Text leaves your computer | API key | Notes |
| --- | :---: | :---: | --- |
| **Offline model: Lite** | No | No | The default; the model is about 491 MB |
| **Offline model: Quality** | No | No | Better results; about 1.1 GB, with 4 GB of free memory recommended |
| **A service you run yourself** | No | Depends on the service | LibreTranslate, llama.cpp, Ollama and others on your own computer |
| **Online machine translation** | Yes | Usually | Baidu, Tencent Cloud, Alibaba Cloud, Youdao, Volcengine, iFlytek, Huawei Cloud, DeepL and others |
| **Online language models** | Yes | Usually | DeepSeek, Qwen, Volcengine Ark, Zhipu, Gemini, Claude, Azure OpenAI and others |
| **Custom HTTP JSON** | Depends on the address | Depends on the service | You define the request body, headers and response path |

- The project never receives your game text and does not hold your keys. API keys are stored only in the current game instance's configuration file.
- Remote services must use HTTPS.
- Cache files use SHA-256 keys and never contain the original text.

See [online API configuration](ONLINE_APIS.md) to set up a service.

## Troubleshooting

<details>
<summary><b>Nothing is being translated</b></summary>

<br>

Press <kbd>F8</kbd> to make sure translation is on, then press <kbd>U</kbd> and open “Translation diagnostics” to see whether the model has finished downloading. An interrupted download resumes next time. A sentence you see for the first time appears in the original language until its translation is ready.

</details>

<details>
<summary><b>The game will not start after an update</b></summary>

<br>

The usual cause is having both the old and new files in `mods`. Delete every `MCAutoTranslationTool-*` file and put back the one JAR that matches your game version and loader. On Fabric, check the Loader version too.

</details>

<details>
<summary><b>Some text stays untranslated</b></summary>

<br>

Text drawn as an image, and mod screens that bypass the game's own font renderer, cannot be captured at the moment. If you find a screen we missed, tell us in the QQ group `1054795488` with your Minecraft version, loader version and where the screen is. Check that any log you share contains no API keys or private chat.

</details>

<details>
<summary><b>Has my version been tested in game?</b></summary>

<br>

Every file passed the automated build and release checks, but **a successful build is not the same as a full in-game test**. The [compatibility matrix](COMPATIBILITY.md) records how far each version has been tested.

</details>

## Documentation

| What you need | Start here |
| --- | --- |
| Installation, settings, offline models and troubleshooting | [Installation and usage guide](USER_GUIDE.md) |
| Connecting an online translation service | [Online API configuration](ONLINE_APIS.md) |
| Test progress for a specific version | [Compatibility matrix](COMPATIBILITY.md) |
| Sources and licenses of the offline engine and models | [Third-party offline components](THIRD_PARTY_OFFLINE.md) |
| How it works inside | [Architecture](ARCHITECTURE.md) |
| Building from source | [Building guide](BUILDING.md) |
| Changes in each version | [Changelog](../../CHANGELOG.md) |
| Reporting a security problem | [Security policy](../../SECURITY.md) |
| Documentation in another language | [Multilingual documentation index](../README.md) |

## Credits and license

- **Original author**: [我小张7272635](https://space.bilibili.com/3546631091783712) (Bilibili)
- **Current maintainer**: [瓜瓜 (Guagua)](https://space.bilibili.com/3546554256328745) (Bilibili)
- **QQ group**: `1054795488`
- **Support the original author**: [Afdian](https://afdian.com/a/XiaoZhangGG), entirely optional

小张 (Xiao Zhang) has transferred the mod's permissions to 瓜瓜 (Guagua) and no longer handles day-to-day maintenance.

The project is open source under the [MIT License](../../LICENSE) and will stay free. When redistributing, republishing or adapting it, please keep the original author attribution and the license notice.

<sub>Not affiliated with Mojang Studios or Microsoft. Minecraft is a trademark of Mojang Studios. The Fabric, Forge and NeoForge logos belong to their projects.</sub>
