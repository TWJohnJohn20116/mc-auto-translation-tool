![MC Auto Translation Tool：像素方塊與多語言對話框](../readme-hero.svg)

<h1 align="center">MC 自動翻譯工具</h1>
<p align="center"><strong>讓每一句遊戲文字，都成為你熟悉的語言。</strong><br>公益 · 開源 · 純用戶端 · Minecraft Java 版全介面翻譯</p>

<p align="center">
  <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml"><img src="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml/badge.svg" alt="主要建置"></a>
  <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases"><img src="https://img.shields.io/github/v/release/TWJohnJohn20116/mc-auto-translation-tool?include_prereleases&amp;label=release&amp;style=flat-square&amp;color=14b8a6" alt="最新版本"></a>
  <img src="https://img.shields.io/badge/license-MIT-22c55e?style=flat-square" alt="MIT License">
  <img src="https://img.shields.io/badge/Minecraft-Java-0ea5e9?style=flat-square" alt="Minecraft Java">
</p>

[简体中文](../Zh-cn/README.md) · [繁體中文](README.md) · [English](../en/README.md) · [儲存庫首頁](../../README.md)

**MC Auto Translation Tool** 是一款公益、開源、純用戶端的 Minecraft Java 版全介面翻譯模組。伺服器無需安裝，也不會收到額外的模組資料封包；從聊天、任務書、模組選單到物品說明與告示牌，玩家看得見的文字，都可以用熟悉的語言閱讀。

> **維護說明：** 模組權限已轉給瓜瓜，原作者小張不再負責日常維護；原作者與現維護者資訊見文末。

[⬇️ 前往 Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) · [📖 安裝與使用](USER_GUIDE.md) · [🧭 相容性矩陣](COMPATIBILITY.md) · [📝 更新記錄](../../CHANGELOG.md)

> [!NOTE]
> 本頁下載連結對應 **v1.4.1-beta3（測試版）**。最新版本與發佈日期以 [GitHub Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) 為準；請只使用與你的 Minecraft 版本及模組載入器相符的 JAR。

## 為什麼使用它

| | 能力 | 你可以期待什麼 |
| :---: | --- | --- |
| 🌐 | **全介面翻譯** | 涵蓋聊天、任務／配方介面、模組選單、計分板、Tab、標題、Boss Bar、容器、物品名稱與 Lore、書、告示牌、全息文字等。 |
| 🖥️ | **純用戶端** | Minecraft 伺服器無需安裝模組，也不會收到額外的模組資料封包。 |
| 📴 | **本機離線** | 建議使用內建離線模式，不需要 API Key；首次使用會下載平台引擎與所選模型，模型與翻譯內容留在你的電腦上。 |
| 🔌 | **多種服務** | 內建多家機器翻譯與 LLM 服務，也支援 LibreTranslate、OpenAI 相容與自訂 HTTP JSON API。 |
| ⚡ | **流暢穩定** | 翻譯在背景執行；尚未完成或服務異常時繼續顯示原文，不阻塞渲染執行緒。 |
| 🛡️ | **隱私保護** | 玩家名稱預設在本機分離，也可主動開啟玩家名稱翻譯；伺服器位址、網址、數字與格式碼始終保持原樣。 |
| 🚫 | **屏蔽關鍵詞** | 自訂不翻譯關鍵詞；符合的整段文字保持原樣，不會進入離線模型或線上 API。 |
| 🎚️ | **停用內容面** | 在「聊天內容」與「其他介面」之下再按內容面細分；填 `chat`、`titles`、`sign` 等名稱即可單獨關閉該內容面。 |
| ♻️ | **本機快取** | 合併相同請求並快取譯文，降低重複翻譯的延遲與線上服務費用。 |
| 💬 | **可選傳送翻譯** | 可將一般聊天翻譯後依序傳送；此功能預設關閉，指令始終保持原樣。 |

## 快速開始

1. 確認實例使用的 **Minecraft 版本、模組載入器與 Java 版本**。
2. 開啟 [Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases)，依下方[下載與版本選擇](#下載與版本選擇)挑選對應的 JAR。
3. 從該實例的 `mods` 資料夾移除所有舊版 `MCAutoTranslationTool-*`（萬用字元涵蓋全部舊版，不分版本號），只放入一個與 Minecraft 版本及載入器完全相符的 JAR。Fabric 還需安裝對應版本的 Fabric API。
4. 啟動遊戲。按 `F8` 開關自動翻譯，按 `U` 開啟設定；也可以點主畫面右上角「翻譯設定」，或在已安裝 Mod Menu 時從模組清單進入同一設定頁。
5. 首次使用建議選擇 **「離線」** 與 **「僅譯文」**。完整步驟見[安裝與使用指南](USER_GUIDE.md)。

| 快捷操作 | 預設按鍵 |
| --- | :---: |
| 開啟／關閉自動翻譯 | `F8` |
| 開啟翻譯設定 | `U` |

> [!TIP]
> Fabric、Forge 與 NeoForge 都可以按 `U` 開啟圖形設定，直接編輯屏蔽詞、玩家名稱翻譯等選項。
>
> Fabric 1.0–1.13.2 沒有按鍵設定 API；若你自行從原始碼建置這些早期目標，可在遊戲實例的 `config/universal-translator.properties` 用 `settings-key`／`toggle-key` 改鍵，例如 `F7`、`J`。

## 下載與版本選擇

先確認載入器，再依 Minecraft 版本挑選 JAR。本次發佈把 **54 個建置產物**整理為 **37 個可直接安裝的 JAR**；發佈新版本時，這些連結會隨 README 一併更新。

原始碼中另有 Ornithe／早期 Fabric 目標，未打入目前 GitHub 發佈包，詳見下文 Fabric 說明。

| 載入器 | 怎麼選 | 覆蓋範圍 |
| --- | --- | --- |
| **Fabric** | 一顆全版本 JAR | 53 個精確版本實作 |
| **Forge** | 依 Minecraft 版本選族群 JAR | 14 顆，僅限下表逐項列出的版本 |
| **NeoForge** | 每個 Minecraft 版本一顆獨立 JAR | 共 22 個版本各一顆獨立 JAR |

### Fabric：一顆 JAR，涵蓋全版本

這顆 JAR 內含 **53 個精確版本實作**，涵蓋：1.13、1.13.1、1.13.2；1.14–1.14.4、1.15–1.15.2；1.16–1.16.5；1.17、1.17.1、1.18、1.18.1、1.18.2；1.19–1.19.4；1.20–1.20.6；1.21–1.21.11；26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1。清單以外的版本不會載入任何實作。

**[⬇️ 下載 Fabric 全版本 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-fabric-all.jar)**

> [!IMPORTANT]
> **Fabric Loader 下限為 0.19.3。** bundle 的 `fabric.mod.json` 宣告 `fabricloader >= 0.19.3`。Loader 低於 0.19.3 的實例（例如 1.13.2 常見的 Legacy Fabric 0.16.10，或仍停在 0.18.1 的 1.20.1／1.21.11 啟動器）會在載入階段回報 `requires fabric loader 0.19.3 or later`，整個模組不會載入，請先把該實例的 Loader 升到 0.19.3 以上。
>
> **Minecraft 26.4 與 26.4.1 的內嵌成員要求 Fabric Loader ≥ 0.20.1**；bundle 外層的 0.19.3 下限只涵蓋較舊成員。

Java 隨遊戲為 8、17、21 或 25。1.14–1.14.2 因 Yarn 無法 remap，僅提供引導實作；完整設定頁從 1.14.3 起。

1.3.1–1.12.2（Fabric / Ornithe）未隨本版提供：1.3.1–1.8.8 共 26 個版本、1.8.9–1.12.2 共 15 個版本可自原始碼建置；1.0.0–1.2.5、1.6.2、1.7.3、1.7.5、1.7.7 沒有目標目錄。請不要把 `fabric-all` 用在未列出的遊戲版本上。

### Forge：依 Minecraft 版本選擇

Forge 只在已驗證相容的相鄰版本間共用 JAR，沒有 Fabric 那種多實作巢狀選版。族群 JAR 的 `mods.toml` 以逗號分隔的精確 restriction 聯集宣告（例如 `[1.21,1.21],[1.21.1,1.21.1],[1.21.3,1.21.3]`），只列真正有實作的版本：**1.21.2 不在其中，Forge 會直接以相依錯誤拒絕載入**，而不是放行後才缺實作。只有下表逐項列出的版本才是實際支援範圍。

| Minecraft | Java | 下載 |
| --- | ---: | :---: |
| 1.8.9 | 8 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.8.9-forge.jar) |
| 1.12.2 | 8 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.12.2-forge.jar) |
| 1.16.5 | 8 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.16.5-forge.jar) |
| 1.18.2 | 17 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.18.2-forge.jar) |
| 1.19.2 | 17 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.19.2-forge.jar) |
| 1.20.1 | 17 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-forge.jar) |
| 1.21、1.21.1、1.21.3–1.21.5 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-1.21.5-forge.jar) |
| 1.21.6–1.21.8 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-1.21.8-forge.jar) |
| 1.21.9–1.21.11 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-1.21.11-forge.jar) |
| 26.1–26.1.2 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-26.1.2-forge.jar) |
| 26.2 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-forge.jar) |
| 26.3 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-forge.jar) |
| 26.4 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-forge.jar) |
| 26.4.1 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-forge.jar) |

### NeoForge：每個遊戲版本一顆獨立 JAR

NeoForge / FML **不能**像 Fabric Loader 那樣，在同一個 JAR 裡巢狀多套同 `modId` 實作再依遊戲版本只啟用一套：重複 `modId` 會無法載入，Jar-in-Jar 只用來嵌入相依函式庫。再加上 1.20.1（Java 17、NeoForge 47）與 1.21.1／1.21.3／1.21.11（Java 21、NeoForge 21.1／21.3／21.11）等版本的 API 並不相容，因此本版為每個 Minecraft 版本提供一顆獨立 JAR，NeoForge 共 22 個版本各一顆獨立 JAR。只有下表這 22 個版本受支援；1.20.2 的座標無法解析，1.20.3 與 1.20.5 沒有對應目標，三者均不提供下載。

| Minecraft | NeoForge | Java | 下載 |
| --- | --- | ---: | :---: |
| 1.20.1 | 47.1.106–47.1.x | 17 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.1-neoforge.jar) |
| 1.20.4 | 20.4.251 | 17 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.4-neoforge.jar) |
| 1.20.6 | 20.6.139 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.20.6-neoforge.jar) |
| 1.21 | 21.0.167 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21-neoforge.jar) |
| 1.21.1 | 21.1.248 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.1-neoforge.jar) |
| 1.21.2 | 21.2.1-beta | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.2-neoforge.jar) |
| 1.21.3 | 21.3.97 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.3-neoforge.jar) |
| 1.21.4 | 21.4.157 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.4-neoforge.jar) |
| 1.21.5 | 21.5.98 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.5-neoforge.jar) |
| 1.21.6 | 21.6.20-beta | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.6-neoforge.jar) |
| 1.21.7 | 21.7.25-beta | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.7-neoforge.jar) |
| 1.21.8 | 21.8.54 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.8-neoforge.jar) |
| 1.21.9 | 21.9.16-beta | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.9-neoforge.jar) |
| 1.21.10 | 21.10.64 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.10-neoforge.jar) |
| 1.21.11 | 21.11.45 | 21 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc1.21.11-neoforge.jar) |
| 26.1 | 26.1.0.19-beta | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1-neoforge.jar) |
| 26.1.1 | 26.1.1.15-beta | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.1-neoforge.jar) |
| 26.1.2 | 26.1.2.95 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.1.2-neoforge.jar) |
| 26.2 | 26.2.0.59 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.2-neoforge.jar) |
| 26.3 | 26.3.0.115 | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.3-neoforge.jar) |
| 26.4 | 26.4.0.2-beta | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4-neoforge.jar) |
| 26.4.1 | 26.4.1.5-beta | 25 | [⬇️ 下載 JAR](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta3/MCAutoTranslationTool-1.4.1-beta3-mc26.4.1-neoforge.jar) |

> [!WARNING]
> **不要跨載入器，也不要超出檔名標示的版本範圍混用 JAR。** 相鄰 Minecraft 版本的渲染 API 與 Mixin 目標可能不同；只有完成驗證的版本才會寫入發佈 metadata。

[查看本版 Release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta3) · [查看所有版本](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) · [查看實際驗證範圍](COMPATIBILITY.md)

## 翻譯方式與隱私

| 方式 | 需要 API Key | 文字是否離開本機 | 適合情境 |
| --- | :---: | :---: | --- |
| 離線 Lite / Quality | 否 | 否 | 建議；首次使用會下載平台引擎與所選模型 |
| 本機 LibreTranslate | 視服務設定 | 否 | 已在本機執行 LibreTranslate 的使用者 |
| 遠端 LibreTranslate | 視服務設定 | 是 | 使用可信任的 HTTPS 翻譯服務 |
| 本機 OpenAI 相容 API | 視服務設定 | 否 | 自行執行 llama.cpp、Ollama 等相容服務 |
| 線上 OpenAI 相容 API | 通常需要 | 是 | 使用者自行選擇的 HTTPS LLM 服務 |
| 專用機器翻譯／LLM API | 通常需要 | 是 | 百度、騰訊雲、阿里雲、有道、火山引擎、訊飛、華為雲、DeepSeek、通義千問、智譜等 |
| 自訂 HTTP JSON API | 視服務設定 | 視端點而定 | 自行設定安全請求範本、鑑權標頭及巢狀回應路徑 |
| 騰訊相容介面 | 是 | 是 | 僅用於相容舊設定 |

- 離線模式只在本機回環位址上執行；伺服器、模組與整合包文字不會傳送到專案方。
- 使用遠端 API 時，獲准翻譯的可見文字會傳送到使用者設定的服務；專案不會代管金鑰。
- API Key 只儲存在目前遊戲實例的設定檔中。遠端端點必須使用 HTTPS。
- 可以分別關閉聊天內容、其他介面與玩家主動傳送翻譯；傳送翻譯預設關閉。
- 快取鍵使用 SHA-256，原文不會以明文形式寫入快取檔案。
- 命中屏蔽關鍵詞的文字會留在本機，不會傳送到翻譯服務。

騰訊雲金鑰等進階選項仍可寫在遊戲實例的 `config/universal-translator.properties`。完整線上服務與自訂請求設定見[線上翻譯 API 設定](ONLINE_APIS.md)；其餘設定、模型下載說明與常見問題見[安裝與使用指南](USER_GUIDE.md)。

## 目前驗證狀態

本版包含 54 個建置目標，並整理為 **37 個可直接安裝的 JAR**：Fabric 全版本 JAR 內含 **53 個精確版本實作**，Forge 依上表提供族群 JAR，NeoForge 則逐版本提供。`v1.4.1-beta3` 已作為測試版發佈；[發佈下載資產工作流程](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/51958271531)成功，[Release](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta3)共提供 38 個資產。

建置、發佈驗證、實際啟動與伺服器內人工回歸會分別記錄；**「能夠建置」不等於「已完成遊戲內人工回歸」**。目前 NeoForge 1.20.1 已記錄實際用戶端啟動與模組初始化，其餘版本的驗證進度與層級以[相容性矩陣](COMPATIBILITY.md)為準。

## 文件

| 想了解什麼 | 推薦文件 |
| --- | --- |
| 安裝、首次設定、離線模型與常見問題 | [安裝與使用指南](USER_GUIDE.md) |
| 各 Minecraft／載入器目標的實際驗證層級 | [相容性矩陣](COMPATIBILITY.md) |
| 開發環境、Gradle 任務與發佈 JAR 驗證 | [建置指南](BUILDING.md) |
| 內建服務、自訂 HTTP JSON、逾時、重試與安全限制 | [線上翻譯 API 設定](ONLINE_APIS.md) |
| 共用核心、平台適配、翻譯與快取流程 | [架構說明](ARCHITECTURE.md) |
| 連接使用者自行執行的本機翻譯服務 | [第三方離線服務](THIRD_PARTY_OFFLINE.md) |
| 正式版與測試版變更 | [更新記錄](../../CHANGELOG.md) |
| 简体中文、繁體中文與 English 文件入口 | [多語言文件目錄](../README.md) |

## 交流、作者與授權

- **QQ 交流群**：`1054795488`
- **愛發電**：[支持「我小张7272635」](https://afdian.com/a/XiaoZhangGG)
- **原作者**：[Bilibili「我小张7272635」](https://space.bilibili.com/3546631091783712)
- **現維護者**：[Bilibili 主頁](https://space.bilibili.com/3546554256328745)
- **授權條款**：[MIT License](../../LICENSE)

> 贊助完全自願；本專案會繼續維持公益、開源與免費下載。轉載、再次發佈或改作時，請保留原作者署名與 MIT License 版權聲明。
