# 專案架構設計全景手冊 (Project Architecture Guide)

本文件完整說明 `mc-auto-translation-tool`（MC 自動翻譯工具）的架構設計理念、分層結構、多模組目錄規劃、跨版本代碼共用機制與打包體系。

> 概念層的短版說明（為什麼不需要伺服器、資料流程、多版本邊界、捕獲策略、安全邊界）見
> [简体中文](../Zh-cn/ARCHITECTURE.md)／[English](../en/ARCHITECTURE.md)；本文件是它們的完整補充。

---

## 1. 核心設計理念與架構分層

本專案支援 **Minecraft 1.3.1 至 26.4.1（跨度超過 14 年、涵蓋 50+ 個 Minecraft 版本）**，並支援 **Fabric、Forge、NeoForge** 三大載入器與 **4 種 Java Runtime（Java 8, 17, 21, 25）**。

為了避免在 60+ 個版本間複製貼上重複代碼，專案採用**五層架構**：

```mermaid
flowchart TD
    subgraph Layer1 [第 1 層：核心引擎層]
        Core["translator-core (Java 8)<br/>- 離線/線上翻譯引擎 (Google/DeepL/OpenAI/自訂)<br/>- 字典與詞庫解析 (JSON/Properties/Glowstone)<br/>- 雙向快取與執行緒池<br/>- 100% 無 Minecraft 依賴"]
    end

    subgraph Layer2 [第 2 層：跨版本共用層 Shared Layers]
        SharedFabLegacy["platforms/fabric/legacy/shared<br/>(1.14 ~ 1.20.6 共用 UI / 渲染 / 網路)"]
        SharedFabModern["platforms/fabric/1.21/shared<br/>(1.21.x 現代 Text / GUI 渲染)"]
        Shared26["platforms/shared/26.x<br/>(Fabric / Forge / NeoForge 26.x 共用畫面、HUD 與 mixin)"]
        SharedForge["platforms/forge/shared & forge/1.21/shared<br/>(Forge 現代事件總線與 Mixin 鉤子)"]
    end

    subgraph Layer3 [第 3 層：版本轉接層 Version Adapters]
        V_FabOrnithe["Fabric 1.3.1 ~ 1.13.2<br/>(Ornithe Calamus / Feather / LegacyFabric)"]
        V_FabModern["Fabric 1.14 ~ 26.4.1<br/>(官方 Loom, Yarn 映射)"]
        V_ForgeLegacy["Legacy Forge 1.8.9 / 1.12.2<br/>(ForgeGradle 2, 專屬專案)"]
        V_ForgeModern["Modern Forge 1.16.5 ~ 26.4.1<br/>(ForgeGradle 5 / NeoDev)"]
        V_NeoForge["NeoForge 1.20.1 ~ 26.4.1<br/>(ModDev Gradle)"]
    end

    subgraph Layer4 [第 4 層：打包聚合層 Bundle Layer]
        SubBundle["次級 Bundle (例: fabric-1.21.x, fabric-1.20.x)<br/>內部巢狀打包各版本 JAR (META-INF/jars)"]
        AllBundle["超級聚合 Bundle<br/>MCAutoTranslationTool-&lt;mod_version&gt;-fabric-all.jar (53 版本合一)"]
    end

    subgraph Layer5 [第 5 層：建置與自動化工具 Scripts]
        Scripts["scripts/<br/>- build_all.ps1 (全平台並行構建)<br/>- build_single.ps1 (單版本秒級除錯)<br/>- prepare_release_assets.py (資產打包與校驗)"]
    end

    Core --> Layer2
    Layer2 --> Layer3
    Layer3 --> SubBundle
    SubBundle --> AllBundle
    Scripts -.-> Layer1
    Scripts -.-> Layer3
    Scripts -.-> Layer4
```

---

## 2. 目錄全景速查表

| 目錄路徑 | 模組定位 | 支援 Minecraft 版本 | Mod Loader | 目標 Java | 構建工具 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `translator-core/` | 翻譯核心引擎 | 全版本通用 | 無（純 Java） | **Java 8** | Gradle (java-library) |
| `platforms/forge/legacy/1.8.9/` | 舊版 Forge | 1.8.9 | Forge | **Java 8** | Gradle 4.9 (FG 2.1) |
| `platforms/forge/legacy/1.12.2/` | 舊版 Forge | 1.12.2 | Forge | **Java 8** | Gradle 4.9 (FG 2.3) |
| `platforms/fabric/1.0-1.8/` | 古早 Fabric | 1.3.1 ~ 1.8.8 (26 個版本) | Ornithe Fabric | **Java 8** | Loom Ornithe |
| `platforms/fabric/1.8-1.12/` | 中期 Fabric | 1.8.9 ~ 1.12.2 (15 個版本) | Ornithe Fabric | **Java 8** | Loom Ornithe |
| `platforms/fabric/1.13/` | 扁平化轉折 | 1.13, 1.13.1, 1.13.2 | Ornithe / LegacyFabric | **Java 8** | Loom Ornithe |
| `platforms/fabric/1.14-1.15/` | 官方早期 Loom | 1.14.0 ~ 1.15.2 (8 個版本) | Fabric Loom | **Java 8** | Fabric Loom 1.17 |
| `platforms/fabric/1.16/versions/`（1.16–1.16.5 共 6 個）| 1.16 家族 | 1.16 ~ 1.16.5 (6 個版本) | Fabric Loom | **Java 8** | Fabric Loom 1.17 |
| `platforms/fabric/1.17-1.18/`| 現代轉折版 | 1.17.0 ~ 1.18.2 (5 個版本) | Fabric Loom | **Java 17**| Fabric Loom 1.17 |
| `platforms/fabric/1.19/` | 1.19 家族 | 1.19.0 ~ 1.19.4 (5 個版本) | Fabric Loom | **Java 17**| Fabric Loom 1.17 |
| `platforms/fabric/1.20/` | 1.20 家族 | 1.20.0 ~ 1.20.6 (7 個版本) | Fabric Loom | **Java 17/21**| Fabric Loom 1.17 |
| `platforms/fabric/1.21/` | 當前主流 | 1.21.0 ~ 1.21.11 (12 個版本)| Fabric Loom | **Java 21**| Fabric Loom 1.17 |
| `platforms/fabric/26.x/` | 已納入本版（26.1–26.4.1） | 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 | Fabric Loom | **Java 25**| Fabric Loom 1.17（26.4、26.4.1 各自使用 Loom 1.19.7） |
| `platforms/forge/modern/` | 現代過渡 Forge | 1.16.5, 1.18.2, 1.19.2, 1.20.1 | Forge | **Java 8/17** | ForgeGradle 5.1 |
| `platforms/forge/1.21/` | 現代 Forge 1.21 | 1.21.0 ~ 1.21.11 | Forge | **Java 21**| ForgeGradle 6 / NeoDev |
| `platforms/forge/26.x/` | 已納入本版（26.1–26.4.1） | 26.1 ~ 26.4.1 | Forge | **Java 25**| ForgeGradle / NeoDev |
| `platforms/neoforge/` | NeoForge 獨立系列 | 1.20.1, 1.20.x, 1.21.x, 26.x | NeoForge | **Java 17/21/25**| ModDev Gradle |

> 本文件只做速查：每個 bundle 的版本數以 `docs/Zh-cn/BUILDING.md` 對應章節為權威（該檔逐 bundle 說明，
> 新增版本時只改那裡），目錄路徑與目錄內容以 `settings.gradle` 的 `projectDir` 及實際目錄為權威；
> 共用層的掛載關係以各層的 `*.gradle`（例如 `platforms/fabric/legacy/shared.gradle`）為權威。
> 本文件只在整批增減時跟著動。

---

## 3. 常見架構疑問解答 (FAQ)

### Q1: 為什麼 `platforms/forge/legacy/` 與 `platforms/fabric/legacy/` 都要各自獨立成層？
* **`platforms/forge/legacy/`（Forge 1.8.9 與 1.12.2）**：
  Minecraft 1.8.9 與 1.12.2 的 Forge 官方外掛（ForgeGradle 2.x）是 2016 年前後的古老產物，**強制依賴 Gradle 4.x 且與 Gradle 8.x 完全不相容**。因此它們不能作為根專案的 subproject，而是分別放在 `platforms/forge/legacy/1.8.9/` 與 `platforms/forge/legacy/1.12.2/`，各自自立一個 Gradle 專案（擁有自己的 `gradlew` 與 `build.gradle`，不在根專案的 `settings.gradle` 裡）。根目錄本身**沒有** `legacy/` 這個目錄。
* **`platforms/fabric/legacy/`**：
  這裡只放 `shared/`（`shared.gradle`）跨版本 API 轉接層，本身沒有任何版本專案。1.16.5、1.19.2、1.20.1 的專案目錄分別在 `platforms/fabric/1.16/versions/1.16.5`、`platforms/fabric/1.19/versions/1.19.2`、`platforms/fabric/1.20/versions/1.20.1`（見 `settings.gradle` 的 `projectDir`），它們依然受根專案的 Gradle 8.14 統一管理。

---

### Q2: 60+ 個版本的代碼是如何共用的？改一行代碼需要改 60 個地方嗎？
**完全不需要！** 專案採用了 **Gradle sourceSets 階層疊加** 機制：
1. **純邏輯層**：全部寫在 `translator-core/`。翻譯演算法、字串過濾、正則匹配改動時，**全平台 60+ 版本自動同步生效**。
2. **UI 與渲染層**：
   - `platforms/fabric/legacy/shared/` 只是這一層的根目錄：`common/`（共用資源與工具）、`family/1.16.5-1.19.2/`（1.16.2–1.19.2 共用的那一份）、`rendered/1.16.5/`（1.16.2–1.18.2 的渲染入口）、`screen-base/{1.16.0-1.16.4,1.16.5,1.17,1.17.1-1.18.1,1.18.2}/`、`screens/1.16-1.18/`；1.19.2 以後的分支與 `chat-hud/` 不在這一層（分別在 `platforms/fabric/1.19/shared/` 與 `platforms/fabric/1.20/shared/`），`rendered/1.19.2-plus` 只是掛載旗標、程式碼在 `platforms/fabric/shared/rendered-common/`。實際掛載關係以 `platforms/fabric/legacy/shared.gradle` 的 `sourceLayers` 為權威。
   - 子專案（例如 `platforms/fabric/1.20/versions/1.20.4`）內部只有 `fabric.mod.json` 與版本相依性宣告，其 Java 代碼是在編譯時直接掛載共用目錄的 sourceSet。
3. **Forge 共用層**：
   - `platforms/forge/shared/` 封裝了現代 Forge 的 Client Mod 事件與 Mixin 進入點，1.16.5 至 1.20.1 共用同一套客戶端代碼。
4. **26.x 三載入器共用層**：
   - Minecraft 26.x 在三個載入器上都使用 Mojang 名稱，所以畫面、執行環境、HUD 與 mixin 只有 `platforms/shared/26.x/` 一份；Fabric、Forge、NeoForge 各自只留入口類別與 metadata。
   - `common/` 是所有版本相同的部分；`api/<版本範圍>/` 只放少數直接接觸遊戲 API 的薄類別，掛載關係以 `platforms/shared/26.x/sources.gradle` 的 `sourceLayers` 為權威。`validateDualLayerApiParity` 會擋下重複、缺少與內容不同步的檔案。
5. **NeoForge 座標層**：
   - `platforms/neoforge/<版本>/build.gradle` 只有座標（Minecraft 版本、NeoForge 版本、Java release、entrypoint 層、metadata 層、要重用的 Forge 共用層）；
     所有 `sourceSets`、資源與編譯設定都在 `platforms/neoforge/shared.gradle`。
   - 只有 NeoForge 真正獨有的東西留在 `platforms/neoforge/shared/`：`entrypoints/<layer>/` 的兩個 `@Mod`／client 類別，
     以及 `metadata/<layer>/` 的 `universal-translator.neoforge.mixins.json`。
   - 其餘（common API、版本 family、語言檔、`pack.mcmeta`）直接指向對應的 `platforms/forge/` 目錄，不保留副本。
   - `./gradlew validateNeoForgeModuleCoordinates` 會驗證每個座標都解析得到目錄，且宣告的 Forge 層清單（含共用層與版本 override 的順序）與 Forge 樹自己的版本對應表一致。

---

### Q3: `fabric-all.jar` 是怎麼組裝的？
Fabric Loader 原生支援 `META-INF/jars/` 巢狀 JAR 解壓機制：
1. 每個微版本（如 1.21.4）編譯出對應的 `universal-translator-1.21.4.jar`。
2. `bundle` 專案將所有微版本的 JAR 裝入自身 `META-INF/jars/`，並於 `fabric.mod.json` 聲明：
   ```json
   "jars": [
       { "file": "META-INF/jars/universal-translator-1.21.jar" },
       { "file": "META-INF/jars/universal-translator-1.21.1.jar" },
       ...
   ]
   ```
3. 最終透過 `scripts/prepare_release_assets.py`，將所有 Fabric 家族（1.13 至 26.4.1 共 53 個版本的子模組）聚合為單一 `MCAutoTranslationTool-<mod_version>-fabric-all.jar`。玩家只要下載這一個 JAR，不論玩 1.14、1.16、1.20、1.21 或 26.4，Fabric Loader 就會自動精確加載對應的位元碼。前提是該實例的 **Fabric Loader ≥ 0.19.3**——bundle 的 `fabric.mod.json` 就是這樣宣告 `fabricloader` 下限，低於此版本的 Loader 會在載入階段擋下整個模組。

---

## 4. 日常開發工作流程

* **全平台編譯**：
  ```powershell
  .\scripts\build_all.ps1
  ```
  自動利用 8 Worker + Build 快取 + 4 個 JDK 階段進行平行編譯。

* **單版本靶向除錯（推薦日常使用）**：
  ```powershell
  .\scripts\build_single.ps1 fabric-1.21.4
  # 或
  .\scripts\build_single.ps1 forge-1.20.1
  ```
  自動偵測對應 JDK，利用常駐 Daemon 在 **8 秒內** 完成單一版本打包。
