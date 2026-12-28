# 發布（Release）細則

本文件是 [`AGENTS.md`](../../AGENTS.md) 的細則延伸，與主檔同等效力；與主檔衝突時以主檔為準。發版、更新版本號、prepare-release、publish-release、downloads 與 Release 資產時先讀本檔。

## 三層產物（#229）

| 位置 | 內容 | 保留 |
| --- | --- | --- |
| git `downloads/<version>/release-assets.txt` | 只有可安裝 JAR 的檔名清單（排序、去重），是 PR 審查過的權威 | 永久（只留目前 `mod_version`） |
| Actions artifact `prepared-release-<version>` | 54 顆原始目標 JAR、完整 JAR 的 `SHA256SUMS.txt`、同一份 `release-assets.txt` | 30 天 |
| GitHub Release `v<version>` | 縮減後的 25 顆可直接安裝 JAR 加 `SHA256SUMS.txt`（26 個資產） | 永久 |

`downloads/` **不再追蹤任何 JAR 或分片**；`.gitignore` 擋下 `downloads/**/*.jar`、`downloads/**/*.jar.part-*` 與 `*.jar.part-*`。Actions artifact 與 Release 都能直接存放大檔，新流程不再產生 `.part-aa` 分片；`scripts/release_layout.py` 與其分片解析只為舊資產、手動參考工具與既有單元測試保留。

## 發布（Release）流程

Release 由 `.github/workflows/publish-release.yml` 自動建立，**不要手動上傳資產或手動開 Release**。

1. 更新 `gradle.properties` 的 `mod_version`，並在 `CHANGELOG.md` 加上 `## <mod_version> - <日期>` 區段、寫好 `docs/releases/source/<mod_version>.md` 的三語日誌。三者要先進 `main`：下一步要用它們產生橫幅與日誌頁，缺少任何一項，`plan` 會在幾秒內失敗。
2. 執行準備：

   ```bash
   gh workflow run prepare-release.yml -R TWJohnJohn20116/mc-auto-translation-tool
   ```

   它會建置 54 個目標（52 個一般目標 + 2 個獨立 Forge 舊版），用標準檔名 `MCAutoTranslationTool-<version>-mc<版本>-<載入器>.jar` 收集到 runner 的 `build/prepared-release/<version>/`，對完整 JAR 產生 `SHA256SUMS.txt` 並跑 `verify_release_jars.py`，再用 `prepare_release_assets.py --manifest-only` 推出 `release-assets.txt`。**不會**把 JAR 或分片寫進版控。

   全量（未指定 `targets`）時，`assemble` 把原始 JAR、`SHA256SUMS.txt` 與 `release-assets.txt` 上傳為 Actions artifact **`prepared-release-<version>`**（`retention-days: 30`），這是 `publish-release` 唯一的二進位輸入。在 `main` 上執行時會開一個 `release/prepare-<version>-<run_id>` PR：diff 只有新增 `downloads/<version>/release-assets.txt`、移除舊版本清單目錄，以及自動產生的三語橫幅與日誌頁，commit 仍由 bot 產生（`chore(release): 準備 <version> 的發布資產`）。橫幅另外上傳成 `release-banners-<version>` artifact。在非 `main` 分支手動全量執行只驗證並上傳 artifact，不開 PR、不建立 Release，可用來端到端驗證流程。只指定部分 `targets` 的煙霧測試只建置、驗證暫存目錄，不上傳 prepared artifact、不開 PR、不碰 `downloads/`。

   **artifact 只保留 30 天**：PR 合併前過期就重跑 `prepare-release.yml`（會產生新的 run id 分支與新 artifact）。PR 仍可人工加 CHANGELOG 等 commit；重跑時既有的 bot-commit 與 `--force-with-lease` 保護不變。

   **注意：GitHub Actions 目前無權建立 PR**（2026-11-14 實測）。倉庫的 `can_approve_pull_request_reviews` 是 `false`，`GITHUB_TOKEN` 走到 `gh pr create` 會被 GraphQL 拒絕。此時 54 個目標其實都已建置成功、artifact 已上傳、分支也已推上去，只有 PR 沒開成；不要因此重跑（重跑要再等 10～20 分鐘且會換 artifact）。補救：用有權限的帳號 `gh pr create --base main --head release/prepare-<version>-<run_id>`（說明直接用該次執行摘要的內容，裡面有橫幅），再 `gh workflow run build.yml --ref release/prepare-<version>-<run_id>`。要恢復自動開 PR，把 `can_approve_pull_request_reviews` 改成 `true`。
3. **把 PR 裡的三語橫幅給使用者看，同意後才能合併。**
   - 發布日期若改變，或在 PR 裡又改了 `source`、`CHANGELOG.md`，要在 PR 分支重新執行 `release_banner.py --version <mod_version>` 與 `release_notes.py --write`，把結果一起提交。
   - `publish-release` 用 `CHANGELOG.md` 的區段當 release notes，並核對橫幅上的版本號與日期；日誌缺少、過期、三語不對齊，或橫幅缺少、不一致都會失敗。寫法、欄位與橫幅見 [`CHANGELOG.md`](CHANGELOG.md)。
4. 合併到 `main`。`publish-release.yml` 只在這些路徑變動時觸發：`.github/workflows/publish-release.yml`、`downloads/**`、`gradle.properties`、`CHANGELOG.md`。只改發布腳本不再觸發重傳；需要重建目前版本時用 `workflow_dispatch`。
   - `downloads/<mod_version>/release-assets.txt` 不存在（版本剛 bump、還沒準備）→ 印 notice 並跳過，不建立 tag。
   - push 只改 `CHANGELOG.md` → 只更新既有 Release 說明。
   - push 帶有新版本的清單、且 `v<version>` 尚不存在 → 進入資產模式。
   - push 時 `v<version>` 已存在（包含 #229 之前已發布的 `v1.4.1-beta4`，或之後清理舊清單的 push）→ 只更新 Release 說明，**不覆寫已上架的二進位資產**。要重建或重新上傳同一版本，明確執行 `gh workflow run publish-release.yml -R TWJohnJohn20116/mc-auto-translation-tool --ref main`；`workflow_dispatch` 一律走資產模式。分支乾跑用 `-f dry_run=true`，只允許驗證、不建立或修改 Release。
5. 資產模式的下載、驗證與上架：
   - 用 `scripts/ci/find_prepared_release.py` 查詢 `actions/artifacts?name=prepared-release-<version>`，只接受 `workflow_run.head_branch` 為 `main`（正式重建）或目前分支（乾跑）的候選，選最新且未過期的一筆；`gh run download <run_id> -n prepared-release-<version>` 取回到 runner 的暫存目錄。feature 分支產生的同版本 artifact 不會被 main 的重建採用。
   - 先 `cmp` artifact 內的 `release-assets.txt` 與版控 `downloads/<version>/release-assets.txt`；不同就失敗（代表合併的清單不是這個 artifact 的那一批）。
   - 用 `scripts/verify_release_jars.py --checksum-file <prepared>/SHA256SUMS.txt --require-complete-checksums` 驗證原始 JAR 與 checksum 覆蓋。
   - 用 `scripts/prepare_release_assets.py --release-dir <prepared> --output-dir <assets> --version <version>` 縮減成 25 顆可安裝 JAR（Fabric 1、Forge 13、NeoForge 11）加新的 `SHA256SUMS.txt`；再跑一次 `verify_release_jars.py`，並把實際推導出的 `release-assets.txt` 與版控清單 `cmp`。
   - 比對四份 README 的檔名與真實可安裝資產；建立或更新 GitHub Release，上傳可安裝 JAR 與 checksum，清理舊的多餘 `.jar`，套用 prerelease／latest 規則。版本號含 `-` 或 `_` 視為 prerelease。
   - 發布目標清單只有 `prepare-release.yml` 的 `TARGETS_JSON` 一份；`publish-release.yml` 沒有手寫 expected 陣列，原始目標數由 artifact 的 `SHA256SUMS.txt` 行數與實際 JAR 數互相驗證，可安裝資產數由 `assets == jars + 1` 與 `checksum_lines == jars` 驗證。改發布內容就重跑 `prepare-release`，不要在 workflow 裡手寫清單或數字。
   - Fabric 以 `fabric-all` 嵌套 53 個精確實作；Forge／NeoForge 只在排除載入器 metadata 後 payload 逐 entry 相同、其餘 metadata 逐字一致時，才由 `scripts/prepare_release_assets.py` 的 `FORGE_FAMILIES`／`NEOFORGE_FAMILIES` 合併成族群 JAR。Minecraft 範圍是各成員精確 restriction 的聯集，NeoForge 的 `neoforge` 相依範圍取各成員原始範圍的聯集、`loaderVersion` 取最小下限。不可把多套同 `modId` 實作塞進同一個 JAR，也不可合併 payload 不同或 API 不相容的版本。新增或調整家族時同步更新家族宣告、四份 README、網站與文件。
6. 更新文件與網站：`README.md` 與 `docs/Zh-cn|Zh-tw|en/README.md` 的下載連結寫死版本號；`website/app/page.tsx` 同步 `releaseVersion`、標題、按鈕與文案裡的 JAR 數量／覆蓋範圍。`website/tests/rendered-html.test.mjs` 會比對 `downloads/<releaseVersion>/release-assets.txt` 與 25／54／53／22 等數字；清單仍是 PR 裡可審查的純文字權威，只是不再伴隨入庫的 JAR。細節見 `website/README.md`。
7. 更新程式碼內寫死的版本號：`translator-core` 的 `core/UserAgent.java` 的 `VALUE` 必須跟著 `mod_version` 手改，改完 `grep -rn 'MCAutoTranslationTool/' translator-core/src/main/java` 確認只剩一處。

## 驗證邊界

- `prepare-release.yml` 的驗證直接跑 `scripts/verify_release_jars.py` 與 `scripts/prepare_release_assets.py`；`build.yml` 的 `release-assets` job 在 `workflow_dispatch` 且清單存在（或指定 `targets=release`）時，會從同一個 prepared artifact 把原始 JAR 還原到 runner 的 `downloads/<version>/`，再執行既有的 `verifyPublishedRelease` 與 8 個 `verifyPreparedReleaseBundle`。還原只發生在 runner，不會 commit，也不影響版控。
- `publish-release.yml` 上架前會再完整驗證原始 JAR、可安裝 JAR、checksum 與清單；push `main` 不重跑 Gradle 的 bundle 驗證，那一段由 prepare-release PR 上手動觸發的 `build.yml` 負責。
- `scripts/tools/_assemble_1_3_11_beta.py` 是舊手動流程的參考實作，只作歷史參考；它若在本機寫出 JAR，會被 `.gitignore` 擋下，不是發布途徑。

## 倉庫歷史瘦身評估（#229，未執行）

從 HEAD 移除 97 個 JAR／分片只停止未來膨脹，過去的 blob 仍留在 git 歷史；2026-12-27 在本機量到 `.git` 的 pack 約 **456.5 MiB**（含所有遠端追蹤分支），其中 HEAD 的 `downloads/` 曾佔 52.7 MiB。之後每版不再新增約 50MB 的入庫切片，所以止血已由本流程完成；要回收舊空間必須改寫歷史，屬破壞性、需協調的一次性維運：

1. 等 #210 等進行中的長分支合併或收斂，通知所有協作者凍結推送並備份鏡像；改寫會讓所有 commit SHA 變動、既有 PR 與 fork 需要重新 rebase。
2. 用 `git filter-repo` 只移除 `downloads/` 下的二進位路徑（例如 `--path-glob 'downloads/*/*.jar' --path-glob 'downloads/*/*.jar.part-*' --invert-paths`，實際 glob 先以 `git log --all --name-only` 盤點舊版目錄結構），保留 `release-assets.txt` 與其他檔案。
3. 在鏡像驗證 commit 數、樹內容（除了被移除的 JAR）與 Release 資產不受影響，再協調更新遠端分支與 tag；GitHub Release 已上傳的資產獨立於 git，不需要重傳。
4. 未完成上述協調前不要在本機或共用 clone 逕行改寫；這不屬於日常發版步驟。
