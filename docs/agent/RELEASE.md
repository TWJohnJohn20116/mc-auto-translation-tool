# 發布（Release）細則

本文件是 [`AGENTS.md`](../../AGENTS.md) 的細則延伸，與主檔同等效力；與主檔衝突時以主檔為準。發版、更新版本號、prepare-release、publish-release、downloads 與 Release 資產時先讀本檔。

## 發布（Release）流程

Release 由 `.github/workflows/publish-release.yml` 自動建立，**不要手動上傳資產或手動開 Release**。

1. 更新 `gradle.properties` 的 `mod_version`。
2. 準備 `downloads/<mod_version>/`：**54 個**目標 JAR（52 個一般目標 + 2 個獨立 Forge 舊版）加 `SHA256SUMS.txt`。這一步現在由
   `.github/workflows/prepare-release.yml` 自動完成：

   ```bash
   gh workflow run prepare-release.yml -R TWJohnJohn20116/mc-auto-translation-tool
   ```

   它會建置 54 個目標、用標準檔名 `MCAutoTranslationTool-<version>-mc<版本>-<載入器>.jar` 收集、
   產生 `SHA256SUMS.txt`、跑 `verify_release_jars.py`，然後開一個 `release/prepare-<version>-<run_id>` PR。
   因為用 `GITHUB_TOKEN` 開的 PR 不會觸發其他 workflow，它會順便手動觸發該分支的建置，讓分支保護
   要求的 `CI 總結` 能產生。只想煙霧測試時用 `-f targets=mc1.21.7-forge,mc1.13.x-fabric`：只指定
   部分目標時不會開 PR、也不會檢查數量是否為 54。

   **注意：GitHub Actions 目前無權建立 PR**（2026-11-14 實測）。倉庫的
   `can_approve_pull_request_reviews` 是 `false`（查詢：
   `gh api repos/<owner>/<repo>/actions/permissions/workflow`），`GITHUB_TOKEN` 走到 `gh pr create`
   會被 GraphQL 拒絕：`pull request create failed: GraphQL: GitHub Actions is not permitted to create or
   approve pull requests`。此時 **54 個目標其實都已建置成功**、`downloads/<version>` 已彙整、
   `release/prepare-<version>-<run_id>` 分支也已推上去，只有 PR 沒開成；不要因此重跑（重跑要再等 10～20 分鐘）。
   補救：用有權限的帳號 `gh pr create --base main --head release/prepare-<version>-<run_id>`，再
   `gh workflow run build.yml --ref release/prepare-<version>-<run_id>`。要恢復自動開 PR，把該設定改成
   `gh api -X PUT repos/<owner>/<repo>/actions/permissions/workflow -f can_approve_pull_request_reviews=true`。

   `downloads/<version>` 會**整個重新產生**（舊檔案與舊分片都不留），而且 fabric 的 JAR 超過
   614400 bytes（600 KiB）會切成 `.jar.part-aa`、`.jar.part-ab`…；`SHA256SUMS.txt` 記的是
   **完整 JAR** 的雜湊，不是分片的雜湊。這段邏輯的參考實作是 `scripts/tools/_assemble_*.py`
   （它同時是手動版的流程）。同一顆 JAR 同時存在完整檔與分片會被驗證器視為錯誤。
3. 在 `CHANGELOG.md` 加上 `## <mod_version> - <日期>` 區段，workflow 會把它當成 release notes；
   缺少這個區段會讓發布失敗。
4. 推送到 `origin/main`。workflow 只在這些路徑變動時觸發：`downloads/**`、`gradle.properties`、
   `CHANGELOG.md`、`scripts/prepare_release_assets.py`、`scripts/verify_release_jars.py`、
   `scripts/release_layout.py`（分片門檻與後綴公式的唯一實作，改壞它會讓已提交的分片對不上）、
   `scripts/ci/read-mod-version.sh`（版本號白名單是這支 workflow 的入口邏輯）、
   `publish-release.yml` 自己。
5. workflow 會驗證 54 顆 JAR 與 checksum、縮減成 **25 顆可直接安裝 JAR**（加 `SHA256SUMS.txt` 共
   26 個資產），再建立或更新 `v<mod_version>` Release；版本號含 `-` 者視為 prerelease。
   Fabric 以 `fabric-all` 嵌套 53 個精確實作；Forge／NeoForge 只在排除載入器 metadata 後 payload
   逐 entry 相同、其餘 metadata 逐字一致時，才由 `scripts/prepare_release_assets.py` 的
   `FORGE_FAMILIES`／`NEOFORGE_FAMILIES` 合併成族群 JAR：Minecraft 範圍是各成員精確 restriction
   的聯集，NeoForge 的 `neoforge` 相依範圍取各成員原始範圍的聯集、`loaderVersion` 取最小下限。
   不可把多套同 `modId` 實作塞進同一個 JAR，也不可合併 payload 不同或 API 不相容的版本。目前是
   1 顆 Fabric + 13 顆 Forge + 11 顆 NeoForge = 25 顆；新增或調整家族時同步更新這裡、家族宣告、
   `downloads/<version>/release-assets.txt` 與文件。
   **注意**：`publish-release.yml` 沒有手寫的目標清單——`expected` 由
   `downloads/<version>/SHA256SUMS.txt` 逐行推導，數量檢查是兩條自我一致關係
   （`assets == jars + 1`、`checksum_lines == jars`）。所以「要發布什麼」完全由 `downloads/` 決定：
   改發布內容就改 `downloads/`（由 `prepare-release` 產生），**不要在 workflow 裡手寫目標清單或
   數字**——手寫清單就是該檔註解明文要避免的第二份真相，bump 之後第一次 push 到 `main` 會以
   `Missing release target` 失敗。
6. 更新文件與網站：`README.md` 與 `docs/Zh-cn|Zh-tw|en/README.md` 裡的連結是**寫死版本號**的
   （`releases/download/v<版本>/...`），新增或移除目標時四個檔案都要一起改，否則會指向不存在的檔案。
   `website/app/page.tsx` 也要一起更新：`releaseVersion`、`metadata.title`／`description`、按鈕文字，
   以及文案裡的 **JAR 數量**與**覆蓋範圍**（1.3.11 的說明寫著「不含 1.16.0–1.16.4」，1.4 的 Fabric
   1.16 bundle 已涵蓋那 5 個版本）。這些**大多已由 `website/tests/rendered-html.test.mjs` 守住**：
   25／54／53／22（可安裝、建置目標、Fabric 實作、NeoForge 建置版本；NeoForge 另有 11 顆可安裝 JAR，
   網站卡片數以此為準，不再等於 22 個建置目標）、9 處 Fabric 版本清單、23 份文件的反引號路徑與版本號、
   `downloads/<版本>/release-assets.txt`、Forge 家族的 loader 版本、`CHANGELOG.md` 的本版區段——
   逐條清單見 `website/README.md` 的「驗證」一節，這裡不抄第二份。仍靠人工的只有措辭本身
   （例如「不含 1.16.0–1.16.4」這種歷史敘述）。漏掉的後果：PR 動到 `website/`、`README.md`、`docs/`
   時 website job 紅燈，非 PR 觸發則一律執行。
7. 更新**程式碼內**寫死的版本號：`translator-core` 的 `core/UserAgent.java` 是對外請求版本號的
   **唯一來源**（`HttpJsonClient` 與 `VerifiedDownloader` 都引用它的 `VALUE`）。`translator-core` 的
   `build.gradle` **沒有** `processResources`，也沒有任何建置產生的版本資源，所以那個常數無法由建置
   產生，必須跟著 `mod_version` 一起手改，否則每次對外請求都會送出舊版本號。改完用
   `grep -rn 'MCAutoTranslationTool/' translator-core/src/main/java` 確認**只剩 `UserAgent.java` 一處**
   ——2026-10-06 就是因為兩處各有一份而飄掉（下載模型宣告 `1.1`，當時版本已是 `1.3.11`）。

發布前務必先讓主要建置的 `CI 總結` 變綠，且 `downloads/` 內容必須與 `mod_version` 一致，否則
`verify_release_jars.py` 會失敗。
