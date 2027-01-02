# 更新记录

## 待發布

- **修復 Forge 與 NeoForge 26.4.1 在 Modrinth App 無法啟動**：模組要求 Forge 68.0.2 與 NeoForge 26.4.1.5-beta 以上，但 Modrinth App 對 26.4.1 只能安裝到 68.0.0 與 26.4.1.3-beta，啟動時因此以「requires forge 68.0.2 or above」中止。現在改以 26.4.1 最早的 68.0.0 與 26.4.1.0-beta 編譯並作為最低需求，較新的版本照常可用。
- **所有 Minecraft 版本換上新的自繪介面，三個載入器行為一致**：這些版本原本仍是舊的按鈕畫面，Fabric、Forge 與 NeoForge 又各有一份畫面與翻譯程式，修正常只進到其中一份。現在 Fabric 1.3.1–26.4.1、Forge 1.8.9–26.4.1 與 NeoForge 1.20.1–26.4.1 的畫面、HUD 狀態、聊天與文字翻譯都來自 `platforms/shared/client`，每個載入器只剩入口與中繼資料。設定檔位置與設定鍵不變。1.12.1 以前（含 Forge 1.8.9）的遊戲內顯示與操作尚未驗證；Forge 1.8.9 與 1.12.2 的快捷鍵與設定檔沿用原本的內容。
- **Fabric 1.14–1.14.2 開始會翻譯，1.13–1.15.2 不再需要 Fabric API**：1.14、1.14.1 與 1.14.2 原本只放了沒有功能的佔位模組，裝了也不會翻譯，也打不開設定；現在與 1.14.3 以上相同。1.13.2 以前的快捷鍵改在遊戲的「控制」設定更換，不必再修改設定檔。
- **修復 Forge 1.16.5–1.20.1 與 NeoForge 1.20.1–1.20.4 看不到 HUD 狀態**：這兩個載入器在這些版本以自己的類別繪製 HUD，不會呼叫模組掛上的方法，翻譯指示器因此從未出現。現在改由載入器的 HUD 事件繪製，標題與動作列也依各自的翻譯範圍處理。遊戲內顯示尚未驗證。
- **Forge 與 NeoForge 1.21 的安裝檔分得更細**：新介面會用到 1.21.2、1.21.5、1.21.9 與 1.21.11 改動過的遊戲功能，跨過這些版本不能再共用同一個檔案；Forge 1.21 由 3 個變成 6 個，NeoForge 由 4 個變成 6 個。Fabric 仍是同一個檔案。
- **長訊息整則翻譯，不再被折行切成兩段**：聊天室原本逐行翻譯，一句話在視窗邊緣折行後會變成兩段互不相干的譯文；現在先翻完整則訊息，再由聊天室重新折行。
- **書本整頁翻譯**：成書原本也逐行翻譯，句子被切斷、譯文超出頁面，結尾還常留下幾個英文字；現在先翻完整頁，再依書頁寬度重新換行，顏色與連結保留。書頁放不下兩種語言，選擇同時顯示原文時也只顯示譯文。所有版本與三個載入器都適用，遊戲內尚未驗證。
- **寫書時輸入的內容不再送去翻譯**：書與羽毛筆的內文與書名原本沒有保護，輸入途中就會被翻成另一段文字；現在與告示牌、聊天輸入框一樣保留原文。
- **譯文保留原文各段的顏色、粗體與連結**：多種樣式的文字翻譯後不再整行套用第一段的樣式；名稱、數字與網址沿用原本的樣式，其餘文字按句子位置對應。
- **含數字或名稱的句子改為整句翻譯**：原本會在每個數字與名稱處切開，得到不成句的片段，「3 of 12」的「of」也不會翻譯。現在以同類的代號取代實際內容後送出整句，回來再換回；名稱、位址與數字仍不會送出。代號有缺漏時改回分段翻譯。
- **`DragonSlayer_99` 這類名稱與 `/spawn` 這類指令不再被拆開翻譯**。
- **建置時檢查 mixin 注入點**：新增 `verifyMixinTargets`，逐一確認 JAR 內每個注入點與 `@Shadow` 成員都存在於該版本遊戲，缺少時建置直接失敗，沒有 mixin 的 Forge 1.8.9 與 1.12.2 由 `verifyHooks` 以相同方式檢查；先前這類錯誤只會在遊戲內以崩潰出現。
- **設定介面改為完全自繪**：原本用原版按鈕，開關、多選一與子頁面長得一樣，選項也只能逐一輪替。現在左側是分頁、右側一列一項設定，開關用滑塊、少量選項直接攤開、其餘用下拉選單，底部顯示尚未儲存的變更數；翻譯診斷同步換成相同樣式。文字框沿用原版輸入核心，保留輸入法與剪貼簿。
- **「翻譯設定」入口移到語言畫面**：主畫面右上角不再顯示按鈕，改為語言畫面搜尋框右邊的對話圖示，滑鼠移上去會顯示名稱；在遊戲中也能從「選項 → 語言」開啟，按 `U` 的方式不變。
- **語言畫面保留原文**：語言清單原本也會被翻譯，例如越南語、馬來語都顯示成目標語言，外國玩家找不到自己的語言；現在整個語言畫面不翻譯，每種語言以自己的文字顯示。
- **指令建議不再被翻譯（1.13 以上）**：在聊天室或指令方塊輸入指令時，彈出的函式、方塊等名稱與語法提示原本會被翻譯，例如 `rapid0` 變成「快速 0」，無法辨認要選哪一個；現在保留原文。26.4／26.4.1 的輸入框在量測文字寬度時，也不再把輸入中的內容送去翻譯。
- **單一英文字母與羅馬數字不再送去翻譯**：指令方塊的「O」「X」按鈕原本會變成「哦？」這類文字；單獨一個英文字母是符號或按鍵，「鋒利 II」的「II」是等級，現在一律保留。
- **修復目標為繁體中文時，原本就是中文的文字被改寫**：為了把簡體轉成繁體，所有中文都會送給模型，遊戲內建的「控制台指令」因此變成「命令行指令」，背包、物品說明與選單都受影響，也與使用說明「既有中文不會進入模型請求」不符。現在簡體字直接在本機轉換，繁體文字完全不動；含假名的日文仍整句翻譯。「中英混合時只翻英文」對繁體中文也會生效。
- **遊戲本身的文字不再被翻譯**：遊戲語言與目標語言相同時，「TNT」、唱片曲名這類保留英文的原版文字維持原樣，創造模式背包不再出現沒見過的名稱。
- **主畫面的版本列與標語不再被翻譯**：左下角的「Minecraft 26.4.1 (Modded)」原本會變成「minecraft」與「(修改版)」，單獨的遊戲名稱與版本列現在一律保留。黃色標語是雙關語與典故，遊戲在任何語言都顯示英文，現在也改為保留原文。
- **修復啟動時可能漏讀磁碟快取**：快取檔讀完後到內容放進記憶體之間有極短的空檔，其他執行緒剛好在這時查詢會以為快取是空的，寫回時可能遺失既有譯文；現在兩者同時完成。
- **修復關閉遊戲時可能遺失最後幾筆譯文**：關閉前的存檔若碰上另一次寫檔還沒結束，會直接交給它處理，但它可能因為剛寫過而不再補寫；現在會等它寫完再存一次。
- **常規與範圍分頁重新設計**：常規分頁新增即時預覽，切換目標語言、顯示方式與譯文顏色時立刻看到結果，譯文顏色改為直接點選色票。範圍分頁原本是意思重疊的三個開關，加上一個要手動輸入 `scoreboard` 等代號的欄位；現在是聊天、計分板、玩家清單等八張圖卡，亮起就會翻譯，並可全開或全關。設定檔若只關閉個別內容面，圖卡顯示「部分開啟」，不會被開啟設定頁或儲存改掉。屏蔽關鍵詞改為可逐一加入與移除的標籤，尚未按「加入」的文字儲存時也會保留。設定鍵不變。
- **HUD 指示器會說出目前狀態**：原本只是一個方塊，開著就一直是同一個顏色，看不出有沒有在翻譯、是否失敗。現在是一顆小膠囊：平常只有打勾，翻譯較久時顯示正在翻譯幾段，完成後短暫顯示翻好幾段，下載或啟動離線模型時顯示進度，失敗時寫出原因與要按哪個鍵設定，關閉翻譯時也會註明。顯示時機新增「按住按鍵才出現」，預設左 Alt，可在 HUD 分頁或遊戲的「控制」更換。
- **聊天訊息標示翻譯狀態**：翻譯超過半秒的訊息後面加上「…」，失敗的加上「!」，游標移上去會說明；可用 `hud-chat-marks` 或 HUD 分頁的開關關閉。
- **引擎分頁重新設計，所有服務都能在遊戲內填寫金鑰**：原本所有選項混成一長列，AI 服務另開「LLM API 設定」畫面，百度、騰訊、阿里雲、有道、火山引擎、訊飛、華為雲與自訂 API 的金鑰只能手動寫進檔案。現在最上方是目前的服務與狀態，下方依服務分成「連線」「翻譯方式」「提示詞」或「連線」「速度」，只列出該服務真的會用到的設定；更換服務、挑選模型是各自的子畫面，模型清單會自動取得並可搜尋或直接輸入。提示詞改為多行編輯器，佔位符可一鍵插入。已儲存的金鑰不再顯示內容，只標示「已設定」並可清除；清空欄位不會誤刪原金鑰。遊戲內顯示與操作尚未驗證。
- **自繪介面的「測試連線」改為實際翻譯一句問候語**：原本多數服務只檢查欄位或模型清單，路徑、模型或權限有誤時仍會顯示成功。現在所有線上服務都走正式翻譯路徑並把譯文顯示在按鈕旁，每次測試會用掉極少量額度；之後改動欄位，舊結果會自動消失。尚未以真實金鑰驗證。
- **自繪介面新增深色／淺色模式與主題色**：左下角可切換深淺色，並從六種主題色中選擇；切換立即生效並寫入 `ui-theme` 與 `ui-accent`，不必按「儲存並套用」，也不會重啟翻譯引擎。
- **自繪介面可新增自訂服務商**：引擎分頁的服務清單最下方可新增最多 20 個服務商，自行命名並選擇 OpenAI 相容、Anthropic 或 Gemini 介面，各有自己的位址、金鑰與模型，也能刪除；刪除服務商或離線模型前會以對話框確認。原本的「OpenAI 相容介面」選項移除，已有的設定開啟設定頁時自動轉成自訂服務商；若離線備援指向它，也會一起改過去。Anthropic 與 Gemini 的中轉站位址只填網域也能用。
- **服務清單顯示各服務商的真實標誌**：每個服務與自訂服務商使用的介面都有標誌；離線引擎用本模組圖示，自訂 HTTP JSON 用 JSON 標誌。來源與授權寫在同資料夾的 `notice.txt`。
- **自繪介面可管理離線模型**：引擎分頁的 Lite 與 Quality 卡片直接顯示下載狀態與進度，並在卡片內下載、停止、接著下載或刪除，也能開啟模型資料夾；關閉設定頁下載仍會繼續，引擎自己下載時卡片也顯示進度並可停止，停止後要按「繼續」才會再下載。下載期間另外顯示速度與已下載的大小。
- **HUD 分頁改為真實畫面預覽**：原本要從一列列選項猜結果。現在左側是遊戲本身的風景、物品欄、血量與聊天室，依玩家視窗的比例顯示，狀態的位置與大小跟遊戲裡相同，下方另有原尺寸近看；兩者可一起切換沒事、翻譯中、翻好了、失敗與已關閉。點畫面一角或直接拖曳就能換位置。右側分成「顯示時機」與「外觀」兩個分頁：總開關併入四個附說明的顯示時機，大小與邊距改為三段，旁邊的文字簡化為一個開關。原本的「語言」「提供者」文字與「關閉時」不再列出，設定檔已有的值會保留並以最接近的選項顯示。一般視窗不必捲動，空間不足時退回列表。
- **新增可修正譯文的「快取」分頁**：譯文翻得不好時，原本只能清空整個快取或刪除檔案。現在能搜尋已存的譯文，直接改寫、請目前的服務重新翻譯或單獨刪除，立刻生效。改過的譯文優先使用，同一句話在任何位置都適用，換翻譯服務後仍有效，也不會因快取滿了被淘汰；全部清除時可選擇保留。數字與名稱以 `{0}` 表示，漏掉時不能儲存。原文只留在記憶體，不寫進檔案，因此之前留下的譯文要等那句話再次出現才看得到原文。本機快取的開關從常規分頁移到這裡，改稱「存到電腦」。
- **自繪介面圓角與留白**：圓角按鈕、面板與輸入框邊緣會出現細線，原因是新版遊戲以取整後的外框決定繪製順序，比一個介面像素還細的橫條會被排到底層；圓角改用重疊的整塊矩形。面板四周同時加大留白，不再幾乎貼滿視窗。
- **自繪介面共用核心**：新增 `translator-core` 的 `core.ui`，只依賴填矩形、畫文字與量字寬，點擊範圍直接取自當幀繪製結果，供後續各平台沿用；版面、點擊、鍵盤、下拉選單、圓角、各主題的文字對比與未儲存計數由 `UiPanelSelfTest` 檢查。各服務的欄位集中在 `ServiceField`，由 `ProviderSelfTest` 比對是否與實際建立服務時讀取的設定鍵一致。
- **API 密钥改为加密保存**：`universal-translator.properties` 里的密钥现在是 `enc:v1:` 开头的加密值，主密钥放在游戏目录之外的用户主目录 `.universal-translator/secret.key`，分享配置文件或整合包不再带出密钥；旧的明文设置启动时自动改写。不能防同一系统账户下的其他程序或模组，详见使用说明。换电脑后需重新填写密钥；退回旧版本模组同样需要重新填写。
- **诊断包与日志按实际密钥值脱敏**：短且不含数字的密钥被服务端错误消息原样引用时，原先可能进入调试日志、诊断包和游戏日志；现在凡是已填写的密钥都会按值遮蔽，配置文件副本也按设置项名称整项隐藏。
- **補上 1.4.1、1.4.1.1 與 1.4.1.2 的專屬橫幅**：這三版發布時沒有製作，發布頁改用了寫著「新版本」的通用圖。現在三種語言都有版本號與日期。
- **發版時自動產生三語橫幅**：「準備發布資產」會依版本號與日誌日期畫出橫幅、更新日誌頁，並放進發版 PR 供確認；缺圖或圖上的版本號、日期不對時不會發布，不再改用通用圖。
- **新增问题反馈表单与贡献指南**：提交 Issue 时可按问题、崩溃、翻译、适配、功能建议和工程改进选择表单，会引导附上版本与诊断资料。

## 1.4.1.2 - 2026-12-28

**1.4.1.2 正式版修復進入世界崩潰、離線模型無法下載，以及譯文忽隱忽現的問題**：維持既有的 54 個建置目標與 25 顆可直接安裝 JAR，支援範圍與設定不變。全部目標與舊版目標由 GitHub Actions 建置通過；Fabric 26.4.1 已由使用者在遊戲內確認翻譯顯示正常，其餘版本的遊戲內驗證仍待進行。

- **修復聊天譯文遺失或改寫發言者**：`<Steve>` 這類發言者若不在線上名單中，會連同整句交給模型，小型離線模型常把它改成 `Steve:` 或整個漏掉；現在一律原樣保留。
- **繁體中文譯文不再混入簡體字**：小型模型即使被要求使用繁體，仍會寫出「钻石」這類混用的詞；目標語言為繁體中文時，收到的譯文會統一轉為繁體，已存在快取中的譯文也一併適用。
- **修復譯文忽然變回原文、過一下又出現**：倒數、分數等數字一變，整行就被當成新文字重新排隊，切換設定後全畫面也要重等；現在各段都翻過的文字會在同一幀直接顯示。Fabric 上同一句話若在別處還在等翻譯，也不會再讓已翻好的地方退回原文。
- **同一句話在不同位置共用譯文**：告示牌、聊天、物品名稱等原本各自請求一次，常出現一處已翻譯、另一處仍是原文；現在直接沿用，也減少請求次數。
- **修復部分文字與物品說明一直不顯示譯文**：模型把一句話拆成多行或附上註解時，原本整句捨棄並等 30 秒重試，現在會接回一行並去掉註解；物品說明的譯文行數與原文不符時，改為逐行翻譯。
- **修復 26.4／26.4.1 進入任何世界就崩潰**：Minecraft 26.4 把告示牌編輯畫面改成輸入框，原本的注入點 `AbstractSignEditScreen.extractRenderState` 已不存在，而且是必要注入；主畫面正常，但進入世界載入該類別時用戶端立即崩潰。Fabric、Forge 與 NeoForge 用的是同一寫法，1.4.1-beta2 起的 26.4 版本都受影響。現在改掛在量測行寬的 `getLineWidth`，輸入中的內容仍由輸入框的保護維持原文。
- **修復 Fabric 繪製 HUD 翻譯指示器時崩潰**：指示器的輔助類別放在 Mixin 專用套件內，該套件的一般類別不允許被直接引用，第一次用到就拋出 `IllegalClassLoadError`。Fabric 26.1–26.4.1 與 1.3.1–1.7.10 每一幀都會用到，進入世界就崩潰；1.8–1.21.11 在指示器旁顯示文字或出現聊天翻譯預覽時才崩潰。1.4.1 與 1.4.1.1 都含有這個問題。現在移到外層套件，`validateMixinConfigs` 也會擋下 Mixin 套件內的一般類別。Forge 與 NeoForge 不受影響。
- **修復 Windows 無法下載離線模型與離線引擎**：下載器為了避免兩個遊戲同時寫入，把整個暫存檔鎖住，但 Windows 的鎖也會擋下自己的寫入，因此每次都以「另一個程序已鎖定檔案的一部分」失敗，暫存檔永遠是 0 位元組；1.4.1-beta1 起的 Windows 版本都受影響。現在只鎖檔案內容以外的一個位元組，仍能擋住第二個遊戲。
- **修復網速低於約 4 MB/s 時離線下載總是中斷**：判斷下載停滯的時間應為 60 秒，實際寫成 60 毫秒，因此每 0.06 秒沒收到 256 KB 就以「Download stalled」中止；1.4.1-beta1 起所有平台都受影響。線上 AI 服務的串流翻譯有同樣的單位錯誤，只在回覆接近逾時才開始時會被提早中斷，一併修正。
- **修復關閉自動下載後無法使用已下載的離線模型**：儲存設定時到錯的資料夾檢查模型，因此已經下載好仍回報「Offline model is missing」；診斷頁的模型大小也因同一個錯誤顯示不出來。
- **修復 Gemini 服務使用 Gemma 4 時無法翻譯**：Gemma 4 會把思考過程與譯文放在同一份回覆，並以 `thought` 標記；原本全部接成譯文，因此出現「Translation output is unexpectedly long」。現在一般、批次與串流翻譯都略過思考段落，並要求 Gemma 4 關閉思考，減少等待與額度消耗。尚未以真實金鑰驗證。
- **建置時檢查 26.x 的 mixin 注入點**：新增 `verifyMixinTargets`，逐一確認 JAR 內每個注入點與 `@Shadow` 成員都存在於該版本遊戲，缺少時建置直接失敗；先前這類錯誤只會在遊戲內以崩潰出現。

## 1.4.1.1 - 2026-12-27

**1.4.1.1 正式版修復 Fabric 用戶端在初始化時崩潰的問題**：維持既有的 54 個建置目標與 25 顆可直接安裝 JAR，支援範圍與設定不變；本次更新修正 entrypoint 的可見性並補上回歸測試。

- **Fabric 用戶端初始化失敗**：Fabric Loader 的 `DefaultLanguageAdapter` 以反射呼叫公開無參數建構子，但各版本 `UniversalTranslatorFabricClient` 將其設為 `private`，啟動時拋出 `IllegalAccessException`。現將 Fabric 1.0–1.21.11 與 26.1–26.4.1 的 client entrypoint 建構子改為 `public`，涵蓋共用層與版本樹副本；新增 `scripts/ci/test_fabric_entrypoints.py` 檢查 `fabric.mod.json` 指到的類別與全部副本。PR #245 的主要建置與舊版 24 個目標全數成功；遊戲內啟動尚未驗證。

## 1.4.1 - 2026-12-27

**1.4.1 正式版整合 v1.4 回歸修復、Minecraft 26.3／26.4／26.4.1 支援與新的發布管線**：維持 54 個建置目標與 25 顆可直接安裝 JAR（Fabric 1、Forge 13、NeoForge 11），`fabric-all` 內含 53 個精確實作；設定鍵與介面不變，取代有已知問題的 v1.4。建置、合併與檔案校驗由本次 release CI 執行；遊戲內人工回歸仍依相容性矩陣逐項記錄，未實測者維持待驗證。

### 修復：v1.4 回歸與翻譯正確性

- **設定無法保存**：`toProperties` 先 `writeTo` 再保留提示詞，40 個 `setProperty` 漏掉品質模式、自訂提示詞與除錯開關；改由 `ownedPromptKeys` 統一寫入。
- **中斷請求後批次執行緒不退場**：`serveBatch` 捕獲 `InterruptedException` 後未移除 `pendingBatch`，後續 `sleep` 立即失敗；改為移除待處理批次並退出。
- **毒鍵與截斷譯文**：快取只在 `requireDisplaySafe` 通過後寫入，失敗時清掉 `__UT_0__`；串流只認真正的完成訊號（OpenAI `[DONE]`／`finish_reason`、Gemini `message_stop`／`finishReason`），收不到就退回非串流且不落快取。
- **快取併發、格式與服務隔離**：讀取失敗標記 `loadFailed`，以路徑級靜態鎖與 UUID 暫存檔序列化寫入；快取格式升到 v7，新增 `VALIDATION_RULES_VERSION` 與 `ProviderCacheKey`，切換服務或端點不再共用舊譯文。從 v1.4 升級後第一次啟動快取全 miss，屬一次性行為。
- **外觀未知值 fallback**：`TranslationTextColor`／`TranslationDisplayMode` 的 `fromConfig` 對未知值退回預設，不再使翻譯全停或設定頁無法開啟。
- **翻譯正確性與網路**：gzip 先判斷 magic bytes 再解壓；CJK 短譯文改依實際顯示寬度與字元類別判定；zh-TW 簡繁轉換在生產路徑生效；阻塞讀取加上總時限並清理孤兒 `.part` 檔。

### 平台、介面與支援範圍

- **Minecraft 26.3**：新增 Forge 66.1.0 與 NeoForge 26.3.0.115 目標，並帶入 26.3 的按鍵常數轉接層；Fabric 自 1.3.11 起已支援。
- **Minecraft 26.4／26.4.1**：Fabric、Forge、NeoForge 皆提供目標；26.4 使用 Forge 67.0.0、NeoForge 26.4.0.2-beta，26.4.1 使用 Forge 68.0.2、NeoForge 26.4.1.5-beta，三者皆以 Java 25 編譯。Fabric 26.4／26.4.1 需要 Loader 0.20.1 以上，26.4.1 的 Fabric API 為 `0.170.1+26.4.1`。
- **介面與相容性**：20 顆 NeoForge JAR 補齊語言檔；10 份 LLM 設定畫面在縮放後保留 API 金鑰，模型清單分頁不再空白，窄視窗隱私提示不再被儲存列遮住；服務名稱改走三語語言鍵。Fabric 1.0–1.13.2 補上可設定的快捷鍵（未隨本次發布）；1.18.2 開啟設定頁不再暫停單人世界。
- **已知限制**：Minecraft 1.19–1.19.2 的未簽名聊天確認流程仍不支援；沒有 NeoForge 1.20.2、1.20.3、1.20.5 的下載。

### 發布清單與資產交接

- **發布階段合併相容家族**：新增 NeoForge 族群合併並補上 Forge 26.4–26.4.1；只在排除載入器 metadata 後 payload 逐 entry 相同、其餘 metadata 逐字一致時才合併。NeoForge 由 22 顆減為 11 顆、Forge 由 14 顆減為 13 顆，加上 Fabric 通用版共 25 顆可安裝 JAR（加 `SHA256SUMS.txt` 共 26 個 Release 資產），54 個建置目標與支援版本不變。
- **交接與驗證**：`prepare-release.yml` 建置完整 54 個目標、產生完整 JAR 的 `SHA256SUMS.txt` 並執行 `verify_release_jars.py`，上傳保留 30 天的 `prepared-release-1.4.1` artifact；PR 只提交 `downloads/1.4.1/release-assets.txt`。`publish-release.yml` 下載同一 artifact、兩次比對清單、驗證原始與可安裝 JAR 後才上架；同一版本的正式 Release 走 assets、已存在 Release 的 push 只更新說明。

### 文件、網站與內部整理

- **34 個版本的發布說明全面改寫並補齊三語**：每版最上方有和 README 相同的語言按鈕，點了會打開該語言的獨立文件（`docs/releases/{zh-cn,zh-tw,en}/`）；CI 會檢查三語是否對齊、文件是否過期，寫法見 `docs/agent/CHANGELOG.md`；每版加上港口橫幅（正式版亮燈、測試版未亮燈）、一句重點與白話更新內容，下載改為依載入器分組的一張表，原本的技術紀錄收進摺疊區；來源放在 `docs/releases/source/`，由 `scripts/ci/release_notes.py` 組合，發布流程改用同一支腳本
- **四份 README 全面重寫**：主視覺改為與官網相同的方塊港口動畫，示範按 F8 前後的遊戲文字；三張下載表合併成一張「Minecraft 版本 × 載入器」對照表，每個組合只給一個檔案；安裝改為三步圖解，隱私說明改為訊息拆分圖，並補上常見問題。版本清單與數量宣告維持原有的 CI 同步規則，圖片放在 `docs/readme/`，圖中不含版本號，發版時不必重做。
- **發布二進位產物移出版控（#229）**：`downloads/` 不再追蹤 JAR 與 600 KiB 分片，只保留目前版本的 `release-assets.txt` 清單；`.gitignore` 擋下 `downloads/**/*.jar`、`downloads/**/*.jar.part-*` 與 `*.jar.part-*`，並從 HEAD 移除 97 個已入庫的二進位檔（歷史仍保留，瘦身評估見 `docs/agent/RELEASE.md`）。`prepare-release.yml` 改在 `build/prepared-release/<version>` 組裝、產生完整 JAR 的 `SHA256SUMS.txt` 並用 `verify_release_jars.py` 驗證，上傳保留 30 天的 `prepared-release-<version>` Actions artifact，PR 只提交清單；非 `main` 分支只驗證不開 PR。`publish-release.yml` 從最新未過期的 artifact 取回原始 JAR，兩次比對版控清單（artifact 內與實際縮減後），驗證後才把 25 顆可安裝 JAR 與 checksum 上傳 GitHub Releases；push 遇到已存在的 Release 只更新說明，`workflow_dispatch` 才重建，新增 `dry_run` 供分支乾跑。`build.yml` 的 `release-assets` job 改為在 runner 還原 artifact 後執行原有 Gradle 驗證；下載連結、發布目標與可安裝檔名不變。
- **官網改為遊戲現場**：首頁重做成一座夜晚的方塊港口，按 F8 時燈逐盞亮起、旁邊的遊戲文字跟著換成中文，雲、水面與帆船會緩慢移動；緊接著是版本查找器，選 Minecraft 版本與載入器就只給一個檔案，並列出需要的 Java、Fabric Loader 與 Fabric API，沒有檔案時建議可用的載入器。安裝、隱私與全部檔案清單各留一段，其餘段落移除，頁尾不再放原作者連結（LICENSE 與 README 的署名不變）。新增簡中、繁中、英文三語，依瀏覽器語言自動選擇並記住使用者的選擇；`1.4.1-beta4` 的說法改為「測試版」，與 GitHub Release 的 prerelease 一致。社群預覽圖與分頁圖示同步更新。網站測試新增逐版本比對（查找器清單對 `settings.gradle` 與 `TARGETS_JSON`）、三語文案一致、語言判斷與互動元素齊全等檢查，並補回 `sectionKicker` 版本標示，修正 `main` 的版本一致性檢查失敗。
- **設定快照與檔案讀寫收斂到 translator-core（#210）**：把 Fabric legacy／modern、Forge 與 Forge legacy 四份 Config（合計 3,903 行）的欄位定義、預設值、驗證、版本遷移、序列化、草稿映射與 provider 建立收斂到 `translator-core` 的 `ConfigSnapshot` 與 `ConfigStore`；四份平台 Config 改為薄接線，只保留 hotkey 安裝、磁碟快取、救援 ladder 與 `File`／`Path` 路徑差異，合計 827 行。隔離備份、原子寫入、並行存檔鎖與舊版整數夾限行為皆依原平台策略保留，設定鍵、預設值與檔案格式不變；`CoreSelfTest` 補上預設值、遷移、草稿、熱鍵與策略契約測試。
- **設定畫面共用草稿與事件規則（#208）**：把 10 份重複的設定畫面（Fabric 1.0–1.12、1.13、1.14–1.21.11、26.1–26.3、26.4；Forge 1.8.9／1.12.2、1.16.5、1.18.2–1.21.11、26.x；NeoForge 重用層）的欄位草稿、切換／循環、HUD 拖曳夾限、文字欄位同步與儲存快照抽到 `translator-core` 的 `SettingsDraft` 與 `HudPreviewGeometry`。各平台 Config 只保留 `toDraft()`／`withDraft(...)` 映射，畫面只保留控件、版面與繪圖；畫面程式淨減 1,443 行，並在 `CoreSelfTest` 補上切換、循環、供應商判斷、prompt 長度夾限與拖曳邊界測試。設定鍵、預設值與已發布版本不變。

## 1.4.1-beta4 - 2026-12-26

**1.4.1-beta4 整理發布資產與文件**：沿用 beta3 已支援的 Minecraft 1.8.9–26.4.1 全部版本與載入器，維持 **54 個建置目標**；發布階段把 payload 相容的版本合併後為 **25 顆可直接安裝 JAR**（Fabric 1、Forge 13、NeoForge 11），加上 `SHA256SUMS.txt` 共 **26 個 Release 資產**。本版是測試版（prerelease），不含新的 Minecraft 版本或翻譯行為變更。

- **README 视觉与导览重整**：新增原创像素方块主视觉，重排四个语系 README 的功能、快速开始、下载选择、隐私与验证信息；加入加载器快速选择、快捷键表与 GitHub 提示框，并依实际发布状态标明 `v1.4.1-beta4` 为预发布版。保留全部既有下载入口、Fabric 版本清单、既有覆盖率措辞与文件同步规则（下载清单由 #220 合并为 25 颗）。
- **CI 動態矩陣與受影響目標偵測**：#221 的 `build.yml` 改由 `plan` 呼叫 `scripts/ci/affected-targets.py`，依 PR 變更路徑只開受影響的 `platform-build`／`legacy-build` 目標；文件、網站與下載類 PR 不再空轉建置 job，`workflow_dispatch` 指定 `targets` 只建點名目標，push `main` 與未指定 targets 的手動觸發維持全量。共用層、跨載入器重用（Forge 1.21／modern、NeoForge）與 Fabric 1.20／1.21 共用層一律保守擴大建置。空矩陣以哨兵與 job 層級 count gate 處理，`CI 總結` 只在 plan 明確回報 count=0 時接受 skipped；建置 job checkout 排除 `downloads/`，`release-assets` 保留，website 改淺抓取。同步 AGENTS.md、CI.md、scripts/README.md 與交叉比對測試。
- **Forge 26.2／26.3 API 层共用**：将两版完全相同的 9 个 API 文件收敛到 `platforms/forge/26.x/shared/api/26.2-26.3`，版本层各自只保留按键常数不同的 `UniversalTranslatorForgeClient.java`；Forge `sourceLayers` 改为按顺序挂载共用层与版本 override，NeoForge 26.2／26.3 的 `neoforgeForgeLayers` 同步声明。`validateDualLayerApiParity` 改为比较各版本实际挂载的有效来源并挡下重复，`validateNeoForgeModuleCoordinates` 改为比对完整层顺序；共用层惯例已补进 `docs/agent/CONVENTIONS.md`、共用层 README 与三语架构文档。四颗 CI 产物 JAR（Forge／NeoForge 26.2、26.3）与抽取前逐字节相同，安装方式与文件命名不变。
- **代理规则文件瘦身**：把 `AGENTS.md` 的 CI、发布、平台与测试细则拆到 `docs/agent/CI.md`、`docs/agent/RELEASE.md`、`docs/agent/CONVENTIONS.md`，主档只保留每次自动载入的硬规则与必读索引；规则原文与约束不变。
- **縮減發布 JAR 數量（#220）**：發布階段新增 NeoForge 族群合併（`NEOFORGE_FAMILIES`），並補上 Forge `26.4–26.4.1`。只有排除 `neoforge.mods.toml` 後 payload 逐 entry 相同、且其餘 metadata 逐字一致的成員才合併；Minecraft 範圍寫成各成員精確 restriction 的聯集，`neoforge` 相依範圍寫成各成員原始範圍的聯集，`loaderVersion` 取最小下限，任何非成員版本仍被依賴檢查拒絕。NeoForge 由 22 顆減為 11 顆、Forge 由 14 顆減為 13 顆，發布 JAR 由 37 顆減為 **25 顆**（加 `SHA256SUMS.txt` 共 26 個資產）；54 個建置目標與支援版本不變。同步更新 `downloads/1.4.1-beta4/release-assets.txt`、四份 README、三語 USER_GUIDE／BUILDING／COMPATIBILITY、網站下載卡與測試、`publish-release.yml` 下載導引、`prepare-release.yml` 註解，以及 `verify_release_jars.py` 對合併家族標籤的 class 版本閘門。合併家族由 CI 發布資產驗證；實機啟動與伺服器內回歸仍依相容性矩陣逐項標示，未驗證者維持待驗證。
- **版本與下載入口**：`mod_version`、`UserAgent.VALUE`、四份 README、三語 USER_GUIDE／COMPATIBILITY 與網站 `releaseVersion` 同步升為 `1.4.1-beta4`；下載連結全部指向 `v1.4.1-beta4`。

## 1.4.1-beta3 - 2026-12-26

**1.4.1-beta3 新增 Minecraft 26.4.1 的 Fabric／Forge／NeoForge 支援，並以新的發布版本產生完整資產。** 發布清單為 **54 個建置目標**（52 個一般目標 + 2 個獨立 Forge 舊版），發布階段將 payload 相同的版本合併後整理為 **25 個可直接安裝 JAR**（加上 `SHA256SUMS.txt` 共 **26 個 Release 資產**）；`fabric-all` 內含 **53 個精確實作**，Forge 為 13 顆、NeoForge 把 22 個版本整理為 11 顆族群 JAR（#220）。本版為測試版（prerelease）。

### 新增：Minecraft 26.4.1

- **Fabric**：`fabric-26.x` 與 `fabric-all` 加入 `platform-fabric-26.4.1`，使用獨立的 `platforms/fabric/26.x/version-26.4.1.gradle`（合法的 `${loom_26_4_1_version}` 屬性插值）與 Loom 1.19.7；與 26.4 共用 `api/26.4` 調適層、`shared.gradle` 與座標慣例。26.4.1 內嵌成員要求 Fabric Loader ≥ 0.20.1 與 Fabric API `0.170.1+26.4.1`；外層 bundle 的 0.19.3 下限只覆蓋較舊成員。
- **Forge**：新增 `platform-forge-26.4.1`，使用 Forge 68.0.2（loader major 68）、Java 25、resource pack format 104，重用 `api/26.4` 調適層。26.4 的下一版本界線同步收緊至 26.4.1，26.4.1 的相容上限則為 26.5。
- **NeoForge**：新增 `platform-neoforge-26.4.1`，使用 NeoForge 26.4.1.5-beta、FML `[10,)`、依賴範圍 `[26.4.1.5-beta,26.5.0.0)`、Minecraft 範圍 `[26.4.1,26.5)`、Java 25、resource pack format 104，重用 entrypoint 層 26.4、metadata 層 26.x 與 Forge `api/26.4` 層；26.4 的 NeoForge 依賴範圍同步收窄至 26.4.1 之前。

### 發布與驗證

- **完整重新打包**：`prepare-release.yml` 的 `TARGETS_JSON` 為 54 筆，包含 `mc26.4.1-forge` 與 `mc26.4.1-neoforge`；發布階段依相容 payload 合併後為 25 顆可安裝 JAR（Forge 13、NeoForge 11、Fabric 1），加上 `SHA256SUMS.txt` 共 26 個 Release 資產。四份 README、三語指南與網站下載連結統一指向 `v1.4.1-beta3`，不再以已發布的 beta2 承載新增資產。
- **驗證邊界**：核心、網站、三載入器建置與 `prepare-release` 的 54 目標發布驗證由本次 release 流程的 CI 結果確認；遊戲內人工回歸仍依相容性矩陣逐項記錄，建置或發布驗證完成不等於人工回歸已通過。
- **網站工具鏈**：網站開發與建置環境要求 Node.js ≥ 22.19.0（`pnpm@11.16.0`），與更新後鎖定依賴的 `engines` 下限一致。

## 1.4.1-beta2 - 2026-12-26

**1.4.1-beta2 納入 Minecraft 26.4 的 Fabric／Forge／NeoForge 支援，並修復 CI 暴露的建置與 26.4 執行期相容性問題。** 發布清單擴為 **52 個建置目標**（50 個一般目標 + 2 個獨立 Forge 舊版），整理為 **35 個可直接安裝 JAR**；Fabric 全版本 JAR 內含 **52 個精確實作**，NeoForge 共 **21 個版本**各一顆獨立 JAR。本版為測試版（prerelease）。

### 新增：Minecraft 26.4

- **三載入器建置目標**：Fabric `platform-fabric-26.4`（Loom 1.19.7；wrapper 升至 Gradle 9.8.0，其餘 26.x 維持原 Loom）、Forge `platform-forge-26.4`（Forge 67.0.0）、NeoForge `platform-neoforge-26.4`（NeoForge 26.4.0.2-beta、FML `[10,)`）；三者皆以 Java 25 編譯，resource pack format 為 104。
- **26.4 API 調適**：Fabric／Forge 新增 `api/26.4` 調適副本，處理 `Screen.extractRenderState` 移除 mouse／delta 參數、`FormattedText.getString` 移除、`AbstractWidget.visible` 改為 protected、Hud `extractRenderState` 不再帶 `DeltaTracker`、玩家列表改由 `PlayerTabOverlay` 渲染，以及 HUD 隱藏（F1）與右鍵操作差異；三載入器的 mixin 清單皆補上 `PlayerListHudContextMixin`。
- **Fabric bundle**：`fabric-26.x` 納入 26.4，內嵌成員要求 Fabric Loader ≥ 0.20.1；外層 bundle 的 0.19.3 下限只覆蓋較舊成員。`fabric-all` 聚合 52 個精確實作。
- **發布清單與驗證**：`prepare-release.yml` 的 `TARGETS_JSON` 增為 52 筆，可安裝 JAR 增為 35 顆（含 `SHA256SUMS.txt` 共 36 個 Release 資產）。核心檢查、網站檢查、Fabric 26.x、Forge 26.4、NeoForge 26.4 建置與 `prepare-release` 的 52 目標發布驗證已通過；遊戲內人工回歸仍依相容性矩陣逐項記錄。

### CI 暴露並已修的建置／執行期問題

- **Fabric Loom 無法解析 26.4 metadata**：Loom 1.17 對 26.4 報 `For input string: "3-mojang"`；26.4 改由專用 `version-26.4.gradle` 使用 Loom 1.19.7，wrapper 同步升至 Gradle 9.8.0，其餘 26.x 維持共用 Loom。
- **Fabric 26.4 來源層重複**：`api/26.2-26.3` 與 `api/26.4` 同時提供 `PlayerListHudContextMixin` 造成 duplicate class；26.4 排除舊層同名檔案，只保留調適後版本，並修正 bundle 的 Loader 驗證設定。
- **Forge／NeoForge 26.4 誤編舊來源**：原本仍編譯共用層的舊 `Screen`／`FormattedText`／`AbstractWidget` 用法與舊版 `RenderedTextBridge`；26.4 改排除舊 `common`／`rendered` 原檔，只編譯 `api/26.4` 調適副本，並排除 NeoForge 樹中的 Forge 專用入口 `UniversalTranslatorForgeMod`／`UniversalTranslatorForgeClient`。
- **Gradle 過濾來源宣告**：修正 `java.source()` 不存在，以及 `SourceDirectorySet` 把 `fileTree` 內每個 Java 檔當成來源目錄的問題；改由 `JavaCompile` 的 `SourceTask.source` 接入過濾樹，保留同名 API 副本。
- **NeoForge 26.4 依賴範圍**：`neoforgeDependencyRange` 下限校正為實際 beta 版本 `[26.4.0.2-beta,26.5.0.0)`，符合 `shared.gradle` 的座標一致性檢查。
- **雙層 parity 驗證誤報**：修正 Fabric HUD 豁免的 handler 名稱插值、把 26.4 新增的 `@Shadow isHidden` 欄位納入預期差異，並將 GString 查表鍵正規化為 String，讓豁免真正生效而不放寬其他差異檢查。
- **HUD／設定畫面 26.4 行為**：修正 26.4 的 HUD 隱藏狀態讀取、右鍵操作，以及設定畫面的 `extractRenderState` 調適，避免沿用 26.3 的滑鼠／delta 假設。
- **舊 Forge standalone 發布建置**：Gradle 2.14.1 與 `setup-gradle` 注入的 Develocity init script 不相容；1.8.9／1.12.2 兩個 standalone 目標改由 wrapper 自行下載與執行 Gradle。
- **發布分支隔離**：`prepare-release` 改以 `release/prepare-<version>-<run_id>` 隔離每次產物，避免舊分支殘留的人工 commit 讓 lease 保護拒絕新產物；同一 run 重跑仍保留 lease 與 bot-commit 驗證。

## 1.4.1-beta1 - 2026-11-14

**1.4.1 是修復版，不引入新的翻譯行為**：修掉 1.4 帶進來的六條嚴重缺陷（設定存不進去、批次收集空轉、快取被污染、截斷譯文永久入快取、快取跨實例互相覆蓋、未知外觀值讓翻譯全滅），補上 20 顆 NeoForge JAR 缺失的語言檔，並讓 gzip 回應、CJK 短譯文、zh-TW 簡繁轉換回到正常路徑。畫面結構與設定鍵不變，升級後不需要重新配置。

### 一、六條嚴重缺陷（1.4 帶進來的）

| 缺陷 | 症狀 | 修法 |
| --- | --- | --- |
| 設定寫了存不下來 | 品質模式、自訂提示詞、除錯開關重開遊戲後全部回到預設 | `toProperties` 先 `writeTo` 再做提示詞保留，40 個 `setProperty` 獨漏這三個鍵；改為統一由 `ownedPromptKeys` 寫入 |
| 批次收集空轉 | 請求被中斷後 `while(true)` 不退場，一個核心跑滿 100% | `serveBatch` 吞掉 `InterruptedException` 卻沒有移除 `pendingBatch`，後續 `sleep` 立即拋出；改為移除待處理批次並退出迴圈 |
| 毒鍵永久佔位 | 一次不可顯示的譯文，讓該原文永遠翻不出來 | `cache.put` 在 `requireDisplaySafe` 之前，失敗不撤銷；改為驗證通過才寫入，失敗時清掉 `__UT_0__` 佔位鍵 |
| 截斷譯文寫進快取 | 模型被截斷的半句話變成永久譯文 | 只認真正的結束標記（OpenAI `[DONE]`／`finish_reason`，Gemini `message_stop`／`finishReason`）；收不到就退回非串流，且不落快取 |
| 快取互相覆蓋 | 兩個實例同時啟動時，損壞的快取被靜默當成空 map 寫回，1.25 MB 內容消失 | 讀取失敗標記 `loadFailed`，路徑級靜態鎖序列化寫入，暫存檔改用 UUID 命名 |
| 未知外觀值全滅 | 外觀欄位出現不認識的值時，翻譯全部失效且設定畫面打不開 | `TranslationTextColor`／`TranslationDisplayMode` 的 `fromConfig` 加 fallback，未知值退回預設 |

### 二、翻譯正確性與網路

- **gzip 回應原本 100% 失敗**：嗅探邏輯吃掉 magic bytes 後才交給解壓器。現在先判斷再解壓，壓縮與未壓縮兩條路徑都回歸正常。
- **CJK 短譯文不再被誤殺**：驗證器把「Welcome back → 你好」這類正常短譯文當成不可顯示內容；現在依實際顯示寬度與字元類別判定。
- **zh-TW 簡繁轉換在生產路徑生效**：原本只有測試走轉換，實際翻譯輸出一律簡體。
- **更換 endpoint 後快取會失效**：快取鍵納入 provider 身分（`ProviderCacheKey`），換服務或換端點不會再吃到上一個服務的譯文。**副作用：升級後第一次啟動快取全 miss，屬一次性行為。**
- **阻塞讀取加上總時限**，並清理 GB 級的孤兒 `.part` 檔；中斷的下載不再留下無法回收的暫存檔。
- 快取格式升到 **v7**，並引入 `VALIDATION_RULES_VERSION`：驗證規則變更時舊快取自動失效，不再需要手動清目錄。

### 三、平台與畫面

- **NeoForge 20 顆 JAR 補上語言檔**：先前整族缺少 `platforms/shared/lang/json`，介面顯示原始鍵名。
- **API key 不再因視窗縮放被清空**：10 份 LLM 設定畫面在 `init` 時回填 `initialApiKey`，resize 後欄位保持原值。
- **模型清單分頁在 resize 後不再空白**：分頁狀態集中到 `ModelListPaging`。
- **窄視窗的隱私提示不再被 Save 欄遮住**。
- 服務名稱改走語言鍵 `provider.universal_translator.<id>`（21 鍵 × 3 語系），不再顯示英文識別字。
- **Fabric 1.0–1.13.2 的快捷鍵可設定**（新功能）：`settings-key`／`toggle-key` 預設 U／F8。此 bundle 不在 48 顆發布資產內。
- 1.20.5／1.20.6 補回 `ChatHudContextMixin` 的 `addMessage`（priority 800）；1.13.2 補回 `TextRendererMixin#draw(String;FFI)`；26.1 的 HUD 隱藏改讀 `Options.hideGui()`。
- 1.18.2 開啟設定畫面不再暫停單人世界（行為變化，與其他版本一致）。
- **新增 Minecraft 26.3 的 Forge 與 NeoForge 目標**：`platform-forge-26.3`（Forge 66.1.0）與 `platform-neoforge-26.3`（NeoForge 26.3.0.115）各一顆 JAR。26.3 把按鍵常數換成 `InputConstants.Type.KEYBOARD`／`InputConstants.KEY_*`，兩邊都帶自己的轉接層（`platforms/forge/26.x/shared/api/26.3`、`platforms/neoforge/shared/entrypoints/26.3`），NeoForge 另掛 `api/26.3` 的 Forge 層。Fabric 的 26.3 已在 `fabric-26.x` bundle 內。

### 四、已知限制

- **1.19–1.19.2 的未簽名聊天確認仍不支援**：`getNetworkHandler().sendChatMessage(String)` 在 1.19.2 不存在，無法在不改動使用者設定的前提下攔截；已在文件中標明。
- 本次為測試版（prerelease），不會被標記為 Latest；要回報問題請附上診斷包。

## 1.4 - 2026-10-21

**1.4 把「能翻」變成「翻得可控、看得見、修得動」**：新增 HUD 狀態指示器、JSON 批次協定、SSE 串流顯示、四個原生服務（DeepL／Gemini／Claude／Azure OpenAI）、統計面板與除錯模式；翻譯失敗時會說出真正原因；翻譯行為第一次可以自己調（併發數、批次大小、品質模式、自訂提示詞）；同時把 48 個發布目標的設定畫面收斂成共用層，淨刪 38,169 行。**本版取代 1.3.11 成為建議版本。**

### 一、翻譯更快、更省

| 改動 | 效果 |
| --- | --- |
| **JSON 批次協定** | 同一批的單行文字合併成一次請求，`{"1":"…","2":"…"}` 逐鍵驗證：缺鍵只補那一筆、多餘鍵忽略、值不是字串只留一個洞；模型不吐 JSON 時退回編號清單（允許缺號）。譯文以數字開頭、含換行的情況不再錯位。 |
| **併發與批次可設定** | `translation-workers`（1–16，預設 4）、`batch-size`（1–16，預設 8）、`batch-window-ms`（0–500，預設 30）。超範圍或無法解析一律夾到範圍內，診斷包會寫出實際生效值與被夾到的原因。**併發數在儲存設定時即生效，不需要重開遊戲。** |
| **SSE 串流顯示** | `stream-outgoing`（預設開）：翻譯中在 HUD 旁顯示累積譯文，請求結束即清除；部分文字永不進快取，只有通過驗證的最終結果才寫入。非串流端點自動退回既有路徑，每個端點只多付一次探測成本。 |
| **推理模型額度 16,384** | 原本 2048 常被思考吃光、還沒寫出譯文就被截斷。現在第一次遇到「只有 reasoning、沒有譯文」就直接以 16,384 起算；端點拒絕時記住可接受上限，不再每行重試。 |
| **託管服務併發 2 → 4** | 速率限制是「預約時段」，worker 數才是真上限；對動輒數秒的推理模型，2 個就是硬天花板。離線維持 1。 |

### 二、品質可以自己定

- **品質模式 `fast` / `standard` / `high`**（`translation-quality`，預設 `standard`）：只改系統提示詞，`temperature`、額度計算、批次協定、串流行為全部不變。`standard` 逐字元等於舊版送出的提示詞，**預設設定的位元組與 1.3.11 完全一致**，既有磁碟快取不失效。**提示詞非預設時 provider id 會附加簽章，讓快取鍵跟著提示詞走**，不會吃到舊模式的譯文。
- **自訂系統提示詞**（`custom-system-prompt`）：非空時完全取代內建提示詞，三種模式都適用；支援 `{target}`、`{source}`、`{kind}`、`{mode}`，未列出的 `{name}` 原樣保留。結尾一律附加固定要求（只輸出譯文、每個輸入行對應一個輸出行），因此無法藉此關閉受保護文字的還原或逐行對齊。
- **新增四個原生服務**：DeepL（表單 POST + `DeepL-Auth-Key`，目標語言轉 `ZH-HANT`／`ZH-HANS`）、Gemini（`systemInstruction`、`:streamGenerateContent?alt=sse`）、Claude（Messages + prefill）、Azure OpenAI（`{endpoint}/openai/deployments/{deployment}/chat/completions?api-version=…`）。既有 16 個服務的建構、請求與快取鍵完全未動。

### 三、看得見：HUD、統計、除錯、失敗原因

- **HUD 翻譯狀態指示器**：開關、四角定位、大小與邊距、顏色（開為實心方塊、關為紅色空心框，形狀與顏色雙重區分）、顯示內容（圓點／目標語言／服務商／翻譯中）、顯示時機（始終／僅翻譯中／僅停用）、可直接拖曳並附迷你螢幕預覽。**覆蓋全部 8 個平台家族（48 個發布目標，另含未隨版發布的 Fabric 1.0–1.12 兩個 bundle）**，含 Fabric 1.13（含 1.13.2）、Forge 1.8.9／1.12.2 這些原本沒有 HUD 掛勾的版本。
- **Forge／NeoForge 的執行期狀態與離線模型下載進度**：行為比照 Fabric——狀態進 Action Bar，失敗進聊天並 60 秒去重；離線模型下載有進度回報。
- **翻譯失敗會說出真正的原因**：不再是一句籠統訊息。非 JSON 回應會附上開頭 60 字元（`Invalid JSON value (body starts with: "<!doctype html>…")`）；轉發站以 HTTP 200 回傳自己的錯誤物件時直接轉述（額度不足、令牌無效、模型不存在…）；填 `https://host/v1` 這種基底網址會自動補上 `/chat/completions`；模型只回推理內容時自動以最大額度重試一次，仍失敗才回報並說明原因。
- **統計面板**：`config/universal-translator-stats.properties`，記請求數、成功／失敗分類、快取命中率、平均與 p95 延遲、輸入／輸出 Token，以及每個服務各自的計數。讀檔一次、背景每 60 秒寫一次，讀寫失敗一律吞掉，絕不影響翻譯。
- **除錯模式與診斷包**：`debug-log` 記錄重試、退避、串流事件、快取決策與失敗原因；金鑰與端點先清洗（含 `x-goog-api-key`、`aliyun-access-key-id`、`DeepL-Auth-Key` 這類名稱與裸的長 base64），端點只留主機名稱，檔案達 2 MB 自動輪替。另有「匯出診斷包」，在 `config/` 產生含環境、診斷、清洗後設定與除錯記錄的 zip。
- **引擎分頁全面重做**：服務類型決定顯示哪些欄位（不再出現與所選服務無關的輸入框）、**LLM 摘要一目了然**（直接看到端點與金鑰是否已設定）、一鍵抓取模型清單、可實際打一次 chat 端點的「測試連線」，控件在分頁列與儲存列之間**垂直置中**。連同品質模式、自訂提示詞、統計與除錯控制，**28 個設定畫面全部到位**。

### 四、修掉的真實缺陷

- **Fabric 1.13.2 補上 HUD 指示器**：這是 8 個平台家族裡唯一沒有指示器的版本線——它走 legacy yarn，HUD 類名（`InGameHud` 對 `GameGui`）、`TextRenderer` 套件，甚至「有沒有 `Window` 類」都與 1.13.0／1.13.1 的 Ornithe mappings 不同。指示器改為從 GLFW framebuffer 與 GUI scale 推導縮放尺寸（即 vanilla `Window#getScaledWidth` 的算法），行為與其餘家族一致。
- **列表項目符號被改寫、顏色跟著位移**：行首裝飾符號（`•` `◆` `▪` `▸` `»`）連同其後的空白一律保護，不再送給模型，也就不會因字元寬度不同讓顏色看起來跑到別的字上。
- **計分板／Tab 行翻譯後變白**：顏色在子元件上時，bridge 原本退回「整行攤平成一個 literal」而丟掉樣式。10 份 `RenderedTextBridge` 改為遞迴收集整棵元件樹的可視葉節點與各自樣式。
- **同一段文字重複送出、重複計費**：in-flight 去重鍵原本用 `System.identityHashCode`，而玩家名快照每 5 秒換新實例，去重等於失效；改用內容簽章。
- **多色 Text 元件只保留第一段樣式**：改為逐段重建，顏色、粗體與點擊事件都保留。
- **模組自有訊息被再翻譯**：原本只認帶方括號的字面值，繁中「MC 自動翻譯工具：…」等漏網；改為語言無關的名稱比對。
- **Forge 1.21.x／NeoForge 1.21.x 的自有設定與診斷畫面被機翻**：畫面文字被當成待譯文本送去翻譯；已把 26.x 的判定移植到三個 family，涵蓋 Forge 11 個、NeoForge 12 個版本。
- **Fabric 1.20–1.20.6 拖曳中縮放視窗會把 HUD 把手黏在指標上**：`init()` 在視窗縮放時重跑，1.20.x 少了 `hudDragging = false`；共用畫面後一併修正。
- **翻譯文字顏色預設 `aqua` → `original`**：顏色不在字串本身、來自隊伍或元件的行（例如計分板標籤）原本會被整片塗成青色。13 個設定檔同步，玩家自己選過的顏色不受影響。
- **Fabric 1.14–1.15.2 完全沒有介面語言檔**：8 個發布目標的畫面標籤原本顯示原始鍵名，已補 `en_us`／`zh_cn`／`zh_tw`。
- **設定畫面在部分版本一開啟就崩潰**：Fabric 1.16–1.20.1 的 HUD 分頁按鈕只被宣告、從未被建立，導致 `NullPointerException`。

### 五、效能（只搬成本，沒有放寬任何行為語意）

| 項目 | 原本 | 現在 |
| --- | --- | --- |
| `RecentUserText.shouldPreserve` | 每幀約 896 個臨時字串 | 0 個 |
| 玩家名快照去重（18 個 runtime） | `List.contains`，n=1000 約 5×10⁵ 次 `equals` | `LinkedHashSet`，O(n) |
| HTTP 連線 | 每個請求結束 `disconnect()` | 成功路徑回連線池，省下每次 TCP+TLS 握手 |
| `ProtectedText` 正則 | 每次 `parse` 重編最多 1000 條 alternative | 4 槽有界快取，一次快照只編一次 |
| 磁碟快取落盤 | 每次 `put` 複製整個 map（上限 10,000 筆） | 單一寫者 + dirty 旗標 + revision 守衛 |
| 離線模型驗證 | 每次啟動重算數百 MB～GB 的全檔 SHA-256 | `.verified` sidecar，不符才回退全檔雜湊 |
| 渲染快取淘汰 | 滿 4096 筆整張 `clear()`，整個畫面同時退回原文 | 一次淘汰 512 筆 |
| pending 期限 | 180 秒（短於最壞重試 35 分） | 40 分鐘 |
| F8／儲存設定 | 先 `shutdown()` 再建新的，會等 worker 做完 | 先建 → 再換 → 背景關舊，切換無空窗 |
| 429 `Retry-After` | 讀了標頭但沒用 | `min(max(backoff, retryAfter), 30 秒)` |

**三項行為取捨（你可能察覺）**：快取檔損毀或不可讀時改為**靜默退化成空快取**（原本會拋 `IOException` 讓遊戲起不來，代價是重新翻譯）；`.verified` sidecar 可被同時偽造大小與 mtime 繞過（能寫入該目錄者本來就能替換 JAR）；磁碟快取 flush 進行中進來的 `put` 只存在記憶體，硬殺或斷電會遺失一次視窗內的數筆（硬上限 10,000 筆，正常關閉不遺失）。

### 六、平台與發布

- **發布目標 33 → 48**：新增 15 個從未出貨的 NeoForge 目標（1.20.4、1.20.6、1.21、1.21.2、1.21.4–1.21.10、26.1、26.1.1、26.1.2、26.2）。可安裝 JAR 16 → **31 顆**，Release 資產 **32 個**。
- **Fabric 1.16 補回 1.16.0–1.16.4**：原本版本清單從 1.15.2 直接跳到 1.16.5，這 5 個版本的玩家裝了會載入失敗。
- **覆蓋範圍**：Fabric 1.13–26.3（51 個精確實作，另含未隨版發布的 1.3.1–1.12.2 兩個 source-only bundle）、Forge 1.8.9／1.12.2／1.16.5／1.18.2／1.19.2／1.20.1／1.21、1.21.1、1.21.3–1.21.11／26.1–26.2（缺口版本由 `mods.toml` 拒絕載入）、NeoForge 1.20.1、1.20.4、1.20.6、1.21、1.21.1–1.21.11、26.1–26.2（每版一顆；沒有 1.20.2、1.20.3、1.20.5 的下載）。
- **對外版本號收斂為單一來源**：`VerifiedDownloader` 原本停在 `1.1`，每次下載模型都對外宣告一個三版前的版本號；現在統一由 `UserAgent.VALUE` 提供。
- **內部整理**（不影響行為）：三個設定畫面類別由 **106 份降到 56 份**，`platforms/` 的 `.java` 由 490 檔降到 406 檔，淨刪 **38,169 行**；NeoForge 改為座標驅動（`.java` 38 → 14，版本目錄只留 `build.gradle` 與 `META-INF/*.toml`）；`validateSharedPlatformLayouts` 新增 9 條 include，並新增 `validateNeoForgeModuleCoordinates`，違規在設定階段直接失敗。收斂過程中也修掉五類世代錯配（1.19.3 的靜態方法遮蔽、Forge 1.18.2／1.19.2 的 `TextComponent` 與 `GuiGraphics`、NeoForge 的 16 個 `srcDir`、1.21 線兩層遺失、26.x 誤吃 1.18.2–1.21.11 的共用畫面）。

### 七、安裝

先刪掉舊版 JAR，每個遊戲實例只留一顆與你的 Minecraft 版本、載入器完全對應的 1.4 JAR；Fabric 另需對應版本的 Fabric API。除了 **Fabric 1.13.2 補上指示器**之外，`1.4` 與 `1.4-beta5` 的 JAR 只差版本號字串——**1.13.2 的玩家請更新**，其餘已在 beta5 的不必急著換。

### 八、已知限制

- **NeoForge 1.20.2 不發布**：`net.neoforged:neoforge:20.2.93` 的 `-userdev.jar` 在 Maven 上確實存在，但它是 ForgeGradle 風格的過渡期產物，`moddev_version=2.0.144` 的 `neoFormRuntimeDependenciesNeoForgeClasses` 期待的是 1.20.5+ 的 NeoForm runtime 結構，因此解析不到。要補這一版得改成獨立建置。
- **Forge／NeoForge 不做版本範圍合併**：FML 不允許同一 JAR 內嵌多套同 `modId` 實作；JiJ 也不會按 Minecraft 版本篩選子 mod，跳過之前就可能因類引用失敗而崩。每個版本各一顆是官方推薦做法。
- **`fabric-1.0-1.8` 不含 1.0.0–1.2.5、1.6.2、1.7.3、1.7.5、1.7.7**：上游 mappings 只發佈帶側別後綴的 feather，或 ploceus 的 version manifest 對不上。這 12 個版本的玩家基數接近 0，補上需要繞開 ploceus 的版本推導。

### 九、驗證

- 48 個目標的發布資產由 `prepare-release` 建置、以 `verify_release_jars.py` 校驗：[run 39593357729](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39593357729)，50/50
- 合併後 `main` 的完整建置（17 平台 + 7 舊版）：[run 39595869553](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39595869553)，30/30、0 skipped
- 舊版目標全跑（4 個 Fabric bundle、`forge-legacy-1.8.9`／`1.12.2`、15 個 NeoForge）：[run 39577304249](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39577304249)，22/22
- Fabric 1.13.2 的指示器：[run 39599742982](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39599742982)（建置步驟 success，產物含 `InGameHudStatusIndicatorMixin.class` 與 mixins.json 條目）
- 本機未執行任何編譯或測試——本專案唯一的建置途徑是 GitHub Actions。
- **尚待實機驗證**：HUD 指示器的遮擋與拖曳手感（含 1.13.2）、SSE 串流、統計與除錯、四個新服務的端到端、離線模型第二次啟動、1.20–1.20.6 拖曳中縮放視窗、NeoForge 26.x 進世界。

## 1.4-beta5 - 2026-10-21

- **設定畫面收斂成共用層，同一份原始碼服務 48 個發布目標**：全倉的 `UniversalTranslatorConfigScreen`、`UniversalTranslatorDiagnosticsScreen`、`UniversalTranslatorLlmConfigScreen` 三個畫面原本有 **106 份定義**，逐對比對後只剩 56 份；`platforms/` 底下的 `.java` 由 490 檔降到 406 檔，本次 264 個檔案 `+1,715 / −39,884`（淨刪 38,169 行）。做法一律是「把世代差異抽成基底類別或轉接器、畫面本體只留一份」，沒有放寬任何行為。逐家族結果：
  - **Fabric 1.0–1.12**：兩個 Ornithe bundle 的設定畫面合成 `platforms/fabric/1.0-1.12/shared/screens`，三處 API 分歧（`TextFieldWidget` 的 `int id` 參數、`mouseDragged` 要到 1.7.10 才出現、翻譯入口 `OrnitheClientAccess.tr` 對 `I18n.translate`）留在各 bundle 自己的 `UniversalTranslatorConfigScreenBase`。順手刪掉 1.0-1.8 那份裡沒有任何呼叫點的 `private ButtonWidget button(int id)`——它依賴 1.8 之後就沒有的 `ButtonWidget.id` 欄位，本來也不可能進共用檔。
  - **Fabric 1.13**：Ornithe（1.13.0／1.13.1）與 legacy（1.13.2）兩條建置路徑先共用 10 個逐位元相同的檔案（`FabricConfig`、`TitleScreenMixin`、`RenderedTextBridge`、`TranslationRenderContext` 與 6 個語言檔，−1,940 行），三個畫面再合成 `1.13/shared/screens`；`TextRenderer` 的套件路徑與 `drawString`／`drawWithShadow` 的方法名差異收進兩個 19／18 行的基底（淨刪約 2,000 行）。
  - **Fabric 1.14／1.15**：兩棵 family 各 22 個檔案，其中 21 個逐位元相同，搬到 `family/1.14-1.15-common`，兩邊各只留真正不同的 `InGameHudStatusIndicatorMixin`（−3,660 行）。
  - **Fabric 1.16–1.18.2**：11 個版本原本帶 5 份、9,775 行的畫面副本，現在是 `legacy/shared/screens/1.16-1.18` 一份加五個世代基底；三類差異（`addDrawableChild` 的泛型界、`openScreen` 對 `setScreen`、`onClose`＋`isPauseScreen` 對 `close`＋`shouldPause`）由基底承接，共用畫面只透過 `openScreen`／`onBack`／`pausesGame` 動作（淨刪 7,648 行）。同時刪掉 `family/1.17-1.18` 這個**死層**：`sourceLayers` 沒有任何版本引用它，全倉也搜不到那個字串，6 個檔案 1,892 行純浪費。
  - **Fabric 1.19**：1.19～1.19.4 五個版本的三個畫面收成一份（`+103 / −1,968`），世代差異放在 `screen-base/1.19-1.19.2` 與 `screen-base/1.19.3-1.19.4` 兩個基底。1.19.3 把 `ButtonWidget` 建構子的 `TooltipSupplier` 換成 `NarrationSupplier`、六參數版本消失，所以另寫一份 45 行 shim，`super` 走七參數並傳 `DEFAULT_NARRATION_SUPPLIER`。
  - **Fabric 1.20.x／1.21**：1.20 到 1.20.6 與 1.21 到 1.21.11 共用 `1.21/shared/screens/1.20.1-1.21.11`，沿用 1.21 已抽好的輸入 hook（`input/pre-1.21.9` 與 `input/1.21.9-plus`）。重複的三個畫面由 9 份降到 8 份。
  - **Fabric 26.x**：26.2 與 26.3 先共用 6 個逐位元相同的檔案（−2,488 行），再把 26.1 併進來共用三個畫面；`setScreen` 在 26.2 被移到 `Minecraft#gui`，用 19 行的 `FabricScreenOpener`（兩個世代各一份）承接 5 個呼叫點。26.x 樹由 6,008 行降到 4,157 行。
  - **Forge 1.18.2–1.21.11**：`UniversalTranslatorScreens`（1,817 行）合成一份，兩個接縫各自按世代實作——`ButtonSpec`（1.18.2／1.19.2 走 `new Button`，1.20.1 以後走 `Button.builder`）與 `ForgeScreenText`（1.18.2 走 `TextComponent`、1.19.2 走 `Component.literal`、1.20.1 以後再加上 `setHint`）。Forge 側的 `UniversalTranslatorScreens` 由 5 份 9,073 行降到 2 份。
  - **Forge 1.21**：相鄰 family 之間抽出 `runtime/1.21-1.21.8`（`ForgeTranslationRuntime` 加設定畫面，545 行）與 `draw-context/1.21.6-1.21.11`（`DrawContextMixin`，54 行），三個 family 依 `family` 條件吃不同層（−599 行）。
  - **Forge 1.16.5 維持自己一份**：`ITextComponent`／`MatrixStack`／`TextFieldWidget` 與 1.18 以後的 `Component`／`PoseStack`／`EditBox` 是兩個世代，加上 `net.minecraft.client.gui.widget` 對 `gui.components` 的套件搬移，Java 沒有型別別名可以抹平。
- **NeoForge 改為座標驅動，19 個版本目錄只剩座標與 `META-INF/*.toml`**：`platforms/neoforge` 的 `.java` 由 38 檔降到 14 檔，`sourceSets`、資源與編譯設定集中在單一 `platforms/neoforge/shared.gradle`；`entrypoints/` 依真實 API 差異分 7 層（`1.20.2-1.20.4`、`1.20.6`、`1.21-1.21.1`、`1.21.2-1.21.8`、`1.21.9-1.21.11`、`26.1-26.1.2`、`26.2`），`metadata/` 只有 4 層 mixin 設定（`1.20-1.20.4`、`1.20.6`、`1.21`、`26.x`）。common API、版本 family、語言檔與 `pack.mcmeta` 直接指向對應的 `platforms/forge/` 目錄，不再保留鏡像副本（−3,199 行）。19×2 個 entrypoint 與 19 份 mixin 設定逐位元組核對過，`archivesName`、`options.release`、`packFormat`／`resourcePackFormat`、`jar_dir` 全部不變。
- **建置期驗證器加固**：`validateSharedPlatformLayouts` 新增 9 條 include，NeoForge 版本目錄裡再出現 `.java`、`*.mixins.json` 或 `assets/` 會在設定階段直接失敗；新增 `validateNeoForgeModuleCoordinates`（掛進 `check`），檢查每個座標都解析得到目錄、版本號與目錄一致，並拿 Forge 樹自己的版本對應表交叉驗證宣告的 Forge 層（`forge/1.21` 的 `versionFamilies`、`forge/26.x` 與 `forge/modern` 的 `sourceLayers` 三種格式都解析；1.21.2 不在 Forge 表內，用版本區間回退）。
- **收斂過程中修掉的五類世代錯配**（都是 CI 才暴露的編譯失敗，beta4 的產物沒有這些問題）：
  - **1.19.3 的靜態方法遮蔽**：1.19.3 起原版 `ButtonWidget` 有 `static builder(Text, PressAction)`，子類別宣告同名同參數、卻回傳自家 `Builder` 的靜態方法構成非法隱藏。兩種 shim 一律改名為 `of(...)`，共用畫面的 50 處呼叫跟著改；兩個 `TitleScreenMixin` 不受影響（顯式 import 優先）。
  - **Forge 1.18.2／1.19.2 的兩個世代錯配**：`TextComponent` 只到 1.18.2（1.19 起是 `Component.literal`／`Component.translatable`），`GuiGraphics` 是 1.20 以後（1.18.2／1.19.2 的 `render` 參數是 `PoseStack`）。共用基底裡那個 `render(GuiGraphics, ...)` 覆寫改成 `protected final renderModelListOverlay(int mouseX, int mouseY)`，由四個具體畫面在 `super.render` 之後自己呼叫，繪製位置不變。
  - **NeoForge 找不到 Forge 的新層**：畫面檔案搬走後，NeoForge 1.21 的 12 個版本、1.20.2／1.20.4／1.20.6 與 1.20.1 共 16 個 `build.gradle` 少了 `srcDir`，PR 上有 4 個 job 紅燈（`cannot find symbol`）；另外 1.21 線的 `runtime` 與 `draw-context` 兩層在解衝突時掉了，`neoforge-1.21.1`／`1.21.3` 回報 34 個 `cannot find symbol`。現在 `platforms/neoforge/shared.gradle` 照抄 `forge/1.21/shared.gradle` 的 family 條件，並加上與其他層一致的存在性檢查（目錄不在就讓設定階段直接失敗）。
  - **NeoForge 26.x 誤吃 1.18.2–1.21.11 的共用畫面**：`platforms/neoforge/shared.gradle` 原本對**每個** NeoForge 模組都掛上 `forge/shared/screens/1.18.2-1.21.11`，但 26.x 的 Forge 樹自己就有三個畫面（`forge/26.x/shared/api/26.1-26.1.2`、`26.2`），而且 Minecraft 26.x 把 `setScreen` 從 `Minecraft` 移到 `Minecraft#gui`——1.21.11 的副本在 26.x 上編不過。4 個 26.x NeoForge 目標全部失敗：`cannot find symbol: setScreen`（4 處）與 `UniversalTranslatorConfigScreenBase cannot be converted to UniversalTranslatorConfigScreen`。這個錯誤在 PR 路徑上抓不到（`build.yml` 不含 26.x NeoForge），而先前那次 `legacy-targets` 因為只指定了部分 `targets`，26.x 的建置步驟被條件略過、job 仍回報 success；是 `prepare-release` 第一次真正編譯全部 48 個目標時才暴露（[run 39589563963](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39589563963)）。現在只對 1.20／1.21 樹掛那兩個畫面層，26.x 用自己 `api/` 底下的那份；修正後以 `-f targets=neoforge-26.1,neoforge-26.1.1,neoforge-26.1.2,neoforge-26.2` 重跑，4 個目標的建置步驟都是 success（[run 39590910832](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39590910832)）。
- **唯一的使用者可見變化：Fabric 1.20–1.20.6 拖曳中縮放視窗不再卡住把手**：1.21 的 `init()` 尾端有 `hudDragging = false;`，1.20.x 沒有，而 `init()` 在視窗縮放時會重跑。共用畫面之後 1.20 到 1.20.6 一併得到這個修正——這是本次唯一刻意保留的行為差異；其餘 48 個目標的畫面行為、譯文、顏色與座標都逐項對照過，與 beta4 相同。
- **文件**：`docs/Zh-tw/ARCHITECTURE.md` 補上 NeoForge 座標層的說明（版本目錄只放座標、`shared/` 只放 NeoForge 真正獨有的東西、驗證任務名）；`AGENTS.md` 記下 `main.refmap.json` 的 key 順序不穩定（ForgeGradle 用 `HashMap` 迭代產生，長度、行數、內容都一樣但位元組不同），所以整顆 JAR 的位元組比對在有 refmap 時不能當唯一回歸判準。

**驗證**

- 收斂分兩條分支、各自以 PR 經 GitHub Actions 驗證——這是唯一允許的建置途徑，本機未執行任何編譯或測試：
  - Fabric／Forge 世代收斂（分支 `refactor/fabric-26x-shared-layers`，−13,051 行，12 個產物位元組相同）：[run 39570433222](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39570433222)，30/30、0 skipped
  - 該分支合併進 `main`：[run 39573339371](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39573339371)
  - NeoForge 座標化（分支 `refactor/neoforge-shared-layers`）：[run 39575115709](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39575115709)，30/30；前一次 [run 39573994322](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39573994322) 紅在 `neoforge-1.21.1`／`neoforge-1.21.3`，補回兩層後轉綠
  - 合併後 `main` 的完整驗證（17 個平台目標 + 7 個舊版目標，`cd66d3e2`）：[run 39576043476](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39576043476)，30/30
  - 舊版目標全跑（4 個 Fabric bundle、`forge-legacy-1.8.9`／`1.12.2`、15 個 NeoForge）：[run 39577304249](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/39577304249)，22/22
- **發布**：`gradle.properties` 的 `mod_version`、`core/UserAgent.java`（對外請求版本號的唯一來源）、四份 README 與三語文件、`website/app/page.tsx` 以及 `publish-release.yml` 的 `expected` 陣列都在同一次變更裡升到 `1.4-beta5`。`prepare-release` 產生的 `downloads/1.4-beta5`（48 顆目標 JAR 加 `SHA256SUMS.txt`）由 `release/prepare-1.4-beta5` 帶進 `main`，合併後 `publish-release` 建立 `v1.4-beta5`；版本號含 `-`，因此標記為 prerelease，並縮減成 31 顆可直接安裝 JAR（加 checksum 共 32 個資產）。
- **需要遊戲內實測**（CI 無法覆蓋）：48 個目標逐一開啟設定畫面，確認四個分頁的排版、拖曳與選單、LLM 模型清單的點擊與輸入在收斂後仍正常；Fabric 1.20–1.20.6 在拖曳中縮放視窗的行為。

## 1.4-beta4 - 2026-10-19

- **批次翻譯改用 JSON 協定（以輸入行號為鍵），並保留編號清單後備**：原本的「編號清單」協定有兩個結構性漏洞——譯文本身以數字開頭（例如 `3 apples`）會被當成下一筆，譯文裡有換行也會被當成新的一筆。改成 `{"1": "...", "2": "..."}` 之後兩個問題同時消失，多行文字也第一次能進批次。回覆逐鍵驗證：缺鍵、空值或值不是字串只留一個洞，其餘照收，多餘的鍵忽略；少一筆只補那一筆（走單筆路徑），不再整批重送。模型不吐 JSON 或服務不支援輸出格式時，退回編號清單解析（現在允許缺號，套用同一套逐鍵後備）。OpenAI／Azure 用 `response_format`、Gemini 宣告 `responseMimeType`、Claude 宣告 prefill；端點以 400 拒絕 `response_format` 時重試一次不帶該欄位，之後整個工作階段不再送。
- **推理模型的完成額度提高到 16384 並記住端點上限**：原本只有 2048，模型把額度全花在思考上、還沒寫出譯文就被截斷，而且每一行都要先試小額度再重試一次。現在第一次遇到「只有 reasoning 內容、沒有譯文」就直接以 16384 起算；端點以 4xx 拒絕該額度時記下已知可接受的上限（2048）並如實回報，不會讓整行失敗，也不會每一行重複被拒。`max_tokens` 是上限而非預留量，模型提早停止沒有額外成本。
- **併發數與批次現在可以自己設定**：新增 `translation-workers`（1–16，預設 4）、`batch-size`（1–16，預設 8；1 = 不批次）、`batch-window-ms`（0–500，預設 30）。超範圍或無法解析一律夾到範圍內，不讓翻譯失敗；診斷包會輸出實際生效值與被夾到的原因。離線 llama.cpp 永遠 1 個 worker、`batch-size` 1，不受設定影響。引擎分頁新增「併發數」「批次大小」兩個循環按鈕，覆蓋 28 個設定畫面；併發數在儲存設定時重建翻譯工作階段即生效，不需要重開遊戲。
- **傳送中的翻譯邊生成邊顯示（SSE 串流）**：新增 `stream-outgoing` 設定（預設開啟）。翻譯進行中在 HUD 指示器旁顯示累積譯文，請求結束即清除；部分文字永不寫入快取，只有通過驗證的最終結果才進快取。非串流端點自動退回既有路徑（回應不是 `text/event-stream`，或端點以不可重試的 4xx 拒絕 `stream`），每個端點只多付一次探測成本。
- **翻譯品質模式 `fast` / `standard` / `high`**：新增 `translation-quality` 設定（預設 `standard`），只改系統提示詞——`temperature`、`max_tokens` 計算、推理額度升級、批次協定與串流行為全部不變。`standard` 逐字元等同原本送出的提示詞，因此預設設定送出的位元組與改動前完全一致。提示詞非預設時 provider id 會附加簽章，讓快取鍵跟著提示詞走；預設設定不附加，既有磁碟快取不失效。
- **自訂系統提示詞**：新增 `custom-system-prompt`（預設空字串）。值非空時完全取代內建提示詞，三種品質模式都適用；支援 `{target}`、`{source}`、`{kind}`、`{mode}` 佔位符，未列出的 `{name}` 原樣保留。無論自訂內容為何，結尾一律附加固定要求（只輸出譯文、每個輸入行對應一個輸出行且順序一致），因此無法藉此關閉受保護文字的還原或逐行對齊。
- **新增原生 DeepL／Gemini／Claude／Azure OpenAI 服務**：既有 16 個服務的建構、請求和快取鍵都未變動。DeepL 用表單 POST 與 `DeepL-Auth-Key`，目標語言轉為大寫區域碼（`ZH-HANT`／`ZH-HANS`），因沒有系統提示詞所以品質模式對它無效；Gemini 用 `x-goog-api-key` 與 `systemInstruction`，支援 `:streamGenerateContent?alt=sse`；Claude 用 Messages 介面與 `anthropic-version`，系統提示詞放在頂層 `system`；Azure OpenAI 組合 `{endpoint}/openai/deployments/{deployment}/chat/completions?api-version=...`，憑證走 `api-key` 標頭。設定頁的「測試連線」改為依服務分派，不再一律送出 OpenAI 聊天請求；Gemini 與 Claude 可抓取模型清單。
- **翻譯統計面板與除錯模式**：新增 `config/universal-translator-stats.properties`（請求、成功、失敗原因分類、快取命中率、平均與 p95 延遲、輸入／輸出 Token，以及每個服務各自的計數），讀檔一次、背景每 60 秒寫一次、結束時再寫一次，讀寫失敗一律吞掉，絕不影響翻譯。新增 `debug-log` 設定（預設關閉）與 `config/universal-translator-debug.log`，記錄重試、退避、串流事件、快取決策與失敗原因，金鑰與端點先清洗（含 `x-goog-api-key`、`aliyun-access-key-id`、`DeepL-Auth-Key` 這類名稱與裸的長 base64），端點只留主機名稱，檔案達 2 MB 自動輪替。另新增「匯出診斷包」，在 `config/` 產生含環境、診斷、清洗後設定與除錯記錄的 zip。
- **診斷畫面與引擎分頁在全部 28 個設定畫面完整覆蓋**：品質模式、自訂提示詞、統計頁切換與重設、除錯模式開關、診斷包匯出全部到位，各變體沿用自己既有的 widget 與繪製 API。品質模式與自訂提示詞位於引擎分頁，統計與除錯控制留在診斷畫面。
- **修正列表項目符號被改寫與隨之的樣式位移**：行首的裝飾符號（Unicode 類別 `\p{S}`／`\p{P}`，例如 `•` `◆` `▪` `▸` `»`）連同其後的空白一律保護，不再送給模型；模型不會再把 `•` 換成 `◆`，也就不會因為字元寬度不同而讓顏色看起來跑到別的字上。兩個 `Pattern.compile` 加上 `Pattern.MULTILINE`，讓行首錨點在每一行都生效。
- **修正計分板／Tab 行的顏色在翻譯後變白**：顏色不在元件根節點、而在子元件上時（隊伍前綴／後綴，以及伺服器以巢狀結構送來的元件），bridge 原本會退回「整行攤平成一個 literal」的路徑，而那個 literal 只帶根節點的樣式，顏色因此遺失；未經翻譯的行直接回傳原元件，所以顏色看起來完全正常。10 份 `RenderedTextBridge` 改為遞迴收集整棵元件樹的可視葉節點與各自的樣式（新增 `collectStyledLeaves`），並新增 `TranslationStyleRuns.shouldRebuildRuns(List<Run>, Object)`：單一 run 的樣式與根節點不同時也必須逐 run 重建。單一 run 仍是單一翻譯單位，送給模型的請求數不變。
- **翻譯文字顏色的預設值由 `aqua` 改為 `original`**：`translated-text-color` 的預設原本是 `aqua`，而顏色不在字串本身、來自隊伍或元件的行（例如計分板標籤）會被整片塗成青色。13 個設定檔（Fabric 9、Forge 4）的讀取預設與寫入預設都改成 `original`，三語系 USER_GUIDE 的範例設定同步更新；玩家自己選過的顏色不受影響。
- **補上 Fabric 1.14–1.15.2 的介面語言檔**：這個家族（8 個發佈目標）原本完全沒有 `assets/universal_translator/lang/`，所有畫面標籤——包含品質模式、併發數、批次大小、統計與除錯模式等新控制項——在遊戲內都顯示原始鍵名。現在補上 `en_us`／`zh_cn`／`zh_tw` 三份，鍵集合與該家族程式碼實際引用的鍵一一對應。

## 1.4-beta3 - 2026-10-09

- **批量翻译：单行文字合并成一次请求**：同一批渲染帧内到达的单行文字会先收集 30 毫秒，最多 8 句合并成一次请求送出，请求数从「每行一次」降为「每批一次」。回复必须每个编号各出现一次才采用；编号重复、缺漏、多出未编号的行，或任何一行解析失败，就整批退回逐行请求，不会把译文接到错误的行上。批次以「目标语言＋文本种类＋来源语言」分组。多行文本（本身含换行）与离线 llama.cpp 路径维持单笔请求——离线服务器的 context 只有 1024 tokens，一次只服务一个请求。
- **推理模型的完成额度提高到 16384 并记住上限**：原本只有 2048，模型把额度全花在思考上、还没写出译文就被截断，而且每一行都要先试小额再重试一次。现在第一次遇到「只有 reasoning 内容、没有译文」就直接以 16384 起算；端点以 4xx 拒绝该额度时记下已知可接受的上限（2048）并如实回报，不会让整行失败，也不会每一行重复被拒。`max_tokens` 是上限而非保留量，模型提早停止没有额外成本。
- **托管服务的并行数 2 → 4**：离线维持 1。速率限制是「预约时段」（每 60 毫秒一个 slot、睡眠在锁外），worker 数才是真正的并发上限，2 个对动辄数秒的推理模型就是硬性天花板。
- **修正列表项目符号被改写与随之的样式位移**：行首的装饰符号（Unicode 类别 `\p{S}`／`\p{P}`，例如 `•` `◆` `▪` `▸` `»`）连同其后的空白一律保护，不再送给模型；模型不会再把 `•` 换成 `◆`，也就不会因为字符宽度不同而让颜色看起来跑到别的字上。两个 `Pattern.compile` 加上 `Pattern.MULTILINE`，让行首锚点在每一行都生效。
- **修正计分板／Tab 行的颜色在翻译后变白**：颜色不在组件根节点、而在子组件上时（队伍前缀／后缀，以及服务器以嵌套结构送来的组件），bridge 原本会退回「整行摊平成一个 literal」的路径，而那个 literal 只带根节点的样式，颜色因此遗失；未经翻译的行直接返回原组件，所以颜色看起来完全正常。10 份 `RenderedTextBridge` 改为递归收集整棵组件树的可视叶节点与各自的样式（新增 `collectStyledLeaves`），并新增 `TranslationStyleRuns.shouldRebuildRuns(List<Run>, Object)`：单一 run 的样式与根节点不同时也必须逐 run 重建。单一 run 仍是单一翻译单位，送给模型的请求数不变。
- **翻译文字颜色的默认值由 `aqua` 改为 `original`**：`translated-text-color` 的预设原本是 `aqua`，而颜色不在字符串本身、来自队伍或组件的行（例如计分板标签）会被整片涂成青色。13 个配置文件（Fabric 9、Forge 4）的读取预设与写入预设都改成 `original`，三语系 USER_GUIDE 的示例设置同步更新；玩家自己选过的颜色不受影响。


## 1.4-beta2 - 2026-10-08

- **設定畫面的「引擎」分頁全面重做，涵蓋所有 48 個平台目標**：服務類型決定顯示哪些欄位，不再出現與所選服務無關的輸入框。
  - **修正誤導欄位**：選 DeepSeek 等 LLM 服務時，畫面不再顯示 LibreTranslate 的 `127.0.0.1:5000/translate` 端點欄位；該欄位只在選 LibreTranslate 時出現。
  - **LLM 摘要一目了然**：直接顯示目前端點與金鑰是否已設定，不必進入子畫面確認。
  - **模型列與「獲取模型列表」**：主畫面就能看到目前模型，並可一鍵抓取服務端提供的模型清單、點選套用。
  - **新增「測試連線」**：LLM 會實際打一次 chat 端點（與翻譯相同的請求格式）並要求回應是帶 `choices` 的 JSON；LibreTranslate 檢查 `/languages`；其餘服務檢查簽名欄位是否齊全。測試在背景執行緒進行，不會卡住畫面。
  - **版面置中**：引擎分頁的控件在分頁列與儲存列之間垂直置中，不再擠在上半部。

- **翻譯失敗的訊息會說出真正的原因**：過去所有失敗都只顯示一句籠統訊息，現在會轉述服務端實際回覆的內容。
  - **非 JSON 回應**：附上回應開頭 60 字元，例如 `Invalid JSON value (body starts with: "<!doctype html>…")`。
  - **服務端自己的錯誤**：轉發站以 HTTP 200 回傳自己的錯誤物件時，直接顯示它說的內容（額度不足、令牌無效、模型不存在…）。
  - **端點網址自動補齊**：填寫轉發站公告的 `https://host/v1` 這類基底網址時，會自動補上 `/chat/completions`；帶自訂路徑（如 Azure 的 api-version）則維持原樣。
  - **推理模型可用**：模型只回傳推理內容而沒有譯文時，會自動以最大額度重試一次；仍失敗才回報並說明原因。

- **修正設定畫面在部分版本一開啟就崩潰**：Fabric 1.16–1.20.1 的 HUD 分頁按鈕只被宣告與使用、從未被建立，導致開啟設定畫面時發生 `NullPointerException`。現在補上按鈕，HUD 分頁在這些版本也能正常進入。


## 1.4-beta - 2026-10-07

- **新增 HUD 翻译状态指示器，7 项全部可自定义**：常驻显示翻译是否开启，并在设置界面新增独立的 🌐 HUD 分页调整全部选项。
  - **开关与位置**：指示器总开关，四角定位（左上／右上／左下／右下）。
  - **大小与边距**：尺寸与边距各自独立可调，配置档写入时会被夹在允许区间内。
  - **颜色**：翻译开启时为可配置的实心方块；翻译关闭时为红色空心框——形状与颜色双重区分，色盲玩家也能分辨。
  - **显示内容**：圆点、目标语言、当前服务商、翻译中提示，四选一（纯圆点模式不绘制文字）。
  - **显示时机**：始终显示、仅翻译中显示、仅停用翻译时显示。
  - **拖拽定位**：在 HUD 分页内直接拖动指示器，偏移量写入配置；旁边有迷你屏幕预览，位置在所有平台上一致。
  - **覆盖全部 8 个平台家族**：Fabric 1.0–1.8、1.8–1.12、1.13（Ornithe 1.13／1.13.1）、1.14–1.15、1.16–1.20；Forge 1.16.5–1.20.1、1.8.9／1.12.2；以及共用 Forge 源码的 NeoForge 目标。其中 Fabric 1.0–1.8、1.8–1.12、1.13 与 Forge 1.8.9／1.12.2 原本没有任何 HUD 挂勾，本次逐一新建；Forge 1.8.9／1.12.2 改用 `RenderGameOverlayEvent`，不需要 mixin。
- **新增 Forge／NeoForge 执行期状态与离线模型下载进度通知**：行为比照 Fabric——状态进 Action Bar，失败进聊天并 60 秒去重。
- **修复四项翻译缺陷**：
  - Forge 1.21.x／NeoForge 1.21.x 的自有设置与诊断画面被机翻（把 26.x 的判定移植到三个 family，涵盖 Forge 11 个、NeoForge 12 个版本）；
  - 模组自有消息被再翻译——原本只认带方括号的字面值，繁中「MC 自动翻译工具：…」等漏网，改为语言无关的名称比对；
  - in-flight 去重键用 `System.identityHashCode`，而玩家名快照每 5 秒换新实例，导致去重失效、同一段文字重复送出请求（付费 API 重复计费），改用内容签名；
  - 多色 Text 元件翻译后只保留第一段样式，颜色、粗体与点击事件丢失，改为逐段重建。
- **性能优化**：以下按类别列出。所有改动都只是成本搬移或型别替换，没有放宽任何行为语义。

  **一、热路径（每帧或每次渲染都会跑到）**

  | 项目 | 原本 | 改后 |
  | --- | --- | --- |
  | `RecentUserText.shouldPreserve` | 每帧产生约 896 个临时字符串（逐次串接前缀比对） | 在 `remember()` 预存 7 种「前缀＋文字」形式，比对时不再配置字符串，临时字符串降为 0。刻意保留独立的 `equals` 检查、不折进后缀数组，否则 `"Server says hello world"` 会被误判命中 |
  | 玩家名快照去重（18 个平台 runtime） | `List.contains`，每 5 秒重建一次，n=1000 时约 5×10⁵ 次 `equals`（O(n²)），大型服务器会出现周期性卡顿 | 改用 `LinkedHashSet`（O(n)）。插入顺序、`MAX_PROTECTED_PLAYER_NAMES` 上限、`length() <= 255` 守门与 `synchronized` 范围全部不变 |
  | `LanguageHeuristics.shouldTranslate` | 每个字符串都要 `toLowerCase` ＋ 26 个片段 ＋ 3 个标记 ＋ regex，并以 `Character.UnicodeBlock.of` 判断汉字 | 先数字母，`letters == 0` 直接返回（`"123 / 456"` 不再付出上述成本）；汉字判断改为精确码点区间（已对 JDK 21 `src.zip` 的 `blockStarts` 核对 3400／4E00／F900） |
  | `CustomHttpJsonTranslationProvider.id()` | render thread 每个 draw 都对最多 64 KiB 的样版重算 SHA-256 | 改在建构子算一次。`id` 字符串逐字不变，既有磁盘快取不失效 |
  | `RenderTranslationSession.lookup` | 先跑语言启发式，再查 session 内快取 | 快取探测移到启发式之前。两者等价的理由：该快取唯一的写入点在启发式通过之后，`targetLanguage` 是 session 的 `final` 栏位，且 `shouldTranslate` 是 `(text, targetLanguage)` 的纯函数，所以启发式会拒绝的字符串不可能有快取条目 |

  **二、网络与磁盘**

  | 项目 | 原本 | 改后 |
  | --- | --- | --- |
  | HTTP 连线 | 每个请求结束后 `disconnect()` | 成功路径不再 `disconnect()`，socket 回到连线池，省下每个请求一次 TCP＋TLS 握手。3xx 刻意保留 `disconnect()`：`followRedirects=false` 时 JDK 的 `getErrorStream()` 对 3xx 回 `null`，body 未被消费，不断线无法保证还池 |
  | `ProtectedText` 正则 | 每次 `parse` 重新编译一条最多 1000 条 alternative 的正则，而来源是每 5 秒才变一次的玩家名快照 | 以 `(内容签章, preserveHanText, literals)` 为键的 4 槽有界快取。签章只用于快速排除，正确性由 `List.equals` 保证——签章碰撞不可能回传用不同 literals 编出的 Pattern。编译在锁内进行，一次快照变更只编一次，不是每个 worker 各编一次 |
  | 磁盘快取落盘 | 每一次 `put` 都复制整个 map（上限 10,000 笔）并重写整份文件 | 单一写者＋dirty 旗标（事件驱动，非计时去抖动）。第一个 `put` 仍同步写完才返回；另加 revision 守卫，避免 `clear()` 期间的 in-flight flush 把已删条目写回去，例外时复位旗标避免写入永久停止 |
  | 磁盘快取读取 | 整档同步读取发生在客户端执行绪 | 延迟载入：第一次 `get`／`put`／`size` 才读，且发生在 worker 上 |
  | 离线模型验证 | 每次启动都对数百 MB～GB 的模型重算全档 SHA-256 | 把「已通过全档 SHA-256」的结论写成模型旁的 `.verified` sidecar（大小＋mtime＋期望摘要＋版本化 header）。任何一项不符、读不到、格式错或截断，一律回退全档杂凑；`VerifiedDownloader.sha256` 仍是唯一真实来源。写入是 best-effort，写不进去只会让下次重算 |
  | 429 `Retry-After` | 读了标头但没有使用 | 真正采用：`wait = min(max(backoff, retryAfter), 30 秒)`（只支援 delta-seconds，HTTP-date 视为未知） |

  **三、渲染与切换**

  | 项目 | 原本 | 改后 |
  | --- | --- | --- |
  | 渲染快取淘汰 | 满 4096 笔时整张 `clear()`，导致整个画面同时退回原文、接下来数十帧全部重新翻译 | 沿用同档既有的 `renderedOutputOrder` ＋ `evictOldest`，一次淘汰 512 笔（`MAX/8`），且只在首次插入时入列 |
  | pending 期限 | 180 秒 | 40 分钟。原本的 180 秒短于 provider 可配置的最坏总耗时（`5 × (60s connect + 300s read + 60s 限流) + 3s 退避 ≈ 35 分`），仍在正常重试中的请求会被误判为废弃而回收 |
  | 按 F8／保存设置 | 在客户端 tick 执行绪上先 `shutdown()` 再建新的，而 `shutdown()` → `close()` → `awaitTermination(5 秒)` 会等 worker 做完当下的翻译 | 改为「先建 → 再换 → 背景关旧」：旧 session 一路服务到新的建好；建构失败时旧 session 完好无损；`awaitTermination` 移到背景 daemon。切换期间没有翻译空窗，连续切换最多只有一条 reaper 执行绪 |
  | 建置失败清理 | 建置阶段抛例外时，已建立的 provider 被丢弃（泄漏，含 `llama-server` 子行程） | 建置阶段包上清理：失败时用既有的 `instanceof AutoCloseable` 惯例 `close()` 已建好的 provider，并用 `addSuppressed` 保留清理失败，最后仍抛出原始例外 |
  | 速率限制睡眠 | 睡在 monitor 上（`ResilientTranslationProvider`、`TencentHunyuanProvider`）——另一条 worker 会卡在不可中断的等待，使 `close()` 的 5 秒 `awaitTermination` 逾时后仍关闭 provider | 改为「锁内原子预约＋锁外睡眠＋醒后重检」。速率上限与 slot 序列不变 |

  **三项行为取舍（使用者可能察觉）**

  - **快取档损毁或不可读时改为静默退化成空快取**（原本建构子会抛 `IOException`，让平台回滚到上一份设定并把错误往上报）。取舍理由是不让游戏起不来，代价是重新翻译；若每次 `cache.get` 都重试读档，等于把磁盘 I/O 放回翻译热路径。
  - **`.verified` 快取可被同时伪造大小与 mtime（`touch -r`）绕过**。这是所有 mtime 型快取的固有取舍；能写入该目录者本来就能替换被执行的引擎与 JAR。
  - **磁盘快取在 flush 进行中时进来的 `put` 只存在记忆体**，硬杀或断电会遗失「一次 flush 视窗内的那些」（实务上数笔到数十笔，硬上限 10,000 笔）；正常关闭不遗失。
- **对外请求的版本号收敛为单一来源**：原本有两份，其中 `VerifiedDownloader` 停在 `1.1`，也就是每次下载模型都对外宣告一个三版前的版本号。现在统一由 `UserAgent.VALUE` 提供，本版为 `MCAutoTranslationTool/1.4`。
- **发布目标由 33 个增至 48 个**：新增 15 个从未出货的 NeoForge 目标（1.20.4、1.20.6、1.21、1.21.2、1.21.4～1.21.10、26.1、26.1.1、26.1.2、26.2），包含 NeoForge 26.x 全线。NeoForge 1.20.2 因为 `neoFormRuntimeDependenciesNeoForgeClasses` 解析不到依赖而不发布。可安装 JAR 由 16 个增至 **31 个**，Release 资产由 17 个增至 **32 个**。过程中修好三个只有实际建置才会暴露的问题：26.x 的 toolchain 清单漏了 `platform-neoforge-26.`（`release version 25 not supported`）、26.x 的 `neoforge.mods.toml` 少了 `modLoader` 与 `loaderVersion`（建置成功但验证器挡下）。
- **Fabric 1.16 补回 1.16.0～1.16.4**：原本发布目标指向单一版本子专案，导致已发布的 `fabric-all.jar` 版本清单从 `1.15.2` 直接跳到 `1.16.5`，**这五个版本的玩家装了会载入失败**。已改用涵盖 1.16～1.16.5 的 bundle。
- **仓库与文件链接改用目前的帐号名称** `TWJohnJohn20116`（原本的旧名称仍会转址，但下载链接统一后较不易混淆）。
- **安装说明**：本版所有 31 个安装包版本号均为 1.4。安装前请删除 1.3.11 及更早的 JAR，每个游戏实例只保留一个匹配的 JAR。

**已知限制**

- **Fabric 1.13.2 没有指示器**：该版本线使用 yarn 1.13.2+build.604，缺少 `net.minecraft.client.Window`、`MinecraftClient.getWindow()` 与 `TextRenderer.getWidth(String)`，无法建立 HUD 挂勾。设置层、语言键与设置画面在该版本可正常使用，只是看不到指示器本身。Fabric 1.13／1.13.1（Ornithe）正常。

**验证**

- 本次工作阶段（HUD 指示器与旧平台支援）的每一波都以独立 PR 经 GitHub Actions 验证——这是唯一允许的建置途径，本机未执行任何编译或测试。代表结果：
  - fabric 1.13.x 两层的设置层与指示器：[run 37650905054](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/37650905054)、[run 37653345782](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/37653345782)
  - forge legacy 1.8.9／1.12.2 的指示器：[run 37659127435](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/37659127435)
  - forge legacy 1.8.9／1.12.2 的设置画面：[run 37661731368](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/37661731368)
  - 最后一次 `main` 推送（30/30 通过）：[run 37662932290](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/runs/37662932290)
- 更早的 1.4 批次（运行时通知、四项翻译修正、性能优化、NeoForge 目标扩充）由各自的 PR 验证；本次工作阶段未重新核对它们的执行结果。
- **尚未执行**：`prepare-release` 尚未运行，因此 48 个目标的发布资产与 `verify_release_jars.py` 校验、`SHA256SUMS.txt` 都还没产生。发布前必须先跑这一步。
- **需要游戏内实测**（CI 无法覆盖）：指示器是否遮到原版 HUD 元素、拖拽手感、四个分页在小视窗下的排版；大型服务器下每 5 秒的周期性卡顿是否消失；F8 切换与设置保存是否不再冻结、切换期间译文是否不退回原文；离线翻译第二次启动是否不再卡顿；真实 429 带 `Retry-After` 的等待体感。
## 1.3.11 - 2026-09-23

- **新增支持 Minecraft 26.3（Fabric）**：适配 26.3 全新底层架构（SDL3 / InputConstants 按键系统），移除过往 GLFW 依赖。26.3 已纳入 `fabric-all` 的 26.x 族群，同一个 JAR 自动匹配 26.1、26.1.1、26.1.2、26.2 与 26.3。
- **全版本 4-Tab 现代化设置界面转正**：原本壅塞的 18 按钮双列网格重构为 🌐 常规、🎯 范围、⚡ 引擎、💬 发送四个分页。零外部依赖、纯原生组件渲染，像素级对齐 Minecraft 1.0 至 26.3。离线模式下自适应显示模型切换与下载状态；在线／LLM 模式下动态展开自定义端点；发送翻译未开启时自动禁用目标语言选项。
- **修复全平台共 65 项缺陷**，其中影响最直接的有：
  - 设置界面在所有平台显示原始翻译键名（如 `screen.universal_translator.tab.general`）而非中文标签；
  - Forge 1.21–1.21.5 开启发送翻译后每条聊天重复发送两次；
  - NeoForge 26.2 进入世界即崩溃，NeoForge 1.20.2／1.20.4 完全无法加载；
  - 关闭离线翻译引擎时界面冻结数分钟，关机时可能阻止游戏退出；
  - 渲染异常后翻译永久停止、worker 崩溃后翻译静默停止并持续占用内存；
  - 玩家名、服务器地址、域名与 IP 在部分路径下未被保护即送往翻译服务；
  - 登录后的开放重定向，以及私有网段误判导致 `fda.gov` 等公网域名被允许明文 HTTP。
- **安装包内嵌实现已去重压缩**：`fabric-all.jar` 内嵌子模组改以未压缩格式存储、由外层统一 DEFLATE，跨版本重复的 class 与资源深度去重，体积由 9.22 MB 缩减至约 7.06 MB。
- 更新全部 33 个精确发布目标与 16 个最终安装包的版本号为 1.3.11；更新前请删除 1.3.10 及更早文件，每个游戏实例只保留一个匹配的 JAR。

**验证**

- `translator-core`：编译、单元测试、核心自测、提供商自测全部通过。
- Fabric：1.0–1.8、1.8–1.12、1.13.0/1.13.1/1.13.2、26.1.2/26.2/26.3 编译通过。
- 网站：类型检查通过，7/7 测试通过。
- 发布脚本：36/36 单元测试通过。
- 全部 33 个发布 JAR 通过 metadata、版本一致性、Mixin/refmap 与 SHA-256 校验；16 个最终安装包与 `SHA256SUMS.txt` 校验通过。

## 1.3.11-rc2 - 2026-09-23

修复全平台共 65 项缺陷。以下按严重程度列出。

**严重（导致功能失效或数据错误）**

- **Forge 1.21–1.21.5 聊天消息重复发送**：`outgoingChat` 以 `boolean` 返回值取消事件，但该版本使用的 eventbus 6 会丢弃监听器返回值（仅 eventbus 7 支持）。开启 `translate-outgoing` 后每条聊天会发送两次。已改为 `void` + `event.setCanceled(true)`，与 1.16.5/1.18.2/1.19.2/1.20.1 一致。
- **NeoForge 26.2 无法运行**：客户端代码仍调用 26.1 的 `Gui.getChat()`、`setOverlayMessage()`、`Minecraft.screen`，进入世界后抛出 `NoSuchMethodError`。已移植至 26.2 的 `Gui.hud` API。
- **NeoForge 1.20.2 / 1.20.4 无法加载**：mod 描述档误名为 `neoforge.mods.toml`，但对应的 FML 1.0.16 / 2.0.17 只读取 `META-INF/mods.toml`，导致 mod 完全不被加载。已更名为 `mods.toml`。

**高（安全、崩溃、静默失效）**

- **明文 HTTP 被误放行**：私有网段判断对任何主机做字符串前缀比对，`fda.gov`、`fdroid.org`、`fd00.example.com` 被误判为内网而允许明文传输。已改为真正的 IPv6 字面值解析（`fc00::/7`、`fe80::/10` 位掩码），并修正 `::1` 因括号未剥离而失效的判断。
- **离线翻译引擎关闭时界面冻结数分钟**：`ensureRunning` 以 `synchronized` 持有实例监视器跨越模型下载与 90 秒健康检查轮询，渲染线程调用 `close()` 会长时间卡住，关机挂钩亦可能阻止 JVM 退出。已改为专用锁（持锁期间绝不阻塞等待）。
- **翻译静默停止（内存泄漏）**：worker 抛出 `Error` 时 future 永不完成，待处理条目泄漏，对照表卡在上限 128 后翻译完全停止。已加入超时回收机制。
- **翻译静默停止（样式守卫锁死）**：Forge 与 Fabric 的渲染上下文仅在正常路径弹出，渲染方法抛异常后深度永久滞留，所有 GUI 文本停止翻译。已改为每帧开头防御性重置。
- **聊天格式丢失**：Forge 将带样式的文本扁平化并只套用第一段样式，后续段落的颜色、粗体、点击事件全部丢失。已改为检测多样式时不扁平化。
- **登录后开放重定向**：网站返回路径清洗未在规范化后复查，`/a/..//evil.com` 会变成 `//evil.com`（浏览器视为跨站）。已加入规范化后复查、反斜线拒绝与反复百分号解码检查。
- **发布校验可被绕过**：JAR 路径检查未拦截 Windows 磁盘机前缀与反斜线，`C:/Windows/Temp/evil.txt` 可通过校验。已修复（对 525 个历史压缩包普查，零合法条目受影响）。
- **macOS 离线模型安装失败**：归档符号链接链（`libggml.dylib` → `libggml.0.dylib` → 实际文件）在 Windows 上解压失败。已支持多级链接链解析。

**中（功能异常、配置损坏）**

- 华为云繁中翻译全部失败（语言码大小写不符）。
- 有道翻译多行结果仅保留第一行。
- OpenAI 兼容端点 `max_tokens` 上限过低导致长文被截断。
- 受保护文本（域名、IP）在 Minecraft 格式代码后仍会泄露给翻译服务。
- 翻译输出为空字符串时仍通过校验并污染磁盘缓存。
- 非 LLM 提供商会覆盖其他提供商的 API 设置。
- 诊断日志脱敏不完整，部分形式的密钥可能写入日志。
- 繁体中文地区变体（`zh-Hant-TW` 等）无法正确识别。
- CJK 扩展 A 区文字未被识别为中文。
- 小窗口下设置面板按钮溢出画面。
- 主翻译中断后仍会调用备用服务，可能在关闭后继续外发请求。
- **所有平台的设置界面显示原始翻译键名**：标签使用了从未存在过的语言键，游戏内直接显示 `category.universal_translator.general` 这类字符串。已改用实际存在的键。
- Fabric 1.13 切换提供商时输入框与按钮重叠。
- 发布脚本可能误删整个发布目录（含全部历史版本）。
- 本机发布校验因 Windows 路径问题静默跳过版本比对。
- 构建脚本中 Legacy Forge 路径在目录搬迁后失效。
- 网站社交预览图指向 `localhost`，所有链接预览失效。
- 网站笔记 API 对非字符串输入返回 500，且错误信息泄露内部细节。
- Fabric 1.13 孤立源码树（26 个文件）未接入任何构建路径，其中包含唯一的空指针守卫；已移植守卫后移除死代码。
- Legacy Forge 版本号硬编码为 1.3.8，与构建配置不符。
- Fabric 本地输入守卫在查询失败后永久失效，导致玩家自己的输入被发送翻译。

**低（边界条件与一致性问题）**

- 反射失败被静默吞掉，快捷键切换无任何反馈。
- 服务器地址在特定配置下不再受保护。
- 窗口对象未做空指针检查。
- 归档解压路径异常未拦截，泄露暂存目录信息。
- 网站 worker 中一段永不生效的图片优化分支每次请求抛异常。
- 网站宣称支持 1.16.0–1.16.4，但实际发布包不含这些版本。
- JSON 解析接受非标准空白字符与带符号的转义序列。
- 翻译失败状态判断未去除空白。
- 重入守卫在缓存溢出时被一并清除；重试表清空造成惊群。
- 发布校验对空 mixin 配置形同虚设。

**验证**

- `translator-core`：编译、单元测试、核心自测、提供商自测全部通过。
- Fabric：1.0–1.8、1.8–1.12、1.13.0/1.13.1/1.13.2、26.1.2/26.2/26.3 编译通过。
- 网站：类型检查通过，7/7 测试通过（新增开放重定向测试）。
- 发布脚本：36/36 单元测试通过。

## 1.3.11-rc1 - 2026-09-16

- **新增支援 Minecraft 26.3（Fabric）**：
  - 適配 26.3 全新底層架構（SDL3 / InputConstants 按鍵系統），移除過往 GLFW 依賴。
  - 將 26.3 完整納入 `fabric-26.x` Bundle，提供單一 JAR 自動匹配 26.1、26.1.1、26.1.2、26.2、26.3 五大版本。
- **全版本 4-Tab 現代化設定介面（UI）正式穩定版候選**：
  - 提供 🌐 常規、🎯 範圍、⚡ 引擎、💬 發送 4 分頁清爽排版。
  - 零外部依賴、純原生元件渲染，像素級對齊所有版本（Minecraft 1.0 至 26.3）。
- **更新全部發布目標與安裝包版本號為 1.3.11-rc1**。

## 1.3.11-beta.3 - 2026-09-10

- **全版本游戏内设置界面（UI）彻底重构**：将原本壅塞的 18 按钮双列网格重构为现代化的 4 分页（🌐 常规、🎯 范围、⚡ 引擎、💬 发送）架构。零外部依赖，100% 依托 Minecraft 原生 GUI 组件，带来极致清爽与直观的配置体验。
- **动态情境适配**：离线模式下自适应显示离线模型切换与下载状态；在线/LLM 模式下动态展开专用自定义端点与进阶设置；发送翻译开关未开启时自动连动禁用目标语言选项。
- **项目架构与工程深度整洁化**：
  - 彻底清理孤立的旧版目录与散落脚本，将 Legacy Forge 与 Fabric 微版本全数收归对齐的标准模块路径。
  - 新增 VS Code / Cursor 项目智能折叠与暂存目录过滤，开发体验更纯净。
- **跨平台与版本兼容性增强**：完美兼容 Minecraft 1.0.0 至 26.2 快照（全数 60+ 个版本），针对 26.2 的屏幕调度系统（`minecraft.gui.setScreen`）与 Fabric 1.13 多映射渲染进行专门适配。
- 此为测试版，不取代 1.3.10 正式版。请从 GitHub Pre-release 下载对应 JAR，并先删除该实例中的旧版文件。


- 优化 `fabric-all.jar` 的 Jar-in-Jar 压缩策略：内嵌 45 个子模组改以未压缩格式存储，由外层统一进行 DEFLATE 压缩，使跨版本重复的 class 与资源能够深度去重，安装包体积由 9.22 MB 缩减至约 7.06 MB（缩减约 23%）。
- 继承 1.3.11-beta.1 改进：主界面右上角改为单一「翻译设置」入口，点击后打开完整设置页。
- 此为测试版，不取代 1.3.10 正式版。请从 GitHub Pre-release 下载对应 JAR，并先删除该实例中的旧版文件。

## 1.3.11-beta.1 - 2026-09-09

- 主界面右上角改为单一「翻译设置」入口，点击后打开完整设置页；不再在主界面直接显示翻译总开关、原版界面开关和目标语言三个按钮。
- 此为测试版，不取代 1.3.10 正式版。请从 GitHub Pre-release 下载对应 JAR，并先删除该实例中的旧版文件。

## 1.3.10 - 2026-09-08

- 将 Fabric 1.13（Ornithe 1.13／1.13.1 与 Legacy Fabric 1.13.2）和 1.14–1.15 打入 `fabric-all`；Loader 按游戏版本选择内嵌实现。1.14–1.14.2 仍为无法 remap 的引导实现，完整设置页从 1.14.3 起提供。
- 新增 Forge 1.18.2（Forge 40.2.21、Java 17）正式发布目标。
- 更新全部 33 个精确发布目标与 16 个最终安装包的版本号为 1.3.10；更新前请删除 1.3.9 及更早文件。

## 1.3.9 - 2026-09-08

- 下载页与 README 按加载器分组：Fabric 一个 JAR，Forge／NeoForge 按已验证兼容族群选择，避免一张总表过长。
- 说明 NeoForge／FML 无法像 Fabric Loader 那样在同一 JAR 内嵌多套同 `modId` 实现；Forge 仍只在 payload 兼容的相邻版本间共用 JAR。
- 发布准备脚本会提示尚未合并、但内容相同的 Forge JAR。
- 更新全部 30 个精确发布目标与 15 个最终安装包的版本号为 1.3.9；更新前请删除 1.3.8 及更早文件。

## 1.3.8 - 2026-08-21

- 修复 Forge 与 NeoForge 开启“发送消息翻译”后，已翻译消息再次触发发送事件、形成重复翻译并导致消息无法正常发出的递归问题；内部重发阶段现在会绕过自身的翻译拦截，并在异常后可靠恢复状态。
- 新增全部现代 Forge／NeoForge 发送翻译入口的重入守卫检查，并重新构建、校验全部 30 个精确发布目标及 15 个最终安装包。

## 1.3.7 - 2026-08-18

- 修复 Fabric 1.20.x 与 ChatImage 等聊天增强模组共同使用时，历史聊天消息恢复阶段反复触发不兼容的 `String`／`Text` 类型转换、导致界面长时间卡住的问题；兼容层会先规范化聊天上下文，再交给第三方 Mixin。
- 新增聊天上下文兼容性自测，并重新构建、校验全部 30 个精确发布目标及 15 个最终安装包。

## 1.3.6 - 2026-08-16

- 修复离线引擎兼容重试仍重复携带新版 `-fit`／`--no-direct-io` 参数的问题；如果启动器缓存了旧版 llama.cpp，首次启动失败后会改用仅含长期兼容 `--no-mmap` 的最小参数重新启动。
- 离线引擎缺少执行权限、文件缺失、启动超时、参数不兼容、CPU 指令不兼容、系统因内存压力终止进程时，游戏内会显示对应的中文原因；超时诊断会附上本次 `llama-server.log` 的安全摘要。
- 明确 1.21.x Forge／NeoForge 应使用发布表指定的 Java 21；崩溃包中的 1.3.3 在 Java 25 下出现 LWJGL JNI 不兼容警告，而 Java 21 记录已正常进入世界，更新时必须先移除旧版 JAR，避免多个版本并存。
- 1.3.6 完整继承 1.3.5 的设置页防重叠、翻译诊断可见性、1.21.x 聊天 HUD、NeoForge 1.21.1、旧版 Forge API 设置与离线断点下载修复，并重新构建全部正式发布目标。

## 1.3.5 - 2026-08-16

- 修复 Forge 1.8.9 等版本只为通用 OpenAI 兼容服务显示 API 设置、DeepSeek／通义千问／火山方舟／智谱无法在游戏内填写密钥的问题；五种 LLM 服务现在都可独立编辑并保存端点、模型和密钥，切换服务不会互相覆盖凭据。
- 修复离线模型或引擎已完整写入 `.part`、但游戏在最终重命名前退出后，下次启动可能因从文件末尾继续请求而反复收到 HTTP 416 的问题；完整且校验通过的分片会直接转为正式文件，校验失败则安全重下。
- 修复经典与动态设置界面在低分辨率或较大 GUI 缩放下，首行按钮与标题分隔线、底部按钮与运行状态文字发生重叠的问题；字段名称只保留在输入框内，界面背景继续保持原有透明效果。
- 修复“翻译诊断”界面因六位 RGB 颜色被新版渲染器视为全透明而显示空白的问题；全部自绘诊断文字统一改为显式不透明 ARGB。
- 修复新版 Minecraft 将六位 RGB 自绘文字颜色解释为透明色的问题；翻译服务选择弹层的标题、候选服务与当前选中项现在会以显式不透明 ARGB 颜色显示，服务可正常辨认和切换。
- 同步修正全部已发布 Fabric、Forge 与 NeoForge 设置选择界面的自绘提示、状态及成功文字颜色，并新增构建守卫，防止六位透明颜色再次进入选择界面。
- 发布流程在刷新已有正式版时会显式更新 GitHub Latest 标记，确保回退和后续恢复发布都指向实际推荐版本。

## 1.3.4 - 2026-08-15

- 修复低分辨率或大 GUI 缩放下“保存并应用”按钮超出屏幕、下拉列表打开时第一次保存点击被遮罩吞掉的问题；设置页会整体自适应上移，列表外点击可直接继续触发原按钮。
- 停止或重新配置离线模型时改为后台回收 llama.cpp 进程，不再让 Minecraft 主线程同步等待最多四秒。
- 修复 Fabric 1.19.3／1.19.4 的 `TextRenderer` Mixin 严格注入崩溃，以及 1.20.5／1.20.6 聊天 HUD 方法签名变化导致的启动崩溃。
- 修正 Fabric 1.16／1.16.1 的 API 版本范围，并修正 1.17–1.19.1 实际提供 `fabric`、项目却错误依赖 `fabric-api` 的加载失败；1.16–1.20.6 的已实现版本现并入 Fabric 全版本发布 JAR。
- 离线引擎压缩包解压新增条目数量与总展开大小上限，继续保留路径穿越和符号链接校验。
- Fabric 已有图形设置的版本新增可选 Mod Menu 入口；Forge 1.16.5、1.19.2、1.20.1 与 26.x 补齐同功能图形设置。
- 正式发布新增 NeoForge 1.21.3 与 1.21.11 下载，并保留 NeoForge 1.20.1、1.21.1 支持。

## 1.3.3 - 2026-08-14

- 新增翻译关键词屏蔽：可在设置中用逗号、分号或换行配置关键词；原文只要包含任一关键词，就会保持原样且不会发送给离线模型或在线 API。
- 新增“玩家名称翻译”开关。为保持既有隐私行为，该开关默认关闭；开启后玩家名可参与翻译，服务器地址、网址、数字与格式代码仍会原样保护。
- Fabric 各正式支持版本与 Forge 1.8.9／1.12.2 设置界面可直接编辑屏蔽词和玩家名开关；现代 Forge 与 NeoForge 可使用同名配置项并按 `U` 重新载入。
- 配置格式升级到版本 6，并同步接入 Fabric、Forge 与 NeoForge 的全部发布运行时；旧配置会保留原有设置并自动补充安全默认值。
- 修复不同文字类型或不同玩家名保护快照可能错误共用缓存／进行中请求的问题，并限制动态保护项的数量与长度，避免异常配置导致过大的正则表达式。

## 1.3.2 - 2026-08-14

- 新增独立的“原版界面翻译”开关，可单独控制 Minecraft 首页、原版菜单等内容；关闭它不会影响聊天、物品提示、模组与整合包界面翻译。
- 在 Minecraft 首页右上角直接显示翻译总开关、原版界面开关和目标语言按钮，修改后立即保存并应用，无需离开首页或编辑配置文件。
- 目标语言改为可直接选择的十种预设：简体中文、繁體中文、English、日本語、한국어、Français、Deutsch、Español、Português 与 Русский；正式发布范围内的设置界面不再要求手动输入语言简称。
- 修复部分 Windows 启动器目录中离线 llama.cpp 引擎读取模型后以退出码 1 结束的问题：默认关闭自动内存适配与直接文件 I/O，首次失败后自动使用无内存映射兼容模式重试；错误提示会保留真正的模型读取、内存或 CPU 后端错误，不再只显示通用清理日志。
- 修复本地 LibreTranslate、OpenAI 兼容接口或 API 回退服务未启动时只显示 `Connection refused: getsockopt` 且重复重试的问题；现在会显示不含密钥和请求路径的中文处理提示，立即停止无效重试，并在日志中记录安全的提供商标识以便排查。

## 1.3.1 - 2026-08-13

- 新增百度翻译、腾讯云机器翻译 TMT、阿里云机器翻译、有道智云、火山引擎机器翻译、讯飞机器翻译与华为云机器翻译专用适配，并保留 LibreTranslate 与腾讯混元旧兼容接口。
- 新增 DeepSeek、阿里云百炼／通义千问、火山方舟、智谱 GLM 预设，以及通用 OpenAI Chat Completions 兼容服务。
- 新增可配置的 HTTP JSON 翻译服务：支持安全的请求模板、鉴权／额外请求头及嵌套响应路径，不执行脚本；远程端点强制 HTTPS，并禁止危险请求头和换行注入。
- 所有在线服务共用可配置连接／读取超时、1–5 次有限重试与请求间隔；仅网络故障、超时、限流和服务器端错误会重试，鉴权与请求格式错误立即返回原文。
- 各 Fabric、Forge 与 NeoForge 配置加载器统一迁移到配置版本 4；新增服务在正式发布的 27 个精确构建目标中使用同一工厂、语言代码映射与密钥校验。
- 合并远端新增的 Fabric 1.0–1.20 邻近版本源码，并将其中具备完整翻译运行时与设置界面的版本同步到 1.3.1 提供商目录；仅含旧版加载引导的目标不会冒充完整翻译支持，新增源码目标也不会在未经相同发布验证前冒充正式下载支持。
- 新增依赖零外网和真实密钥的提供方自测，覆盖嵌套 JSON、签名摘要、自定义模板、请求头安全、服务目录轮换和配置实例化。

## 1.3.0 - 2026-08-13

- 将 27 个精确版本构建产物整理为 13 个可直接安装的发布 JAR，覆盖 Forge 1.8.9、1.12.2、1.16.5、1.19.2、1.20.1、1.21／1.21.1／1.21.3–1.21.11 与 26.1–26.2，Fabric 1.16.5、1.19.2、1.20.1、1.21–1.21.11 与 26.1–26.2，以及 NeoForge 1.20.1 和 1.21.1；1.20.1 Forge／NeoForge 保留为分别验证的加载器专用文件。
- Fabric 统一为内含 19 个精确实现、由 Loader 自动选版的单一 JAR；Forge 相邻版本在 payload 兼容时合并为四个兼容族群；Forge／NeoForge 1.20.1 保留加载器专用 JAR，其余不同 API 版本继续独立发布。
- 合并 Fabric/Forge 1.16.5、1.19.2 与 1.20.1 的稳定源码和构建逻辑；新增通用发布 JAR 验证器，检查 metadata、版本一致性、Mixin/refmap、Fabric 内嵌 JAR、Forge 运行时映射与 SHA-256；并修正 Forge 26.1.1 发布 JAR 缺少 Mixin class 的问题。
- 修正 Forge 1.8.9 与 1.12.2 的 `mcmod.info` 仍写入旧测试版号的问题，并加入发行文件名与 JAR metadata 版本一致性测试。
- 修正分片 Fabric 1.21.x JAR 在 GitHub Actions 重组后仍保留分片、导致发布校验失败的问题；所有 Python 校验任务统一使用跨平台可用的 `python3`。
- 全部目标完成干净构建、核心自测、Mixin/refmap 与发行结构校验；Fabric 两个整合 JAR 通过全部内嵌版本的真实 Loader 选版测试，NeoForge 1.20.1 使用 Java 17 实际启动并完成模组初始化。

## 1.3.0-beta.3 - 2026-08-13

- 合并 Fabric 26.x 与 Forge 26.x 的重复源码，并将 Forge 1.21/26.x 的公共构建逻辑及版本 metadata 改为共享模板；各版本目录仅保留依赖与兼容性参数。
- 修正 1.3.0-test.2 的 Forge 1.16.5、1.19.2 与 1.20.1 下载误用 Mojmap 开发 JAR，避免启动时因 `Minecraft.getInstance()` 未转换为 SRG 名称而崩溃；构建与发布流程新增运行时映射验证。
- 根 Gradle 构建新增 `targetPlatform` 选择器，完整平台任务可自动载入所需模块，整合 JAR 会展开其版本依赖；默认只配置共用核心，避免单一目标触发所有 ForgeGradle 与 Loom 工作区。
- 根构建加入 Java Toolchain，并让 Gradle Wrapper 在 `JAVA_HOME` 失效时回退至 `PATH` 中的 Java。
- Forge 1.21 系列改用共用核心、共用资源与四个 API family，移除各精确版本间的大量重复 Java、语言及 Mixin 文件；NeoForge 1.21.1 同步重用这些来源。
- 新增 Minecraft 1.20.1 NeoForge 独立构建，目标为 NeoForge `1.20.1-47.1.106`
  与 Java 17；复用已验证的 1.20.1 翻译实现，但使用独立加载器依赖和下载文件名。
- NeoForge 依赖范围固定为 `[47.1.106,47.2)`，避免误装 Forge 47.4.x 或其他不兼容
  的 1.20.1 加载器实现。

## 1.3.0-test.2 - 2026-08-12

- 合并 1.2.1 正式版以及之后已进入 `main` 的 Forge 平台适配。
- 玩家发送翻译继续保持可选、异步和有序，并使用单独选择的发送目标语言；命令保持原样。
- 修正 Fabric 1.16.5 对旧版聚合 Fabric API 的运行时依赖标识。
- Forge 1.16.5 的 Mixin 兼容级别恢复为 Java 8，避免在该版本的原生 Java 8 环境中拒绝启动。
- Forge 1.16.5 与 1.19.2 的辅助上下文钩子改为容错注入，Forge 1.20.1 的物品提示框生产者钩子也保持可选；核心字体绘制翻译继续生效，避免重映射后的正式 JAR 因上游目标方法变化而启动崩溃。
- Forge 1.21.9 及以上改用新版直接事件总线注册按键，不再把该事件错误注册到 Mod 总线。
- Forge 与 Fabric 26.x 的 Mixin 兼容级别降至运行时可识别的 Java 21，并新增构建守卫，避免 Java 25 配置导致启动期失败。
- 为现代 Forge 的 macOS 开发启动配置补充首线程 JVM 参数，确保可执行实际客户端启动验证。
- 测试版下载扩展为 25 个 JAR：覆盖 Fabric 1.16.5、1.19.2、1.20.1、1.21–1.21.11、26.1–26.2，以及对应的 Forge 已验证目标；带后缀版本只发布为预发布，不会替代 Latest 正式版。

## 1.2.1 - 2026-08-12

- 新增 Fabric 1.21.x 单一下载 JAR，精确支持 1.21 至 1.21.11 的十二个正式版本；
  每个版本保留独立实现，由 Fabric Loader 自动选择匹配的内嵌 JAR。
- 新增 Fabric 26.x 单一下载 JAR，精确支持 26.1、26.1.1、26.1.2 与 26.2；
  其中 26.1.1 使用 Fabric API 0.145.4+26.1.1。
- 两个整合 JAR 都加入真实 Fabric Loader 解析测试，发布建置会验证每个内嵌版本均存在，
  并确认 Loader 不会载入错误版本的实现。
- 保留 v1.2 的旧平台下载，并以 1.2.1 重新构建；本次 Release 共提供八个客户端 JAR
  与统一的 SHA-256 校验文件。

- 扩展 Fabric 1.21.x 单一下载 JAR：精确支持从 1.21 到 1.21.11 的全部十二个正式版本，并由 Fabric Loader 选择匹配的内嵌实现。
  通过嵌套 JAR 保留版本专属 Mixin，并加入 Fabric Loader 实际解析测试。
- 集成 Fabric 1.16.5、1.19.2、1.21.4、1.21.5 与 26.1.2 独立源码适配，并将
  1.20.1 适配的关键 Mixin 固定到完整方法描述符；所有平台继续使用精确游戏版本约束。
- 翻译渲染管线不再要求已经进入世界或连接服务器，因此使用 Minecraft 原版字体
  渲染器的模组菜单、任务书、配方/物品界面和整合包自定义标题屏也能自动翻译。
- 本项目自己的设置、LLM 设置、诊断页面以及玩家正在编辑的文字仍保持原样，避免
  配置输入被翻译；图片文字和完全绕过原版字体渲染器的第三方界面仍无法捕获。

## 1.2 - 2026-08-11

- 新增 Minecraft 1.20.1 Fabric 正式支持，使用 Java 17、Fabric Loader 0.18.1 与
  Fabric API 0.92.11。
- 新增 Minecraft 1.20.1 Forge 正式支持，使用 Java 17 与 Forge 47.4.10；发布 JAR
  已按 Forge 1.20.1 运行时命名重新映射，并包含完整 Mixin refmap。
- 新增 Minecraft 1.21.11 Forge 正式支持，使用 Java 21 与 Forge 61.2.0，并适配
  新版事件总线、聊天取消语义、键位分类及 Mojmap 运行时。
- v1.2 同时重新构建原有 Minecraft 1.8.9 Forge、1.12.2 Forge 与 1.21.11 Fabric
  版本，共提供六个独立客户端 JAR 和统一的 SHA-256 校验文件。
- 每个 JAR 只声明其完成构建验证的 Minecraft 版本和加载器；相邻版本因渲染 API、
  Mixin 目标和加载器 ABI 可能变化，不会在未经验证时冒险放宽版本范围。

- 设置画面新增目标语言快捷按钮，可在简体中文、繁體中文和 English 之间切换；
  `zh-TW` 会为离线模型明确要求繁体字，并映射到腾讯与 LibreTranslate 的繁中代码。
- 新增 Minecraft 26.2 Fabric 开发适配，迁移 GUI/HUD API，并完成干净构建、重混淆和共享核心自测。
- 设置、诊断、按键与运行提示会跟随 Minecraft 语言，现已完整支持简体中文、繁體中文及 English。
- 翻译已有颜色的服务器文字时保留原始颜色，不再被默认译文颜色覆盖成单色。
- 设置画面可以直接切换 Lite 与 Quality 离线模型；未知模型配置会回退 Lite。
- 新增不显示端点、密钥或服务器文字的翻译诊断页，集中显示服务、模型文件、缓存与运行状态。
- 新增 Minecraft 26.1 Fabric 客户端适配；已通过干净构建、Mixin 注入与主菜单启动检查，尚未发布下载。

## 1.1 - 2026-08-11

- 物品名称与 Lore 现在会作为同一组上下文翻译，减少箱子和物品提示中的错译；译文行数异常时自动保留原文。
- 离线引擎和模型下载会显示百分比、已下载大小与校验完成状态。
- 离线模型、在线 API 或回退服务失败时会显示明确错误，并始终保留原文，避免翻译故障影响游戏。
- API 回退成功后会显示实际使用状态，不再错误地持续显示主翻译服务失败。
- 三个目标版本共用上述修复：Minecraft 1.8.9 Forge、1.12.2 Forge 和 1.21.11 Fabric。

## 1.0

MC 自动翻译工具首个正式版本，完全公益、开源并永久免费下载。

- 支持 Minecraft Java 版 1.8.9 Forge、1.12.2 Forge 和 1.21.11 Fabric。
- 翻译聊天、记分板、Tab 列表、Action Bar、标题、Boss Bar、容器、物品名称与 Lore、告示牌及其他服务器界面文字。
- 默认使用本机离线模型，优先从适合中国网络环境的镜像下载，并保留可选 API 模式。
- 默认以译文替换原文，支持仅译文或原文加译文显示，以及独立译文颜色。
- 中英文混合内容只翻译英文部分，保护已有中文、玩家名、服务器地址、数字、网址和格式代码。
- 玩家输入、聊天搜索框、设置输入框和告示牌编辑内容保持原样，不参与翻译。
- 提供 `U` 控制面板和可自由改键的 `F8` 一键翻译开关。
- 翻译在后台执行并使用本地缓存；模型或 API 不可用时保留原文，不阻塞游戏。
- 离线引擎仅监听 `127.0.0.1`，退出或重新配置时自动关闭，不公开本机服务端口。
