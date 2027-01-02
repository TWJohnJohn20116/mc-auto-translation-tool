# 平台、核心與測試慣例

本文件是 [`AGENTS.md`](../../AGENTS.md) 的細則延伸，與主檔同等效力；與主檔衝突時以主檔為準。碰平台共用層、Fabric／Forge／NeoForge、translator-core、設定、測試或 JAR 回歸比對時先讀本檔。

## 其他專案慣例

- 版本號來源是 `gradle.properties` 的 `mod_version`；發布目錄為 `downloads/<mod_version>`。
- **共用的 jar 內容**：平台的 `jar { from(LICENSE); from(THIRD_PARTY_OFFLINE) }` 由
  `gradle/jar-contents.gradle` 提供，用 `apply from: rootProject.file("gradle/jar-contents.gradle")`
  掛入，不要在 `build.gradle` 各貼一份。bundle 專案要換 licence 檔名時，在 `apply` **之前**設
  `ext.jarLicenseName`（現有三個值：預設 `LICENSE_universal_translator`、`..._bundle`、
  `..._26_x_bundle`）。要再加一個附件檔時只改那一個檔案。`platforms/forge/legacy/1.8.9`、
  `1.12.2` 是獨立 Gradle 建置、路徑是相對字串，不套用這個腳本。
- **Fabric 版本模組沒有自己的 `build.gradle`**：92 份版本級建置檔（`platforms/fabric/*/versions/<版本>/` 與
  `platforms/fabric/26.x/26.*/`）已收斂成樹級腳本（`platforms/fabric/<樹>/version.gradle`、
  1.12.2–1.21 共用 `platforms/fabric/shared/client/version-remapped.gradle`）。
  `settings.gradle` 的 `fabricVersionBuildScript` 依專案目錄決定套哪一份，並以相對路徑設 `buildFileName`；
  座標由 `gradle.ext.fabricVersionCoordinate` 用專案名＋慣例鍵從 `gradle.properties` 讀出
  （`minecraft_<底線化版本>_version`、`yarn_..._mappings`、`loader_..._version`、`fabric_api_..._version`；1.12.2 起以
  Mojang 名稱編譯，沒有 yarn 鍵，1.12.2–1.15.2 也不用 Fabric API），
  唯一的例外鍵（1.20.1）集中在 `fabricIrregularCoordinates`。新增版本只改 `platformProjects`、
  `gradle.properties` 的鍵與 bundle 的 `supportedVersions`，**不要**再新增 `versions/<版本>/build.gradle`。
- **Fabric 的 `fabric.mod.json` 每棵樹只有一份模板**（1.12.2 以上共用 `platforms/fabric/shared/client` 的那一份）：`platforms/fabric/<樹>/shared/common/src/main/resources/
  fabric.mod.json`，由該樹的 `shared.gradle` 在建置期 `expand` 出版本專屬值（1.21 樹展開 `version`、
  `fabricMinecraftVersion`、`fabricLoaderVersion`；1.0-1.8 與 1.8-1.12 樹展開 `version`、`minecraftVersion`、
  `loaderVersion`）。**不要**在 `platforms/fabric/*/versions/<版本>/src/main/resources/` 再放一份——2026-11-14
  之前那裡有 53 份只差版本號的副本（1.0-1.8 26 份、1.8-1.12 15 份、1.21 12 份），`version` 還寫成 `${version}`。
  `build.gradle` 的 `versionOwnedModMetadata` 會擋下這類檔案重新加回來。
- **四份 Config 的共用層是 `ConfigSnapshot`＋`ConfigStore`**：欄位、預設值、驗證、版本遷移、序列化、草稿映射與 provider 建立只寫在 `ConfigSnapshot`，檔案載入、隔離、原子寫入、並行鎖與磁碟快取只寫在 `ConfigStore`；四個平台 Config（Fabric legacy／modern、Forge、Legacy）只保留 hotkey 安裝、快取策略、救援 ladder 與 `File`／`Path` 接線。平臺間既有的隔離命名、HUD 整數越界處理與快取差異以 `ConfigStore.Quarantine`／`BoundedIntPolicy`／`cacheDiskCopy` 明確表示，不要在各平臺重寫解析或序列化邏輯。
- **設定檔裡的秘密由 `ConfigSecrets` 加解密**：只在 `ConfigStore` 的載入與寫入處理，記憶體裡一律是明文。
  哪些鍵算秘密由 `ConfigSecrets.isSecretKey` 依鍵名判斷（`-api-key`、`-secret`、`-access-key`、`-auth-token`
  等結尾），新服務照這個命名就會涵蓋；不照命名時要改規則，`CoreSelfTest.recognisesEveryCredentialSetting`
  會擋下漏網的鍵。寫給別人看的文字（日誌、診斷包、服務回傳的錯誤訊息）都要經過 `SecretValues.hide`。
  測試用系統屬性 `universaltranslator.secretDirectory` 把主密鑰放到暫存目錄。
- **`translator-core` 的共用常量**：`LogMessages`（跨平台日誌字串）、`UiTextKeys`（共用語言鍵，
  含 `onOff(boolean)`）、`UiLimits`（畫面與輸入上限）、`TargetLanguage.AUTO` 與 `isAuto(String)`
  （來源語言的偵測哨兵值）、`provider/LoopbackContext`（loopback llama.cpp 的 context 視窗）。
  要寫重複的字面量或數值之前先找這幾個類；它們以 `srcDir` 掛進每個平台，不需要新增依賴。
- **內容面開關（`disabled-kinds`）的唯一判定點是 `config.allows(TextKind)`**：`TranslationKindPolicy`
  （`translator-core`；`groups()` 七組 chat／scoreboard／player-list／titles／items／world／misc，
  `entries()` 28 個名稱，`MAX_ENTRIES` 32、`MAX_CONFIG_LENGTH` 512）負責解析玩家輸入，四個 config
  （fabric modern／legacy、`ForgeConfig`、`LegacyConfig`）寫同一個鍵並在 `allows(...)` 收窄；runtime 只呼叫
  `config.allows(kind)`，不要在 runtime 再判斷一次。兩個粗開關（`translate-chat`／`translate-other`）優先：
  清單只能把面關掉，不能把粗開關關掉的面打開。認不得的名稱直接忽略（`Parsed.unknown()`），不要因此報錯或
  讓整份設定失效。新增 `TextKind` 時要同時更新 `TranslationKindPolicy` 的分組與
  `CoreSelfTest.narrowsSurfacesWithExplicitExclusions`。
- **自繪設定介面的共用核心是 `translator-core` 的 `core.ui`**：`UiPanel` 負責版面、點擊、捲動、下拉選單與
  鍵盤焦點，`SettingsPages` 定義每個分頁有哪些列並對應到 `SettingsDraft`，配色只寫在 `UiTheme`／`UiAccent`
  （狀態文字傳 `UiTone`，不要傳色碼）。平台只提供
  `UiCanvas`（填矩形、畫文字、畫服務標誌）、`UiMetrics`（量字寬）、文字框與執行環境動作；目前只有 1.12.2 以上
  （`SelfDrawnScreen`，三個載入器共用）接上，其餘版本仍用按鈕畫面。新增或調整設定項時，兩邊都要改，直到按鈕畫面移除為止。
  畫面、HUD 膠囊與入口都在 `platforms/shared/client/common`，各世代只在 `api/<版本範圍>` 留 `GameScreen`、`GamePainter`、
  `DrawnButton`、`TextBox`、`GameTextures`、`GameGui` 這類薄接口；畫面本體不得直接呼叫只存在於某一版或某個載入器的方法。
  滑鼠左鍵由 `GameInput` 跟 `InputConstants.MOUSE_BUTTON_LEFT` 比對：26.3 起它是 `1`，寫死 `0` 會讓所有點擊失效，而
  自測只測共用層，抓不到這種錯。
  分頁可用 `UiPageLayout` 自訂排版（`GeneralPageLayout`、`ScopesPageLayout`、`HudPageLayout`），但設定仍要是 `UiRow`，鍵盤、朗讀與
  未儲存計數才會一致；`fits` 回傳 false 時退回一般列表。`UiShapes.roundFill` 的矩形互相重疊，只能用不透明色，
  不要改回細橫條：1.21.6 起用取整後的外框決定疊放順序，不足一個介面像素的橫條會被畫到底層。
  可點區域一律在繪製時登記，不要另外算一份座標；行為改動要補 `UiPanelSelfTest`。
  範圍分頁的八張圖卡只是 `translate-chat`／`translate-other`／`translate-vanilla` 與 `disabled-kinds` 的另一種
  呈現，對應規則集中在 `ScopeCards`：不要新增設定鍵，個別內容面只有在玩家點該圖卡時才能移除。
  `GeneralPageLayout` 的預覽排法要跟 `RenderTranslationSession.formatOutput` 一致。
  HUD 狀態膠囊（目前只有 1.12.2 以上）分三層：`HudStatus` 決定說什麼與停留多久，`HudCapsule` 負責畫，
  遊戲與設定頁預覽（全畫面與原尺寸近看，都以玩家視窗的座標繪製）共用同一份，`HudCapsulePainter` 只接 Minecraft。其他版本仍是方塊。
  `HudIndicatorVisibility.WHILE_HOLDING` 需要平台註冊按鍵，還沒有按鍵的平台不得提供這個選項。半透明底色用
  `UiCanvas.softFill`，不要用會重疊的 `roundFill`。在 `UiCanvas.view` 內縮小繪製時，圖形會細於一個介面像素，
  疊在其他圖形上之前要先呼叫 `UiCanvas.layer()`，否則 1.21.6 起會把它排到底層。
  快取分頁（`CachePage`）的資料來自 `StoredTranslations`：`TranslationNotebook` 只在記憶體記住原文，任何原文都不得寫進
  快取檔案。玩家改過的譯文存成 `TranslationStore.records()`，以目標語言加原文的摘要為名，查詢時先於快取，也不受
  筆數上限淘汰；新增會查快取的路徑時，要一併查 `TranslationNotebook.edited`。
  自繪設定頁不再提供 `HudIndicatorContent` 的語言與提供者、`HudIndicatorVisibility.WHEN_DISABLED`，但設定檔與
  其他版本仍會用到：依最接近的選項顯示，玩家沒有改動時不得改寫原值。
  引擎分頁由 `EnginePage` 負責，各服務的欄位只宣告在 `ServiceField`：新增服務或設定鍵時改這張表，不要在畫面
  另外列欄位；`ProviderSelfTest` 會比對它與 `OnlineProviderConfig.create` 是否一致。金鑰欄位一律用
  `Kind.SECRET`，已儲存的內容不得傳給畫面。
  玩家自己新增的服務由 `CustomService` 定義鍵名（`custom-service-<編號>-*`），所有值清空就等於刪除；它們不在
  `TranslationProviderCatalog` 的清單裡，判斷時用 `CustomService.isId`。服務標誌必須是該公司的真實圖檔
  （64×64 PNG，檔名是服務 id 或介面名稱），放在 `platforms/shared/client/common` 的 `textures/gui/services/`，來源寫進 `notice.txt`；
  不要自己畫替代圖。離線模型的狀態、下載與刪除只走 `OfflineModelFiles`，模型路徑一律用
  `OfflineModel.file(...)`，不要自行拼接。
- **檔案鎖不要蓋到檔案內容**：Windows 的鎖是強制的，連同一個程式用另一個 channel 寫入也會被擋；CI 只跑 Linux，
  看不出來。`VerifiedDownloader` 因此只鎖 `CLAIM_POSITION` 那一個位元組，由 `CoreSelfTest` 檢查。
- **遊戲畫面需要保留原文時覆寫 `keepsOriginalText`**：1.12.2 以上的語言畫面用它排除翻譯，不要另外加 mixin。
- **Fabric 與 26.x 新增模組自己的畫面時要實作 `TranslatorSubScreen`**：共用層的 `isTranslatorScreen` 靠它排除翻譯，
  漏掉的畫面會把自己的標籤與玩家輸入的內容送去翻譯；設定與診斷畫面由共用層直接指名，不必實作。
- **`TargetLanguage.displayName()` 保持各語言的自稱**（简体中文／繁體中文／日本語）：`TranslationPrompt`
  用它組提示詞，`CoreSelfTest` 也把它當契約測，不要改成語言鍵。
- **改到非 PR 路徑的程式碼要手動觸發 `legacy-targets.yml` 驗證**：`platforms/forge/shared/legacy-common`
  （Forge 1.8.9）、`platforms/fabric/1.0-1.12` 與 `platforms/fabric/shared/*-legacy*`（Fabric 1.0–1.12.1）、`platforms/forge/legacy/1.12.2`，
  以及 `platforms/shared/client` 裡只屬於 1.12.2–1.15.2 的目錄
  只在 `legacy-targets.yml` 編譯，PR 的 `主要建置` 完全看不到它們。改到那些層之後要跑
  `gh workflow run legacy-targets.yml --ref <branch>` 並確認 24 個目標全綠，否則會等到每週排程
  才發現紅燈（2026-10-22 就差點把未編譯過的 `legacy-common` 改動合進 `main`）。
- **`mixin` 套件只能放 mixin**：設定檔 `package` 底下的類別全歸 Mixin 管，一般類別放進去可以編譯，但被注入的
  程式第一次引用就拋出 `IllegalClassLoadError`（Fabric 的 HUD 指示器輔助類別就因此讓 26.x 一進世界就崩潰）。
  輔助類別放在上一層套件，類別與被呼叫的成員都要是 `public`，因為注入的程式會併進 Minecraft 的類別。
  `validateMixinConfigs` 會擋下沒有 `@Mixin` 的檔案。
- **1.12.2 以上的 mixin 注入點要存在於該版本遊戲**：這些來源多半沒有 refmap（Fabric 1.12.2 至 1.21 由 Loom 在重新映射時直接改寫；只有 Forge 1.16.5–1.20.1 與 NeoForge 1.20.1 產生 refmap），編譯器不看 `@Inject(method = "...")`
  的字串，目標消失時建置照樣全綠，要等遊戲載入那個類別才崩潰（26.4 的告示牌畫面就讓三個載入器進任何
  世界都崩潰）。`gradle/mixin-target-verify.gradle` 的 `verifyMixinTargets` 會讀 JAR 內的 mixin，比對注入點
  與 `@Shadow` 成員是否宣告在目標類別本身；標了 `require = 0` 的只警告。
  版本間改名的方法寫成 `method = {"舊名", "新名"}`，只要有一個存在就算通過。新增遊戲版本時先看這項結果，
  不要用 `require = 0` 蓋掉失敗。Fabric 的 CI 只建合併檔，成員版本自己的 `build` 檢查不會執行，
  所以由 `platforms/fabric/{1.8-1.12,1.13,1.14-1.15,1.16,1.17-1.18,1.19,1.20,1.21,26.x}/bundle/build.gradle` 明確依賴。
- **1.12.2 以上三個載入器共用同一份原始碼**：畫面、執行環境、HUD 與 mixin 都在 `platforms/shared/client`，
  Fabric、Forge、NeoForge 各自只有入口類別與 metadata。目錄名稱就是掛載規則（`api/1.20-1.21.5`、`api/26.4`，由
  `platforms/shared/client/layers.gradle` 解讀；Forge 與 NeoForge 的 `shared/entrypoints`、mixin 設定，以及 Fabric `client` 的 `keys/`、`events/`、`own-assets/`、`mappings/`、`mixins/`、`outgoing-chat/`、`chat-image/` 也用同一條規則），不要另列一張表。
  只是改了名稱的類別或方法不要複製檔案：來源一律寫較新的 Mojang 名稱，舊名登記在 `names/<版本範圍>/{all,fabric,forge}.properties`，
  由 `names.gradle` 在編譯前換名（1.20 以上沒有對照表，直接編譯原始檔）。方法名稱的對照會套用到整份來源，只有同名且意義相同時才能加；
  引號內的 mixin 方法名稱不會被換，仍寫成 `method = {"舊名", "新名"}`。
  Mojang 從 1.14.4 才公布名稱；更早的版本由 `platforms/fabric/shared/client/mappings/<版本範圍>/names.tiny`
  提供，只列共用程式用到的類別與成員，左欄是該版本載入器的中介名稱（1.13、1.13.1 為 Calamus，1.13.2 為
  Legacy Fabric，1.14 起為 Fabric）。共用層在 1.14.3 以前用到新的遊戲成員時要補進這些檔案，漏掉會編譯失敗。
- **1.12.2 是最舊的共用版本，兩個載入器共用一份名稱表**：`platforms/shared/client/names/1.12.2/names.tiny` 三欄依序是混淆名、
  SRG 名與來源用的名稱；Fabric 直接套用，Forge 轉成 ForgeGradle 讀的 CSV。成員若宣告在介面上（`execute`、`handle`），介面也要列一行，
  否則改名時會被介面的名稱蓋掉。1.13 才有的類別（`InputConstants`、`GuiEventListener`、`Window` 等）由 `api/1.12.2` 自備，
  語言檔由 `platforms/shared/lang/lang-files.gradle` 從 JSON 產生，不要再手寫 `.lang`。
- **Forge 1.12.2 沒有 mixin**：共用的 mixin 在那裡對應到 `platforms/forge/legacy/1.12.2` 的 `GameTransformer`（插入位置）與
  `GameHooks`（呼叫共用程式）。新增或改動 1.12.2 適用的 mixin 時兩邊都要改；`verifyHooks` 會用該版本遊戲檢查每個插入位置，
  找不到就讓建置失敗。
  1.13–1.16.x 以 Java 8 編譯，共用層與涵蓋它的 `api/` 不得使用 Java 9 以後的語法或 API。
  共用來源不得引用任何載入器的類別；需要載入器做的事由入口呼叫 `GameClient`，不要在共用層判斷載入器。
  套件名稱仍是 `org.universaltranslator.fabric`，因為舊版 Fabric 也用同名套件共用 `platforms/fabric/shared`。
  同一版本掛載的層之間不得有同名檔案。新增版本時先試既有範圍，只有部分檔案不合時拆開範圍，不要整份複製。
  `validateDualLayerApiParity` 會擋下重複、缺少與只有一份的檔案（應移到 `common`），並逐一比對相鄰世代副本的成員；
  刻意不同的成員要連同原因登記在那裡。對遊戲類別的 mixin 不寫 `remap = false`：Fabric 1.16 至 1.21 靠 Loom 改寫名稱，Forge 1.16.5–1.20.1 與 NeoForge 1.20.1 靠 refmap，寫了就會在正式遊戲找不到目標；只有目標是載入器自己的類別（`LoaderHudMixin`）才寫。
  涵蓋 Forge 1.16.5–1.20.1 的檔案若用 `method = {…}` 列出多個版本的名稱，該版本沒有的那個**只能寫名稱，不能帶描述子**：帶描述子時 mixin 的註解處理器會直接編譯失敗，只有名稱則只是警告。
- **1.16 以上的注入點也要在載入器修補過的類別成立**：Forge 與 NeoForge 會改寫原版方法，例如 Forge 26.x 的
  `extractRenderState` 會提早返回，掛在 `TAIL` 的注入在那裡永遠不會執行。需要「方法結束時」用 `RETURN`；
  Forge 1.16.5–1.20.1 與 NeoForge 1.20.1–1.20.4 甚至以自己的 `ForgeIngameGui`／`ForgeGui`／`ExtendedGui` 取代整個 `Gui.render`，掛在那裡的注入
  不會執行，HUD 膠囊改由 `HudEvents` 監聽載入器的 HUD 事件繪製，標題與動作列由 `LoaderHudMixin` 標記。
  `verifyMixinTargets` 只確認方法存在，看不出這種差異。
- **NeoForge 1.20.1 直接使用 Forge 1.20.1 的入口**：它仍是 `net.minecraftforge` 的 API 與混淆名稱，不能套用
  `platforms/neoforge/shared.gradle`，所以 `platforms/neoforge/1.20.1/build.gradle` 自己掛載
  `platforms/forge/shared/entrypoints` 與 `platforms/shared/client`，mixin 設定也放在自己的 `src/main/resources`。改動
  Forge 1.20.1 的入口或 mixin 清單時，兩邊要一起改；其他 NeoForge 版本只從 Forge 樹取 `pack.mcmeta`。
- **測試裡的「伺服器執行緒 + 客戶端斷言」有兩個時序陷阱**，2026-10-22 各踩一次：
  1. `AtomicReference.set(...)` 必須在寫出回應**之前**。客戶端一收到回應就解除阻塞並斷言，
     之後才設的值會是 `null`（`ProviderSelfTest.serveProbeRequest`，#141）。
  2. 兩個執行緒同時送文本時，**哪一行對應哪個呼叫者不確定**。服務端若回固定字串，就不能斷言
     `first.get() == "你好"`，要斷言「兩個翻譯都出現」＋「請求只合併一次」
     （`batchesNearbyTextsIntoOneRequest`、`describesTheJsonBatchProtocolInEveryQualityMode`，#150）。
- **`ProviderSelfTest` 的斷言輔助只有單參數版本**：`assertTrue(boolean)`、`assertEquals(Object, Object)`、
  `assertFalse(boolean)`。寫 `assertTrue(cond, message)` 會編譯失敗（#150）。
- `website/` 用 pnpm 11（CI 以 `corepack enable` 讀 `package.json` 的 `packageManager` 決定版本）。
  **pnpm 11 不再讀 `package.json` 的 `pnpm` 欄位**：`overrides`、`allowBuilds` 這類設定要放
  `website/pnpm-workspace.yaml`，放進 `package.json` 只會被靜默忽略（僅吐一行 WARN）。
  2026-10-06 就因此白做了一次無效的 `overrides`。要重新產生 lockfile 時用專案指定的版本，
  不要用系統上剛好裝的那個（版本不同會產生大量無關的 lockfile 變動）。

- **不要用整顆 JAR 的位元組比對當唯一回歸判準**：ForgeGradle 產生的 `main.refmap.json` 每次建置的
  key 順序都不同（HashMap 迭代序），長度、行數、內容都一樣，位元組卻不同。比對 CI 產物時要逐 entry
  比對，並把 `main.refmap.json` 當成集合比較，否則會得到假的「有變更」。
  （2026-10-21：`forge-1.16.5` 在一次沒有任何相關改動的執行裡「變成不同」，實際 196 個 entry 完全相同，
  只有 refmap 的 key 排序換了。）
