<div align="center">

[![按下 F8 前後的對比：港口的燈逐盞亮起，任務板、聊天、計分板和角色名牌從英文變成中文](../readme/hero-zh-tw.webp)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

# MC 自動翻譯工具

**Minecraft Java 版的全介面翻譯模組**<br>
聊天、任務書、物品說明、告示牌和模組選單，都換成你看得懂的文字。<br>
只裝在自己電腦上，伺服器不用動。

[![建置狀態](https://img.shields.io/github/actions/workflow/status/TWJohnJohn20116/mc-auto-translation-tool/build.yml?branch=main&label=build&style=for-the-badge&labelColor=2a1e18)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml) [![最新版本](https://img.shields.io/github/v/release/TWJohnJohn20116/mc-auto-translation-tool?include_prereleases&label=release&style=for-the-badge&labelColor=2a1e18&color=ffc65c)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![下載次數](https://img.shields.io/github/downloads/TWJohnJohn20116/mc-auto-translation-tool/total?label=downloads&style=for-the-badge&labelColor=2a1e18&color=38a9a3)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![MIT License](https://img.shields.io/badge/license-MIT-d9604f?style=for-the-badge&labelColor=2a1e18)](../../LICENSE)

[![選版本下載](../readme/button-get-zh-tw.svg)](#下載) [![三步裝好](../readme/button-install-zh-tw.svg)](#安裝) [![試按 F8](../readme/button-try-zh-tw.svg)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

[![简体中文](../readme/lang-zh-cn-off.svg)](../Zh-cn/README.md) [![繁體中文（目前語言）](../readme/lang-zh-tw-on.svg)](README.md) [![English](../readme/lang-en-off.svg)](../en/README.md)

<sub>畫面為示意。點「試按 F8」可以在官網親手開關翻譯。</sub>

</div>

## 它能做什麼

<table>
<tr>
<td width="33%" align="center" valign="top">

![對話氣泡](../readme/icon-speech.svg)

**看得見的字都能翻**

聊天、任務書、配方、模組選單、計分板、Tab、標題、Boss Bar、物品名稱與 Lore、書、告示牌、全息文字

</td>
<td width="33%" align="center" valign="top">

![電腦螢幕](../readme/icon-screen.svg)

**只裝用戶端**

伺服器不用安裝任何東西，也不會收到額外的模組資料封包

</td>
<td width="33%" align="center" valign="top">

![提燈](../readme/icon-lamp.svg)

**離線也能翻**

預設使用本機模型，不需要 API Key，翻譯在你的電腦上完成

</td>
</tr>
<tr>
<td width="33%" align="center" valign="top">

![一疊書](../readme/icon-books.svg)

**也能接線上服務**

百度、騰訊雲、DeepL、DeepSeek、Gemini、Claude 等，也支援 OpenAI 相容介面和自訂 HTTP JSON

</td>
<td width="33%" align="center" valign="top">

![盾牌](../readme/icon-shield.svg)

**名字和位址不外流**

玩家名稱預設留在本機，伺服器位址、網址、數字和格式碼始終不動

</td>
<td width="33%" align="center" valign="top">

![箱子](../readme/icon-chest.svg)

**翻過的會記住**

相同的文字只翻一次，譯文存在本機，省時間也省線上服務的費用

</td>
</tr>
</table>

翻譯在背景進行。還沒翻好，或是服務出錯時，遊戲會繼續顯示原文，不會卡住畫面。

<details>
<summary><b>還能怎麼調</b></summary>

<br>

- **屏蔽關鍵詞**：包含關鍵詞的整段文字保持原樣，不會交給任何翻譯服務。
- **停用內容面**：填 `chat`、`titles`、`sign` 等名稱，就能單獨關掉那一類文字。
- **顯示方式**：只看譯文，或是原文和譯文一起看；譯文顏色也可以換。
- **傳送翻譯**：把你要發的聊天先翻譯再送出。預設關閉，指令永遠不翻譯。
- **玩家名稱翻譯**：預設關閉，需要時可以自己打開。

</details>

## 下載

![倉庫櫃檯後的店員問：你玩哪一版？](../readme/download-zh-tw.webp)

找到你的 Minecraft 版本，再選你用的載入器，**只需要下載一個檔案**。

| Minecraft | Java | ![Fabric](../readme/loader-fabric.svg)<br>Fabric | ![Forge](../readme/loader-forge.svg)<br>Forge | ![NeoForge](../readme/loader-neoforge.svg)<br>NeoForge |
| :--- | :---: | :---: | :---: | :---: |
| **26.4–26.4.1** | 25 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-neoforge.jar) |
| **26.3** | 25 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-neoforge.jar) |
| **26.2** | 25 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-neoforge.jar) |
| **26.1–26.1.2** | 25 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-neoforge.jar) |
| **1.21.9–1.21.11** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-neoforge.jar) |
| **1.21.6–1.21.8** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-neoforge.jar) |
| **1.21.3–1.21.5** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21.2** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21–1.21.1** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.1-neoforge.jar) |
| **1.20.6** | 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.6-neoforge.jar) |
| **1.20.4** | 17 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.4-neoforge.jar) |
| **1.20.1** | 17 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-forge.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-neoforge.jar) |
| **1.19.2** | 17 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.19.2-forge.jar) | — |
| **1.18.2** | 17 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.18.2-forge.jar) | — |
| **1.16.5** | 8 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.16.5-forge.jar) | — |
| 1.13–1.20.5 的其他版本 | 8 / 17 / 21 | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | — |
| **1.12.2** | 8 | — | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.12.2-forge.jar) | — |
| **1.8.9** | 8 | — | [下載](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.8.9-forge.jar) | — |

「—」表示這一版沒有對應的檔案。載入器或版本對不上的 JAR 不能混用。

> [!IMPORTANT]
> **Fabric 玩家請先確認兩件事：**
>
> 1. Fabric Loader 要 **0.19.3 或更新**；Minecraft 26.4 與 26.4.1 要 **0.20.1 或更新**。版本太舊時，模組不會載入。
> 2. 另外安裝對應遊戲版本的 **Fabric API**。
>
> Forge 與 NeoForge 不需要另裝其他模組。

> [!NOTE]
> 上面的連結對應 **v1.4.1-beta4（測試版）**。其他版本見 [Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases)，本版的變更見[更新說明](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta4)，檔案校驗見 [SHA256SUMS.txt](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/SHA256SUMS.txt)。

<details>
<summary><b>Fabric 為什麼每個版本都是同一個檔案</b></summary>

<br>

這顆 JAR 內含 **53 個精確版本實作**，啟動時由 Fabric Loader 挑出對應的那一個。

涵蓋：1.13、1.13.1、1.13.2；1.14–1.14.4、1.15–1.15.2；1.16–1.16.5；1.17、1.17.1、1.18、1.18.1、1.18.2；1.19–1.19.4；1.20–1.20.6；1.21–1.21.11；26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1。清單以外的版本不會載入任何實作。

- 1.14–1.14.2 只有引導實作，沒有完整設定頁，建議改用 1.14.3 以上。
- 1.3.1–1.12.2 的 Fabric／Ornithe 沒有隨本版提供，其中 41 個版本可以自行從原始碼建置，見[建置指南](BUILDING.md)。

</details>

<details>
<summary><b>Forge 與 NeoForge 為什麼要分這麼多個</b></summary>

<br>

這兩個載入器不能像 Fabric 那樣，在一個 JAR 裡放多套實作再自動挑選。只有編譯內容完全相同的相鄰版本才會合成一顆，並且只宣告真正支援的版本，其他版本會在啟動時直接拒絕載入。

- **Forge** 共 13 顆，沒有 1.21.2。
- **NeoForge** 共 11 顆，涵蓋 22 個版本，沒有 1.20.2、1.20.3 與 1.20.5。

本次發佈把 **54 個建置產物**整理為 **25 個可直接安裝的 JAR**。每顆 JAR 對應的載入器版本列在[安裝與使用指南](USER_GUIDE.md)。

</details>

## 安裝

<table>
<tr>
<td width="33%" align="center" valign="top">

![箱子裡放著寫有「文」字的方塊](../readme/step-1.webp)

**1. 放進 `mods` 資料夾**

先刪掉所有舊的 `MCAutoTranslationTool-*`，再放新的。不用解壓縮，也不用改名

</td>
<td width="33%" align="center" valign="top">

![寫著 U 的大按鍵](../readme/step-2.webp)

**2. 進遊戲按 <kbd>U</kbd>**

選好你要的語言，儲存並套用。之後隨時按 <kbd>F8</kbd> 開關翻譯

</td>
<td width="33%" align="center" valign="top">

![快要填滿的發光進度格](../readme/step-3.webp)

**3. 等模型下載完**

第一次會在背景下載約 502 MB。照常玩就好，下載完之前先顯示原文

</td>
</tr>
</table>

| 按鍵 | 作用 |
| :---: | --- |
| <kbd>F8</kbd> | 開啟或關閉翻譯 |
| <kbd>U</kbd> | 開啟翻譯設定 |

兩個按鍵都能在遊戲的按鍵設定裡更改（Fabric 1.13–1.13.2 要改 `config/universal-translator.properties` 裡的 `settings-key` 與 `toggle-key`）。主畫面右上角的「翻譯設定」也能開啟同一頁；裝了 Mod Menu 的話，從模組清單也能進去。

## 隱私

![一句歡迎訊息被拆開：玩家名稱和伺服器位址原樣留下，只有其餘文字拿去翻譯，最後再拼回來](../readme/privacy-zh-tw.webp)

文字會先在你的電腦上拆開，玩家名稱和伺服器位址留在原地，剩下的句子才會拿去翻譯。要不要讓這些句子離開電腦，由你選的翻譯方式決定：

| 翻譯方式 | 文字會離開電腦嗎 | 要 API Key 嗎 | 說明 |
| --- | :---: | :---: | --- |
| **離線模型 Lite** | 不會 | 不用 | 預設選項，模型約 491 MB |
| **離線模型 Quality** | 不會 | 不用 | 品質更好，模型約 1.1 GB，建議有 4 GB 可用記憶體 |
| **自己執行的服務** | 不會 | 看服務設定 | 本機的 LibreTranslate、llama.cpp、Ollama 等 |
| **線上機器翻譯** | 會 | 通常要 | 百度、騰訊雲、阿里雲、有道、火山引擎、訊飛、華為雲、DeepL 等 |
| **線上大模型** | 會 | 通常要 | DeepSeek、通義千問、火山方舟、智譜、Gemini、Claude、Azure OpenAI 等 |
| **自訂 HTTP JSON** | 看你填的位址 | 看服務設定 | 自己設定請求內容、請求標頭和回應路徑 |

- 專案方不會收到你的遊戲文字，也不會代管金鑰。API Key 只存在目前遊戲實例的設定檔裡。
- 遠端服務必須使用 HTTPS。
- 快取檔案的鍵是 SHA-256，不會寫入原文。

各家服務的設定方法見[線上翻譯 API 設定](ONLINE_APIS.md)。

## 常見問題

<details>
<summary><b>文字一直沒有翻譯</b></summary>

<br>

先按 <kbd>F8</kbd> 確認翻譯已經開啟，再按 <kbd>U</kbd> 開啟「翻譯診斷」看模型是否下載完成。下載中斷也沒關係，下次會接著下載。第一次出現的句子會先顯示原文，翻好之後再換成譯文。

</details>

<details>
<summary><b>更新之後遊戲打不開</b></summary>

<br>

多半是 `mods` 裡同時留著新舊兩個檔案。刪掉所有 `MCAutoTranslationTool-*`，只放回一個和遊戲版本、載入器都相符的 JAR。Fabric 還要檢查 Loader 版本。

</details>

<details>
<summary><b>有些文字翻不了</b></summary>

<br>

做成圖片的文字，以及繞過遊戲原版字型自行繪製的模組介面，目前抓不到。遇到漏翻的介面，歡迎到 QQ 交流群 `1054795488` 告訴我們 Minecraft 版本、載入器版本和介面位置。附上日誌前，請先確認裡面沒有 API Key 或私人聊天。

</details>

<details>
<summary><b>我的版本實際測試過嗎</b></summary>

<br>

所有檔案都通過了自動建置與發佈檢查，但**能建置不等於已經在遊戲裡逐項測過**。每個版本測到哪一步，都如實寫在[相容性矩陣](COMPATIBILITY.md)裡。

</details>

## 文件

| 想做什麼 | 看這裡 |
| --- | --- |
| 安裝、設定、離線模型與排錯 | [安裝與使用指南](USER_GUIDE.md) |
| 接上線上翻譯服務 | [線上翻譯 API 設定](ONLINE_APIS.md) |
| 查某個版本的測試進度 | [相容性矩陣](COMPATIBILITY.md) |
| 了解離線引擎與模型的來源和授權 | [離線翻譯第三方元件](THIRD_PARTY_OFFLINE.md) |
| 了解內部怎麼運作 | [架構說明](ARCHITECTURE.md) |
| 從原始碼建置 | [建置指南](BUILDING.md) |
| 看每一版改了什麼 | [更新記錄](../../CHANGELOG.md) |
| 回報安全問題 | [安全政策](../../SECURITY.md) |
| 換一種語言看文件 | [多語言文件目錄](../README.md) |

## 作者與授權

- **原作者**：[我小张7272635](https://space.bilibili.com/3546631091783712)（B 站）
- **現維護者**：[瓜瓜](https://space.bilibili.com/3546554256328745)（B 站）
- **QQ 交流群**：`1054795488`
- **贊助原作者**：[愛發電](https://afdian.com/a/XiaoZhangGG)，完全自願

模組權限已由小張轉給瓜瓜，小張不再負責日常維護。

本專案以 [MIT License](../../LICENSE) 開源，會一直公益、免費。轉載、再發佈或改編時，請保留原作者署名與授權聲明。

<sub>本專案不隸屬於 Mojang Studios 或 Microsoft。Minecraft 是 Mojang Studios 的商標。Fabric、Forge、NeoForge 標誌歸各自專案所有。</sub>
