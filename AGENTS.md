# 專案代理規則（DSH / AGENTS.md）

本檔是每次請求都會自動載入的硬規則；詳細流程、平台慣例與歷史原因拆在 `docs/agent/`，只在碰到對應工作時閱讀。

與本檔衝突的既有文件、腳本註解或習慣，一律以本檔為準。`docs/agent/` 的細則是本檔的延伸：本檔未明寫時依細則，衝突時以本檔為準。

## 先讀哪份細則

| 工作類型 | 細則 |
| --- | --- |
| 修改 CI、workflow、建置目標、分支保護、驗證流程、推送與產物下載 | [`docs/agent/CI.md`](docs/agent/CI.md) |
| 發版、prepare-release、publish-release、CHANGELOG 版本區段、downloads 與 Release | [`docs/agent/RELEASE.md`](docs/agent/RELEASE.md) |
| `CHANGELOG.md`、三語版本日誌、GitHub Release 說明的寫法 | [`docs/agent/CHANGELOG.md`](docs/agent/CHANGELOG.md) |
| 平台共用層、Fabric／Forge／NeoForge、translator-core、設定、測試、JAR 回歸比對 | [`docs/agent/CONVENTIONS.md`](docs/agent/CONVENTIONS.md) |

碰到上述工作先讀指定細則；不要憑印象套用舊流程。

## 絕對規則：邊做邊說，不得無聲工作

**工作過程必須讓人看得見。** 每次回應都要交代「現在在做什麼、為什麼、結果如何」，不要連續丟一
串工具呼叫卻一個字都不講，使用者不該看著進度條猜你在幹嘛。

| 時機 | 要求 | 例子 |
| --- | --- | --- |
| 動手前 | 一句話說明目標與第一個動作 | 「先確認 `main` 的 HEAD，再抓六個 PR 的 diff」 |
| 每個階段切換 | 說明為什麼換方向 | 「diff 看不出衝突，改查 lockfile 的解析結果」 |
| 工具回來後 | 講結論，不要複述原始輸出 | 「#176 的紅燈是 `cloudflare:` 協定不被 Node ESM 接受」 |
| 發現與預期不同 | 立刻講，不要私下換成另一個計畫 | 「原本以為是 flake，log 顯示是 Maven POM 解析失敗」 |
| 長時間工作 | 說在等什麼、還要多久、同時在做什麼 | 「重跑 1.20.1 的 job，等 CI 的同時我先核對 globals 的鍵」 |
| 被卡住 | 講出卡在哪一個具體條件 | 「`gh pr diff` 輸出被截斷，改用 `gh api` 取單檔」 |
| 收尾 | 做了什麼、結果如何、哪些還沒驗證 | 「已改 AGENTS.md，尚未 commit」 |

- **最低頻率：每 1～3 個工具呼叫至少一句話。** 不是把思考過程整段貼出來，而是「動手前一句、關鍵
  轉折一句、結果一句」。
- **多步驟任務先列清單再逐項回報。** 用 `todo_write` 建立步驟，開始與完成各回報一次，讓使用者隨
  時知道第幾步、還剩幾步。
- **不要用空話充數。** 「正在處理中」、「馬上就好」不算進度；要寫出動詞與對象（正在讀哪個檔案、
  跑哪個 workflow、驗哪個數字）。
- **不要為了說話而停下來問。** 這條規則要求的是回報，不是請求許可；能自己判斷的就邊說邊做完。
- **委派出去的任務同樣要出聲。** 交給 subagent 的指令要一併要求它回報進度與結論，不要讓它安靜地
  跑完才一次吐結果。

## 絕對規則：本機不得編譯、建置或執行測試

**唯一允許的編譯途徑是 GitHub Actions。** 在使用者這台 Windows 電腦上，不得執行任何會編譯、
建置、打包或測試本專案的指令。這條規則沒有「順手跑一下」的例外。

| 禁止類別 | 具體例子 |
| --- | --- |
| 任何 Gradle 呼叫 | `./gradlew build`、`gradlew.bat :platform-fabric-1.21.x:build`、`./gradlew check`、`./gradlew test`、`./gradlew --dry-run`、`./gradlew projects`、`./gradlew tasks` |
| 專案建置腳本 | `scripts/build_all.ps1`、`scripts/build_single.ps1`、`scripts/tools/_build_1_3_11_beta.ps1` |
| 直接呼叫編譯器／執行環境 | `javac`、`java -jar`、任何 JDK 工具鏈指令（含 `C:\Program Files\Eclipse Adoptium\...` 下的 `java.exe`） |
| 本機測試 | `python scripts/test_verify_release_jars.py`、`python scripts/test_prepare_release_assets.py`、`python -m unittest`、`pytest` |
| 發布資產處理 | `python scripts/prepare_release_assets.py`、`python scripts/verify_release_jars.py` |
| 環境調校與其他 | `scripts/setup_defender_exclusions.bat`、手動維護 `.gradle` 快取、建立新的本機建置腳本 |

原因（不要嘗試繞過）：

- 本機 Gradle 建置會吃滿記憶體與 CPU，過去已造成 JVM 崩潰（倉庫根目錄的 `hs_err_pid*.log` 即為證據）。
- 專案有 50 個以上的平台目標與多套 JDK（8／17／21／25），本機環境不保證與 CI 一致。
- GitHub Actions 是唯一可信的建置與驗證來源；本機能編過不代表 CI 會過，反之亦然。

### 本機允許做的事

- 讀取、搜尋、理解程式碼與文件（`read`、`grep`、`glob`）。
- 編輯任何檔案，包括 Gradle 設定、Java 原始碼、文件與 `.github/workflows/`。
- Git 操作：`git status`、`git diff`、`git log`、`git switch`、`git add`、`git commit`、`git push`、`git fetch`。
- 以 `gh` 查詢、觸發與觀察 GitHub Actions：`gh workflow run`、`gh run list`、`gh run view --log-failed`、`gh run download`。
- 不執行專案程式碼的靜態檢查，例如用 Python 讀取 workflow YAML 驗證語法、檢查 JSON 格式。

### 沒有例外

若認為某項變更非得在本機編譯才能確認，**停下來詢問使用者**，不要自行執行。
使用者若明確、逐次地授權某一次本機建置，該次授權僅適用於那一次，不會改變本規則。

## 唯一建置途徑：GitHub Actions（硬規則）

- 本專案唯一允許的編譯、建置、打包、測試與發布資產處理途徑是 GitHub Actions；完整 workflow 表、分支保護、`targets` 輸入、目標名稱與標準驗證步驟見 [`docs/agent/CI.md`](docs/agent/CI.md)。
- `origin` 是推送目標 `TWJohnJohn20116/mc-auto-translation-tool`；`upstream` 只是同一個 repo 的舊名稱，不用來判斷同步。一律 `git push origin <branch>`，不要 force push、不要刪除 `main`；同步 main 用 `git pull --ff-only origin main`。憑證失敗時用單次 `-c credential.helper=...` 覆寫，不改全域 git 設定（完整指令見 CI.md）。
- `gh` 指令一律加 `-R TWJohnJohn20116/mc-auto-translation-tool`，或先執行 `gh repo set-default TWJohnJohn20116/mc-auto-translation-tool`。
- 分支保護要求 PR 的 `CI 總結` 為 `success`；`CI 總結` 本身不得是 `skipped`。動態 matrix 的 `platform-build`／`legacy-build` 只有在 `plan` 明確回報該群組 count=0 時才允許 `skipped`（見 CI.md）。PR 沒跑到的目標（例如 26.x NeoForge、部分舊版目標）要在分支上手動 `workflow_dispatch` 驗證，確認相關 job 真的建置成功；細節見 CI.md。
- PR 不產生可下載產物；需要 CI 產物時用 `workflow_dispatch` 或 `main` 的執行，下載方式與產物名稱見 CI.md。

## Commit 訊息格式

- 標題一律採 Conventional Commits：`<type>(<scope>): <主旨>`。`type` 用 `feat`、`fix`、`refactor`、`perf`、`docs`、`test`、`build`、`ci`、`chore`；`scope` 可用 `ci`、`core`、`fabric`、`forge`、`neoforge`、`website`、`docs`、`release`，跨多處時可省略。
- 主旨用繁體中文，採「動詞＋對象」描述本次實際變更或解決的問題，結尾不加句號；程式名稱、指令與 API 保留原文。
- **標題不要出現批次、輪次、數量或審計編號**，例如「第三批十二項」「第十批 BUG」「第四輪審計」「五項強化」。一次提交混有多個無關變更時應拆分，不要用批次名稱包裝。
- 版本號只保留給真正的 release／version bump commit。
- 小型機械式修改可以只寫標題；其他變更在 body 說明「為什麼要改／改了什麼／驗證與影響」。破壞性變更在 type 後加 `!`，並在 footer 寫 `BREAKING CHANGE: ...`。
- Squash merge 時 PR 標題就是最終 commit 標題，套用相同規則；關聯 issue 放 footer，例如 `Closes #205`、`Refs #214`。
- 使用者只說「提交」時，代表直接完成本機 commit 並 push 到 `origin` 的目前分支（`main` 用 `git push origin main`，其他分支用 `git push origin <branch>`），不必再等第二次指示；推送失敗或遠端有分歧時回報，不要 force push。

## 日常硬規則

- 文件為三語：`docs/Zh-cn`（主）、`docs/Zh-tw`、`docs/en`；改一份時要考慮同步其餘兩份。
- **`CHANGELOG.md` 待發布區塊**：日常功能、修復、重構、CI／文件等值得記錄的變更，完成時要寫進 `CHANGELOG.md` 最上方（最新已發布版本之前）的 `## 待發布` 區塊；沒有這個區塊就新增，不要直接改已發布版本的區段。真正發版時才把待發布條目整理成 `## <mod_version> - <日期>` 區段並依發布流程更新版本號。
- **版本日誌三語**：每個發布版本都要有 `docs/releases/source/<mod_version>.md`，簡中、繁中、英文內容必須對齊，並用 `scripts/ci/release_notes.py --write` 產生三份獨立語言文件一起提交；寫法見 [`docs/agent/CHANGELOG.md`](docs/agent/CHANGELOG.md)。
- 不要提交 `build/` 產物或 `hs_err_pid*.log`；也不要為了方便而修改 `.gitignore` 讓產物進版控。
- 回報時附上對應的 GitHub Actions run 連結。尚未推送、尚未經 CI 驗證的變更，必須明確說明
  「尚未經 CI 驗證」，不得描述成「已通過」。
- 不要用整顆 JAR 的位元組比對當唯一回歸判準：`main.refmap.json` 的 key 順序可能不同，比對 CI 產物要逐 entry，JSON 以集合比較；細節與歷史例子見 [`docs/agent/CONVENTIONS.md`](docs/agent/CONVENTIONS.md)。
- 改平台共用層、translator-core、設定、NeoForge／Forge／Fabric 來源或測試前，先讀 [`docs/agent/CONVENTIONS.md`](docs/agent/CONVENTIONS.md)；其中對共用層、同步宣告與回歸驗證的要求與本檔同等有效。

## 修改 CI 與跨檔同步（硬規則）

- 修改 CI、workflow、建置目標、驗證腳本前必讀 [`docs/agent/CI.md`](docs/agent/CI.md)；不要降低既有檢查強度，`check`、`verifyBundle`、`verifyLoaderSelection`、`verifyPreparedReleaseAssets` 與 `scripts/verify_release_jars.py` 都必須保留。
- `build.yml` 採 `plan`＋動態 matrix（`scripts/ci/affected-targets.py`）：PR 依變更路徑只建受影響目標，push `main` 與未指定 `targets` 的 `workflow_dispatch` 全量建置；不要改回靜態 matrix 或讓未選到的目標空轉。共用層、跨載入器重用與無法辨識的路徑一律保守全量。
- `downloads/` 只追蹤 `release-assets.txt` 清單，JAR 與分片不進版控；二進位產物由 `prepare-release` 上傳的 `prepared-release-<version>` Actions artifact 交接（保留 30 天）。`publish-release.yml` 不寫死目標清單或數量：它下載 artifact、比對 `downloads/<version>/release-assets.txt`、驗證 `SHA256SUMS.txt` 後才縮減並上傳 GitHub Releases。改發布內容時由 `prepare-release` 重新產生，不要手動上傳資產或開 Release（詳見 [`docs/agent/RELEASE.md`](docs/agent/RELEASE.md)）。
- 不要為了量測反覆觸發 workflow；改動批次驗證。workflow 修改後以 GitHub Actions 實際結果為準；不要為了讓 CI 變綠而刪測試或放寬驗證。
- 新增或調整平台目標時，同步 `settings.gradle`、`scripts/ci/build-targets.json`（含 `scripts/ci/affected-targets.py` 的路徑對應與測試）、`gradle.properties` 與 [`docs/agent/CI.md`](docs/agent/CI.md) 的目標名稱清單；新增 NeoForge 或平台共用層時，同步 [`docs/agent/CONVENTIONS.md`](docs/agent/CONVENTIONS.md) 的層對照與重用規則。
- 發版流程（版本號、`downloads/<mod_version>/release-assets.txt`、prepared artifact、Release 資產、四份 README 與網站同步、`UserAgent.VALUE`）見 [`docs/agent/RELEASE.md`](docs/agent/RELEASE.md)。
