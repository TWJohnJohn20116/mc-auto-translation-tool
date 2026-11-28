# 專案代理規則（DSH / AGENTS.md）

本檔是本倉庫的代理工作指示，DSH 會在每次請求時自動載入。與本檔衝突的既有文件、腳本註解或習慣，
一律以本檔為準。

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

## 唯一建置途徑：GitHub Actions

| Workflow | 檔案 | 觸發條件 | 用途 |
| --- | --- | --- | --- |
| 主要建置 | `.github/workflows/build.yml` | PR、push `main`、`workflow_dispatch` | workflow 靜態檢查（actionlint + shellcheck）、核心檢查、網站檢查（只在 PR 動到 `website/` 時才真的跑）、17 個平台目標、7 個舊版目標（各自獨立 job 平行跑）、發布資產驗證，最後由 `CI 總結` 彙總。這是 PR 必經路徑，牆鐘約 5～6 分（由最慢的 job 決定） |
| 舊版目標 | `.github/workflows/legacy-targets.yml` | 每週排程（週一 03:17 UTC）、`workflow_dispatch` | 4 個 Ornithe／舊版 Fabric bundle（1.3.1–1.15）、2 個獨立 Forge 1.8.9／1.12.2 建置，以及 16 個 NeoForge 目標（1.20.4～26.3）。這些要 remap／decompile 或跑 Minecraft Mavenizer，刻意不放在 PR 路徑 |
| 準備發布資產 | `.github/workflows/prepare-release.yml` | 只有 `workflow_dispatch` | 一鍵準備 `downloads/<mod_version>`：建置 50 個目標、用標準檔名收集、產生 `SHA256SUMS.txt`、跑 `verify_release_jars.py` 驗證，再開 PR。手動觸發，不在 PR 路徑上（一次約 10～20 分鐘牆鐘時間） |
| 發布下載資產 | `.github/workflows/publish-release.yml` | push `main`（限特定路徑）、`workflow_dispatch` | 驗證 `downloads/<version>` 並建立或更新 GitHub Release |

Git 遠端：

- `origin` = `TWJohnJohn20116/mc-auto-translation-tool`（推送目標）
- `upstream` = `wuxiangdan96-byte/mc-auto-translation-tool`：**這不是另一個 repo**，而是同一個 repo
  的舊名稱（GitHub 會把舊 URL 轉址到新名稱）。用
  `git ls-remote origin refs/heads/main` 與 `git ls-remote upstream refs/heads/main` 比對即可驗證：
  兩者回報同一個 commit。所以**不要**用它做任何同步判斷——`git rev-list --count origin/main
  ^upstream/main` 這種算法沒有意義，只會反映本機那個 remote-tracking ref 有多舊。

**推送安全**：一律明確指定遠端 `git push origin <branch>`；不要 force push、不要刪除 `main`。
本機 `branch.main.remote` 指向 `upstream`，但因為兩者是同一個 repo，`git pull` 結果相同；
為了讓指令一看就懂，一律寫 `git pull --ff-only origin main`。

若 push 出現 `could not read Username for 'https://github.com'`，代表 git 沒有可用的憑證 helper。
本機全域設定指向 Git Credential Manager，它在這裡會先被呼叫並崩潰，讓 git 直接中止（stderr 會出現
一串 `*.dll` 位址）。用單次命令把 helper 換成已登入的 `gh`，不要改動全域 git 設定：

```bash
git -c 'credential.helper=' -c 'credential.helper=!gh auth git-credential' push -u origin <branch>
```

不要用 `git config --local credential.helper ""` 這種寫法：PowerShell 會把空字串參數吃掉，指令
實際上只會讀取設定而不會寫入。

`gh` 目前解析到的倉庫是 `TWJohnJohn20116/mc-auto-translation-tool`，但這個解析不是保證。`gh` 指令
一律加上 `-R TWJohnJohn20116/mc-auto-translation-tool`，或先執行一次
`gh repo set-default TWJohnJohn20116/mc-auto-translation-tool` 再繼續。

### 驗證一個變更的標準流程

1. 建立分支並提交：`git switch -c fix/xxx`、`git add -A`、`git commit`。
2. 推送並開 PR（PR 會自動觸發主要建置）：`git push -u origin fix/xxx`、`gh pr create --fill`。
3. 或針對分支手動觸發（`workflow_dispatch` 需要該 workflow 已存在於預設分支 `main`）：

   ```bash
   gh workflow run build.yml --ref fix/xxx -f targets=fabric-1.21.x
   ```

4. 觀察結果：`gh run watch <run-id>`；失敗時 `gh run view <run-id> --log-failed`。
5. 需要產物時向 CI 取，不要在本機自己編：

   ```bash
   gh run download <run-id> -n platform-fabric-1.21.x -D build/ci-artifacts
   ```

   **PR 的執行沒有產物**（見「修改 CI 的規則」）：要取產物請用 `workflow_dispatch` 或 push `main`
   的執行。產物保留 **3 天**，過期就取不到。

   - 平台目標 → artifact 名稱 `platform-<target>`（內容 `platforms/**/build/libs/*.jar`）
   - 舊版目標 1.16.5–1.20.1 → artifact 名稱 `legacy-<target>`（同時涵蓋 Fabric 的 `build/libs` 與
     Forge 的 `build/release`）
   - 舊版 Fabric bundle 1.3.1–1.15 → artifact 名稱 `legacy-fabric-<target>`
   - 獨立 Forge 1.8.9／1.12.2 → artifact 名稱 `forge-legacy-1.8.9`、`forge-legacy-1.12.2`
   - 可直接安裝的正式版 JAR → artifact 名稱 `release-assets`（`build/release-assets/*.jar` 與
     `SHA256SUMS.txt`）；只有 `workflow_dispatch` 的執行才有，push `main` 的發布驗證由
     `publish-release.yml` 負責一次（同一個 commit 不重複解壓 50 顆 JAR）

6. 確認你要的 job 真的有跑，而不是被略過：`gh run view <run-id> --json jobs` 中該 job 的
   `conclusion` 不能是 `skipped`。分支保護要求 **`CI 總結`**（彙總 job，**只接受 `success`**；
   `skipped` 也會讓它紅，因為這個 workflow 沒有任何 job 層級 `if`，要省成本一律用「步驟略過、
   job 成功」表達）與 **`CodeRabbit`**（CodeRabbit App 的審查狀態，見下一節）。

### 分支保護（`main`）

`main` 已設定分支保護，要求兩個檢查：**`CI 總結`**（建置彙總 job）與 **`CodeRabbit`**（CodeRabbit
App 在審查時建立、完成後轉為 success）。原本的 `開 PR 時自動審查` 已於 2026-11-28 隨 PR-Agent
workflow 一起移除；新檢查名由 App 提供，不是 workflow 產生。目前設定：

- 不要求 review（單人維護，無法核准自己的 PR）、不要求分支先與 `main` 同步（`strict: false`）。
- `enforce_admins: false`：倉庫擁有者仍可直接推送 `main` 做緊急修正，但其他人的 PR 會被擋下。
- 禁止 force push、禁止刪除 `main`。

要調整時用
`gh api -X PUT repos/<owner>/<repo>/branches/main/protection --input <json 檔>`。在 Windows PowerShell
5.1 產生那個 JSON 檔必須用
`[System.IO.File]::WriteAllText($path, $body, [System.Text.UTF8Encoding]::new($false))`：`Set-Content -Encoding utf8`
會寫入 BOM，GitHub 會回 `400 Problems parsing JSON`。檢查名稱含中文時尤其要用這個寫法，
避免命令列參數被主控台編碼轉壞。

### `workflow_dispatch` 的 `targets` 輸入

`主要建置` 與 `舊版目標` 兩個 workflow 都接受 `targets`：

- 留空 → 執行該 workflow 的全部目標（排程觸發亦然）。
- 逗號分隔的目標名稱 → 只執行符合的 job，例如 `fabric-1.21.x,forge-1.21.11`。
- `主要建置` 額外關鍵字：`legacy`（7 個 1.16.5–1.20.1 舊版目標）、`release`（發布資產驗證）。
- 目標名稱必須與該 workflow 的 matrix 完全一致。名稱打錯時該項目會被略過，而整體仍顯示成功，
  因此一定要用 `gh run view <run-id> --json jobs` 確認 `conclusion` 不是 `skipped`。
- **`legacy-targets.yml` 已改成動態 matrix**：`plan` 持有 22 個目標的權威清單，依 `targets` 過濾後
  輸出三組 `fromJSON` matrix；沒被要求的分組**整個 job 不會出現**（或顯示 `skipped`），所以
  `--json jobs` 的 `conclusion` 就足以判斷，不必再看 `steps[]`。打錯的目標名稱會在 `plan` 以
  `::error::` 失敗並列出可用目標。**要增刪 legacy 目標，改 `plan` 裡那份 JSON 就好**，三個 job 的
  matrix 會自動跟隨（`build.yml` 仍是靜態 matrix）。
  2026-10-21 之前 matrix 是靜態的：未指定的目標仍會開 job、建置步驟被 `if` 略過、job 卻回報
  `success`，於是誤以為 4 個 26.x NeoForge 目標建置通過，錯誤直到 `prepare-release` 第一次真正
  編譯 50 個目標才暴露。

### 目標名稱

`build.yml` → `platform-build`（17 個，PR 必經）：

`fabric-1.16.x`、`fabric-1.17-1.18.x`、`fabric-1.19.x`、`fabric-1.20.x`、`fabric-1.21.x`、
`fabric-26.x`、`neoforge-1.20.1`、`forge-1.21.1`、`forge-1.21.7`、
`forge-1.21.9`、`forge-1.21.11`、`forge-26.1.1`、`forge-26.2`、`forge-26.3`、`neoforge-1.21.1`、`neoforge-1.21.3`、
`neoforge-1.21.11`

`fabric-1.21.4-1.21.5` 這個目標已於第四輪審計（B07-004）刪除：它每個 PR 都吃掉一個完整 Loom 專案，
卻不在任何 bundle、也不在 `downloads/` 的收集範圍裡；1.21.4／1.21.5 本來就由 `fabric-1.21.x`
的 bundle 涵蓋。刪除它不影響 50 顆發布資產，所以 `downloads/` 與四份 `README.md` 都不必跟著動。

`build.yml` → `legacy-build`（7 個，各自獨立平行 job；關鍵字 `legacy` 可全選）：

`fabric-1.16.5`、`fabric-1.19.2`、`fabric-1.20.1`、`forge-1.16.5`、`forge-1.18.2`、`forge-1.19.2`、
`forge-1.20.1`

`legacy-targets.yml`（排程／手動，不擋 PR；權威清單是 `plan` job 裡那份 JSON，三個 job 的 matrix 由它過濾出來）：

`fabric-1.0-1.8.x`、`fabric-1.8-1.12.x`、`fabric-1.13.x`、`fabric-1.14-1.15.x`、`forge-legacy-1.8.9`、
`forge-legacy-1.12.2`（後兩者位於 `platforms/forge/legacy/<版本>/`，是獨立 Gradle 建置，需要 JDK 8）

`legacy-targets.yml` → `neoforge-targets`（16 個，排程／手動，不擋 PR）：

`neoforge-1.20.4`、`neoforge-1.20.6`、`neoforge-1.21`、`neoforge-1.21.2`、
`neoforge-1.21.4`、`neoforge-1.21.5`、`neoforge-1.21.6`、`neoforge-1.21.7`、`neoforge-1.21.8`、
`neoforge-1.21.9`、`neoforge-1.21.10`、`neoforge-26.1`、`neoforge-26.1.1`、`neoforge-26.1.2`、
`neoforge-26.2`、`neoforge-26.3`（1.20.x 與 1.21.x 用 JDK 21，26.x 用 JDK 25。這些目標原本只存在於 `settings.gradle`，
從來沒有被任何 workflow 建置、也沒有發布過）

`neoforge-1.20.2` **不在**清單裡：它的 `net.neoforged:neoforge:20.2.93` 在
`neoFormRuntimeDependenciesNeoForgeClasses` 這個 configuration 解析不到。POM 與 `-universal.jar`
都存在（實測 HTTP 200），所以是 plugin／layout 層的問題，不是版本打錯。

## 發布（Release）流程

Release 由 `.github/workflows/publish-release.yml` 自動建立，**不要手動上傳資產或手動開 Release**。

1. 更新 `gradle.properties` 的 `mod_version`。
2. 準備 `downloads/<mod_version>/`：**50 個**目標 JAR 加 `SHA256SUMS.txt`。這一步現在由
   `.github/workflows/prepare-release.yml` 自動完成：

   ```bash
   gh workflow run prepare-release.yml -R TWJohnJohn20116/mc-auto-translation-tool
   ```

   它會建置 50 個目標、用標準檔名 `MCAutoTranslationTool-<version>-mc<版本>-<載入器>.jar` 收集、
   產生 `SHA256SUMS.txt`、跑 `verify_release_jars.py`，然後開一個 `release/prepare-<version>` PR。
   因為用 `GITHUB_TOKEN` 開的 PR 不會觸發其他 workflow，它會順便手動觸發該分支的建置，讓分支保護
   要求的 `CI 總結` 能產生。只想煙霧測試時用 `-f targets=mc1.21.7-forge,mc1.13.x-fabric`：只指定
   部分目標時不會開 PR、也不會檢查數量是否為 50。

   **注意：GitHub Actions 目前無權建立 PR**（2026-11-14 實測）。倉庫的
   `can_approve_pull_request_reviews` 是 `false`（查詢：
   `gh api repos/<owner>/<repo>/actions/permissions/workflow`），`GITHUB_TOKEN` 走到 `gh pr create`
   會被 GraphQL 拒絕：`pull request create failed: GraphQL: GitHub Actions is not permitted to create or
   approve pull requests`。此時 **50 個目標其實都已建置成功**、`downloads/<version>` 已彙整、
   `release/prepare-<version>` 分支也已推上去，只有 PR 沒開成；不要因此重跑（重跑要再等 10～20 分鐘）。
   補救：用有權限的帳號 `gh pr create --base main --head release/prepare-<version>`，再
   `gh workflow run build.yml --ref release/prepare-<version>`。要恢復自動開 PR，把該設定改成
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
5. workflow 會驗證 50 顆 JAR 與 checksum、縮減成 **33 顆可直接安裝 JAR**（加 `SHA256SUMS.txt` 共
   34 個資產），再建立或更新 `v<mod_version>` Release；版本號含 `-` 者視為 prerelease。
   NeoForge **不做**版本範圍合併（同一顆 JAR 塞多個同 `modId` 實作會載入失敗），每個版本各一顆。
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
   33／50／51／26／16、9 處 Fabric 版本清單、23 份文件的反引號路徑與版本號、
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

## 修改 CI 的規則

- `prepare-release.yml` 的 50 筆 `TARGETS_JSON` 是「**要建置什麼**」；實際發布什麼由
  `downloads/<version>/` 決定（`SHA256SUMS.txt` 就是那份清單），`publish-release.yml` 只驗證它與
  自己一致——它**沒有**手寫的 `expected` 陣列，也沒有 `-ne <數量>`。兩者的關係是**只有前者可以
  隨時改**：
  - `TARGETS_JSON` 可以隨時改動——`prepare-release.yml` 只有 `workflow_dispatch`，改了不會觸發任何
    執行。要在**同一個 PR** 裡跟著同步的是消費端：四份 `README.md`、三份 `USER_GUIDE.md` 的表格與
    `website/app/page.tsx` 的數字與覆蓋範圍（見「發布流程」第 6 步）。
  - **不要**在 `publish-release.yml` 裡加回手寫清單或數字：它從 `downloads/` 推導，再用兩條自我
    一致關係（`assets == jars + 1`、`checksum_lines == jars`）互相驗證。手寫清單在版本 bump 之後
    必然與 `downloads/` 不一致，而 `prepare-release` 開的 PR 只 `git add -A downloads`，沒有人會
    記得改那一段。
  - 每個目標的 `project` 與 `jar_dir` 也要對得上 `settings.gradle`（`jar_dir` 是專案目錄，JAR 會在
    它的 `build/release-assets`、`build/release` 或 `build/libs` 下）。收集時是用**版本號精確比對**
    `*-<version>.jar`，不要改成「目錄裡唯一的 JAR」：本機與快取目錄常留有舊版本的 JAR。
- `prepare-release.yml` 用動態 matrix（`fromJSON`）：50 個目標的清單在 `plan` job 裡，只有被要求的
  目標才會開 runner，打錯名稱會直接以 `::error::` 失敗（`build.yml` 的靜態 matrix 遇到打錯的名稱
  只會靜默略過，所以那邊仍要用 `gh run view --json jobs` 確認）。`build.yml` 維持靜態 matrix：它是
  PR 必經路徑、目標也少，不值得為偶爾的手動篩選去改動那條路徑。
- **沒有**對 PR 開啟 Gradle 快取寫入（`cache-read-only: false`），這是刻意的：GitHub 每個倉庫的快取
  上限是 10 GB，讓每個 PR 各寫一份快取會把 `main` 的快取擠掉（LRU），反而讓每次合併後的建置變慢。
  單一 PR 內重複推送所省下的時間不值得這個代價。若確定要開，就在 `setup-gradle` 加
  `cache-read-only: false`，並先確認快取用量沒有逼近上限。
- 不要降低既有檢查強度：`check`、`verifyBundle`、`verifyLoaderSelection`、`verifyPreparedReleaseAssets`
  與 `scripts/verify_release_jars.py` 的驗證都必須保留。
- **`check` 不再包含發布驗證**（2026-10-29，第二輪審計 C2-163）：`verifyPreparedReleaseAssets` 需要
  `downloads/<mod_version>/SHA256SUMS.txt`，而它是**發布後**才存在的檔案，掛在 PR 必經的 `check`
  等同讓「改版本號」與「必經檢查」互鎖（bump 後第一次 PR 必紅，且每個無關 PR 都要重掃 50 顆 JAR）。
  現在它是獨立任務，由 `verifyPublishedRelease` 聚合，只由 `prepare-release.yml`／`release-assets`
  job 明確呼叫。改動時不要把它加回 `check`，也不要讓 `check` 依賴 `downloads/`。
- 新增或調整平台目標時，必須同步四處：`settings.gradle` 的 `platformProjects`、對應 workflow 的 matrix
  （`build.yml` 是靜態 matrix；`legacy-targets.yml` 是 `plan` job 裡那份 JSON）、`gradle.properties`
  的版本變數，以及本檔的目標名稱清單。
- **新增 26.x 平台時要同步 `build.gradle` 的 toolchain 清單**：`subprojects` 區塊只對
  `platform-fabric-26.`、`platform-forge-26.`、`platform-neoforge-26.` 開頭的專案給 Java 25
  toolchain，其餘一律 21。漏掉一個前綴，該平台的 `options.release = 25` 就會以
  `release version 25 not supported` 失敗（2026-10-06 就是漏了 `platform-neoforge-26.`，讓 4 個
  NeoForge 26.x 目標從來沒有建置成功過）。
- **新增 NeoForge 目標時要檢查 `neoforge.mods.toml` 的必填欄位**：驗證器對 `mods.toml` 與
  `neoforge.mods.toml` 共用同一條 Forge 驗證路徑，要求 `modLoader="javafml"`。漏掉時建置會成功，
  但在 `prepare-release.yml` 的「用專案的驗證器檢查」那一步以 `missing Forge metadata field` 失敗
  （2026-10-06 的 4 個 26.x toml 就是這樣）。
- **NeoForge 版本目錄只放一份 `build.gradle`**：`platforms/neoforge/<線>/versions/<版本>/`
  底下**不得**再出現 `.java`、`*.mixins.json`、`assets/` 或 `META-INF/*.toml`。Java 進入點在
  `platforms/neoforge/shared/entrypoints/<layer>/`，mixin 設定在
  `platforms/neoforge/shared/metadata/<layer>/`，載入器元資料則只有**一份**模板：
  `platforms/neoforge/shared/metadata/common/src/main/resources/META-INF/neoforge.mods.toml`。
  `shared.gradle` 會展開 `${version}`、`${loaderVersion}`、`${dependencyRange}`、`${minecraftRange}`，
  並驗證兩個 range 的起點等於該模組宣告的 `ext.neoforgeVersion` / `ext.neoforgeMinecraftVersion`
  ——19 個版本以前各留一份正文逐字相同的 toml，只差這三個值，加一條依賴要改 19 次、也沒有任何
  檢查比對彼此。1.20.2／1.20.4 的 FML 只讀 `META-INF/mods.toml`，靠
  `ext.neoforgeLoaderMetadataName = "mods.toml"` 改名，不另外維護第二份模板。其餘資源一律指向對應的
  `platforms/forge/` 目錄。`build.gradle` 的 `validateSharedPlatformLayouts` 會擋下違規（含版本目錄
  殘留的 toml），`validateNeoForgeModuleCoordinates` 會檢查座標解析、`[[mixins]]` 註冊與 Forge 層是否
  對得上 Forge 樹自己的版本表。新增 NeoForge 版本時只要在 `build.gradle` 填座標（除了
  `neoforgeVersion` 還要填 `neoforgeLoaderVersion`、`neoforgeDependencyRange`、
  `neoforgeMinecraftRange`）；只有當 NeoForge 的載入器 API 真的改變時，才新增一個 entrypoint 層。
  目前的分層（內容相同的版本共用一層）：

  | 層 | 版本 | 差異 |
  | --- | --- | --- |
  | `1.20.2-1.20.4` | 1.20.2、1.20.4 | `TickEvent`，`@Mod.EventBusSubscriber` |
  | `1.20.6` | 1.20.6 | 同 1.21 的 client，但仍沿用舊 `@Mod` 標註 |
  | `1.21-1.21.1` | 1.21、1.21.1 | `EventBusSubscriber.Bus.MOD` |
  | `1.21.2-1.21.8` | 1.21.2–1.21.8 | 去掉 `Bus.MOD` |
  | `1.21.9-1.21.11` | 1.21.9–1.21.11 | `getChat()` 移到 `gui.hud` |
  | `26.1-26.1.2` | 26.1、26.1.1、26.1.2 | 舊 `gui.getChat()`／`gui.screen()` 形式 |
  | `26.2` | 26.2 | 新 `hud.getChat()`／`gui.screen()` 形式 |
  | `26.3` | 26.3 | 與 26.2 相同，但按鍵改用 `InputConstants.Type.KEYBOARD`／`InputConstants.KEY_*`（26.2 是 `Type.KEYSYM`／`GLFW.GLFW_KEY_*`） |

  metadata 層則只有 4 種（`1.20-1.20.4`、`1.20.6`、`1.21`、`26.x`），差異在 mixin 清單
  （1.20.x 沒有 `InGameHudStatusIndicatorMixin`，26.x 沒有 `ChatHudContextMixin` 與
  `PlayerListHudContextMixin`）與 `compatibilityLevel`。
- 慢的目標不要放進 PR 必經的 `build.yml`：需要 ForgeGradle decompile 或大量舊版 remap 的目標放
  `legacy-targets.yml`。PR 的牆鐘時間由最慢的 job 決定——曾經有一個 job 序列跑 7 個舊版目標，
  讓整體變成 15.9 分；拆成各自獨立的 matrix job 平行跑之後瓶頸才回到單一目標。
  同類目標一律拆成獨立 job，不要串在同一條 Gradle 指令裡。
- **Forge／NeoForge 的建置在 PR 上條件化**：`plan` job 用 `git diff` 判斷這個 PR 有沒有動到
  Forge 相關路徑，結果放在 `forge_changed` 輸出。只有「所有變更都落在 `docs/`、`website/`、
  `downloads/`、`platforms/fabric/`、`*.md`、`LICENSE`、`.gitignore`」時，才會略過那些目標的
  **建置步驟**。這是保守策略：清單以外一律建置。
  - **不要改成 job 層級的 `if:`**：job 被略過會讓 `CI 總結` 的 `needs` 缺一項結果而卡在
    waiting。略過的必須是步驟，job 本身仍要執行並回報成功。
  - 非 PR 觸發（push `main`、排程、`workflow_dispatch`）一律建置全部目標，所以每次合併仍會
    完整驗證一輪；`workflow_dispatch` 明確指定 `targets` 時也一律照做，不受 `forge_changed` 影響。
  - 目的：Forge 家族的 Mavenizer 與 decompile 單一目標就要 3～5 分鐘，PR 只動文件、網站或
    Fabric 時是白白消耗 runner。
- **產物只在非 PR 的執行上傳**：所有 `upload-artifact` 步驟的 `if:` 都帶
  `github.event_name != 'pull_request'`，`retention-days` 一律 **3 天**。PR 是最頻繁的觸發來源，
  產物對審查沒有幫助卻會佔用儲存與頻寬（2026-10-05 之前是 7～30 天）。要取產物就手動觸發，
  或看 push `main` 的執行。
- `downloads/` 只保留目前 `mod_version` 的目錄：`prepare-release.yml` 的 `assemble` job 會在開 PR 前
  移除其他版本目錄，並用 `git add -A downloads` 把刪除一起納入。舊版本早已隨 Release 發布，
  目錄留在倉庫裡只會累積體積（2026-10-05 清理前有 22 個殘留目錄、235 MB）。
- **「這次 push 有沒有改到發布資產」的判定，拿不到資訊時必須回 true**（2026-11-14 踩到）：
  `publish-release.yml` 在 `push` 事件讀 payload 的 `commits[].added/modified/removed`，只要集合裡
  只剩 `CHANGELOG.md` 就跳過全部資產步驟、只更新 Release 說明。問題是 **squash merge 的 commit 由
  GitHub 服務端合成，payload 裡根本不帶檔案清單**，於是 `paths` 是空集合，舊寫法
  `paths - {"CHANGELOG.md"}` 也空 → 回 false → 整個發布被跳過，Release 沒建立，**run 卻回報
  success**（1.4.1-beta1 就是這樣默默沒發布，一個 177 個檔案的 squash commit 被當成「只改了
  CHANGELOG.md」）。現在改成空集合也回 true；改那段程式時要保持「拿不到資訊就全量」的方向，
  不要讓空集合再落進「只改 CHANGELOG」的分支。遇到「合併了但 Release 沒出現、run 又是綠的」，
  先看那一步的 `::notice::`，再用 `gh workflow run publish-release.yml --ref main` 補跑 ——
  `workflow_dispatch` 一律視為有變更。
- 不要為了量測而反覆觸發 workflow：每次觸發都是 20 個以上 job 的完整執行。改動請批次處理，
  一次執行驗證多項變更，不要一項一項推上去各跑一輪。
- 新增 job 時，必須把它加進 `ci-status` 的 `needs`（`build.yml`），否則它不會被彙總、分支保護也擋不住失敗。
- `website/` 由 `website` job 檢查（`pnpm install --frozen-lockfile`、`pnpm run lint`、`pnpm test`）：
  它用 `git diff` 判斷這個 PR 有沒有動到 `website/`，沒動就整條略過，所以一般 PR 幾乎零成本，
  而 Dependabot 的 npm 更新 PR 會被真的驗證。非 PR 觸發（push `main`、手動）一律執行。
  `website/tests/rendered-html.test.mjs` 的版本號與標題是**從 `app/page.tsx` 原始碼取**的
  （`releaseVersion` 與 `metadata.title`），不要改回寫死版本號——寫死的話每次發布都會讓它變紅
  （2026-10-04 就發生過：測試還停在 1.3.10，網站已經是 1.3.11）。
  **反方向沒有守**：那些關卡讀的是「產生端」（`platforms/fabric/**`、`platforms/forge/**`、
  `prepare-release.yml` 的 `TARGETS_JSON`、`gradle.properties`、`downloads/**`），但觸發條件只看
  「消費端」（`website/`、`README.md`、`docs/`）。所以「產生端變了、文件沒動」的 PR 不會啟動
  website job，數字會在 13 份文件上靜默漂移，直到下一個動到文件或網站的 PR（可能只是無關的 npm
  更新）或發布派送才紅。要補這一半得改 `scripts/ci/` 或 `build.yml` 的 `git diff` 正則
  （見 `website/README.md` 的「驗證」一節）。
- `fabric-1.0-1.8.x` 這個 bundle 覆蓋 **1.3.1～1.8.8 當中的 26 個版本**，排除 12 個上游 mappings
  有問題的版本：1.0.0～1.2.5 上游只發佈帶側別後綴的 feather（`1.0.0-client+build.3`），而
  `ploceus.featherMappings` 只會組出一般命名（`1.0.0+build.31`）；1.6.2／1.7.3／1.7.5／1.7.7 雖然
  有部分 build 的成品，但 ploceus 的 version manifest 對不上（`unable to read version details`，
  來自 `manifest/VersionDetails.java` 的解析）。這 12 個目錄已於 2026-10-29（第二輪審計 S2-128）
  **整個刪除**——它們從未被任何 workflow 建置、也沒有發布過，留著只會被誤認為可用目標。要恢復某個
  版本，必須同時（1）在 `gradle.properties` 補上 `minecraft_<底線化版本>_version`、`yarn_..._mappings`、
  `loader_..._version`、`fabric_api_..._version`（版本目錄本身已沒有 `build.gradle`，座標由樹級
  `version.gradle` 依專案名推導）、（2）加回 `settings.gradle` 的 `platformProjects` 與
  `platformDependencies`、（3）加回 bundle 的 `supportedVersions`。這個 bundle 不在 50 顆發布資產裡，所以它紅燈時對使用者沒有影響，
  但排程紅燈會掩蓋其他目標真正的失敗。
- 判斷「某個版本的 mappings 能不能用」**不能只看 artifact 有沒有回 200**：`1.6.2+build.5` 的 `.pom`
  與 `.jar` 都存在，ploceus 仍然建不起來。反過來說，**`maven-metadata.xml` 是過期不完整的**
  （它沒有列出 `1.3.1+build.31`，但那個檔案確實存在），用它判斷會得到完全錯誤的結論
  （2026-10-04 就因此誤判成「整個平台都建不起來」，實際上只有 12 個版本有問題）。
  唯一可靠的判斷方式是實際跑 CI。
- 顯示名稱一律用繁體中文（workflow 名稱、job 名稱、step 名稱），但 **artifact 名稱維持 ASCII**
  （`platform-<target>`、`release-assets` 等），因為 `gh run download -n` 與腳本會用到。
- 建置一律透過 `./.github/actions/gradle-build` 這個 composite action 執行，不要直接寫 `./gradlew`：
  它負責在疑似網路／依賴解析失敗時自動重試（`neoforge-1.20.1` 曾因暫時性 Maven 故障假紅燈一次），
  並讓所有建置的日誌格式一致。要調整重試條件時只改那個檔案，六個呼叫端不用動。
  這個 action 內必須有 `set +e`：GitHub 是用 **`bash -e`** 執行 `run:`（log 裡的 shell 就是
  `/usr/bin/bash -e`），errexit 預設開著，失敗的 `./gradlew | tee` 會直接結束整個 script，
  讓底下的重試邏輯變成死碼——上線後真的發生過一次，log 裡只看得到
  `Process completed with exit code 1`、沒有任何重試訊息。驗證這類 script 要用 `bash -e script.sh`
  模擬 runner，用 `bash script.sh` 測會測不出來。
  重試的 grep 必須用 `-i`：Gradle 的訊息大小寫不一致，ForgeGradle 外掛解析失敗吐的是小寫的
  `could not resolve plugin artifact`，區分大小寫會漏掉而直接放棄（2026-10-04 三個 job 同時中）。
- **Maven Central 的 429 是 CI 的固定風險，不是程式錯誤**（2026-11-28）：同一個 run 會同時開
  二十幾個 job，每個都向 `repo.maven.apache.org` 併發索取同一批 POM（`org.jetbrains:annotations`、
  `oshi-parent`、`guava-parent`、`slf4j-parent` 等 Loom／ForgeGradle 的傳遞依賴），中央對這種併發
  回 `429 Too Many Requests`。main 從 2026-11-14 起連續四次全量建置紅燈、每次紅的 job 都不同，
  全是這個原因。處理分兩層，都只在 CI 生效：
  - `.github/gradle/maven-central-mirror.gradle` 由 composite action 以 `--init-script` 掛入，把指向
    `repo.maven.apache.org`／`repo1.maven.org` 的 repository 改寫成 Google 的 GCS 鏡像
    `https://maven-central.storage-download.googleapis.com/maven2/`。**不要改成 `repo1.maven.org`**：
    那是中央的別名、同一個 CDN，換了沒用。`mavenCentral()` 是 Loom／ForgeGradle 自動加的，專案
    自己的 `repositories` 區塊裡找不到它，所以在專案層面補位址沒有用。
  - 重試把 `Received status code 429` 納入判定，退避改成每輪加 30 秒再疊 0–19 秒隨機抖動
    （固定 `sleep 10` 會讓二十幾個 job 同時醒來、再撞同一個窗口），`attempts` 預設 4。
  遇到只有 `Could not resolve … 429` 的紅燈時，先確認鏡像與退避有沒有生效，不要急著改依賴版本。
- `-PtargetPlatform` 吃的是**平台名稱**（`forge-1.21.7`、`fabric-1.13.x`、`neoforge-1.20.1`），
  不是發布資產名稱（`mc1.21.7-forge`）。傳錯會在 settings 評估階段立刻失敗
  （`Unknown targetPlatform 'platform-...'`，並列出所有可用值）。`prepare-release.yml` 的 `plan`
  job 會從目標名稱推導平台名稱，不要改成直接用 `matrix.target`。
- `lint` job 用 actionlint 檢查所有 workflow，runner 內建的 shellcheck 會一併檢查每個 `run:` 區塊。
  actionlint 的版本與 sha256 都寫死在 job 裡，升級時要一起改，不要改成「抓最新版」。
- `pull_request` 觸發**不可以**加 `paths` 或 `paths-ignore`：只要有一個 PR 不觸發 workflow，必要的
  `CI 總結` 檢查就會永遠停在 waiting，那個 PR 就無法合併。
- action 版本交給 `.github/dependabot.yml` 每週檢查，並用 `groups` 把所有 action 更新合成一個 PR，
  避免五個 PR 各跑一輪 25 個 job 的建置。Dependabot 開的 PR 同樣要等 `CI 總結` 綠燈。
  npm（`website/`）那組只群組 **minor／patch**，major 會個別開 PR：major 會改變行為、
  需要單獨審查，跟二十個小更新混在一起會讓整個 PR 無法合併（#69 就是這樣，網站檢查直接紅燈）。
- Job summary 有兩層：`gradle/actions/setup-gradle` 的英文摘要設為 `add-job-summary: on-failure`
  （它沒有語系參數，無法翻譯，只能在失敗時顯示）；成功時的繁中摘要由每個建置 job 最後的
  「寫入建置摘要」步驟用 `$GITHUB_STEP_SUMMARY` 產生，`ci-status` 另外寫一張彙總表。
  該步驟必須是 `if: always()`，且不得讓 job 因此變紅（取值一律加 `|| true`，缺值時顯示「未知」）。
  **那段 bash 只有一份**：`scripts/ci/write-build-summary.sh`（2026-10-29，第二輪審計 S2-221）。
  以前七個 job 各貼一份，改一處漏六處；現在各 job 只呼叫這個腳本並傳入自己的引數，
  要調整顯示格式時只改那一個檔案。
- runner 固定為 `ubuntu-24.04`，不要改回 `ubuntu-latest`：`ubuntu-latest` 將於 2026-10-19 遷移到
  Ubuntu 26，會讓 23 個建置目標同時面對環境突變。要升級時應一次性改版號並用 CI 驗證。
- 不要為了讓 CI 變綠而刪除測試或放寬驗證；要修的是程式碼。
- GitHub 運算式**沒有** `replace`、`trim` 這類字串函式；可用的只有 `contains`、`startsWith`、
  `endsWith`、`format`、`join`、`toJSON`、`fromJSON`、`hashFiles` 與狀態函式。需要字串正規化時，
  放到 `run:` 步驟用 bash 做（例如 `plan` job 用 `tr -d '[:space:]'` 剝除空白）。用到不存在的函式會讓
  整份 workflow 解析失敗：run 名稱會變成檔案路徑 `.github/workflows/build.yml`、`jobs` 數為 0。
  遇到這種症狀時，去 run 頁面的 HTML 找 `Invalid workflow file` 的訊息，裡面有行號與原因。
- 修改 workflow 後，仍需以 GitHub Actions 的實際執行結果為準，不得以「看起來沒問題」結案。

## AI 程式審查（CodeRabbit）

- **CodeRabbit 是 GitHub App（SaaS），不是本倉庫的 workflow**：它不佔 runner、不需要 API 金鑰、
  也不吃 `.github/workflows/`。2026-11-28 起已完全移除 PR-Agent（The-PR-Agent）與其所有資產——
  `ai-review.yml`、`.pr_agent.toml`、`.github/pr-agent/zh-tw.toml`、
  `scripts/ci/apply-pr-agent-zh-tw.sh` 都已刪除，不要把它們加回來。
- **設定在 `.coderabbit.yaml`**：`language: zh-TW`、`tone_instructions`、`path_filters`（排除
  `downloads/`、`build/`、lockfile、JAR 與分片）與 `path_instructions`（把專案慣例直接講給它聽：
  共用常量、`config.allows(TextKind)`、workflow 的 `paths` 禁令、版本目錄的權威來源）。
  要調整審查範圍或語氣就改那個檔案，不要動 workflow。
- **合併前必須確認 CodeRabbit 沒有未解決的意見——這是硬規則**（2026-11-28 起）：
  CodeRabbit 的意見沒處理完，不得合併。`.coderabbit.yaml` 已開 `request_changes_workflow: true`，
  CodeRabbit 在意見未解決時提交 `CHANGES_REQUESTED`，全部處理完才轉為 `APPROVED`。
  **合併前的三個檢查，缺一不可**：
  1. `gh api repos/<owner>/<repo>/pulls/<PR>/reviews --jq '.[-1] | .state'` 必須是 `APPROVED`。
     看到 `CHANGES_REQUESTED` 一律不得合併；完全沒有 review 代表 CodeRabbit 沒跑，要先讓它跑。
  2. `gh api repos/<owner>/<repo>/pulls/<PR>/comments --jq 'length'`：每一則行內意見都要處理，
     修掉或回覆說明為什麼不改；只回覆不修也要請它重審（`@coderabbitai review`）。
  3. PR 頁面若顯示 "Changes requested"，不得合併。
- **不要只看 `CodeRabbit` 這個 check 的顏色**：它的 status 只代表「審查跑完了」，完成時可能是
  `success` 也可能是 `neutral`（2026-11-28 實測就是 `neutral`），兩者都不代表意見已處理。
  真正的判準是上面第 1 點的 review 狀態。`CodeRabbit` 仍列在 `main` 的 required checks 裡，
  作用是「審查沒跑完不能合併」，但它擋不了「有意見」。
- **方案限制（2026-11-28 實測，Free 方案）**：`request_changes_workflow: true` **不會**產生
  `APPROVED` 或 `CHANGES_REQUESTED`——CodeRabbit 只留一則 `COMMENTED`，即使 `@coderabbitai review`
  重審、意見全部修完，狀態仍是 `COMMENTED`。所以第 1 點在 Free 方案下無法滿足，**以第 2、3 點
  為準**（行內意見全部處理、頁面沒有 Changes requested），並在 PR 留言記錄判斷依據。
  升級到付費方案後才需要把第 1 點當成硬條件。
- **`neutral` 可以通過 required check**（2026-11-28 實測）：`CodeRabbit` 完成時是 `neutral`，
  `mergeStateStatus` 仍為 `CLEAN`，所以它不會把 PR 卡死。它的作用就是「審查沒跑完不能合併」。
- **CodeRabbit 不會自動重審每個新 commit**：實測同一個 PR 後續 push 兩個 commit，行內意見的
  時間仍停在第一次審查，`@coderabbitai review` 也沒有產生新的 review。要確認新 commit 也被看過，
  得自己觸發並比對時間戳，不要假設 synchronize 一定會重審。
- **額度用完時怎麼辦**（2026-11-28 實測＋官方文件）：限額是**滾動時間窗口**（per developer over
  rolling time windows），不是每月一次性配額——用完後會隨時間回填，不是永久失去。用完時
  CodeRabbit 會在 PR 留下「Review limit reached」，`@coderabbitai review` 回「Review rate limited」。
  兩條路：**等窗口回填**後重試，或**在 PR 留言記錄「額度用完、未能審查」**，由維護者人工逐行
  檢視 diff 並寫下結論後合併。**不要**因此把「沒有 review 也能合併」變成常態。
  會快速燒掉額度的行為（官方文件明列）：把 commit 一個一個推上去——CodeRabbit 算的是 **push**，
  三個 commit 一起推是 1 次、分三次推是 3 次。要省額度就批次推送，或把 `auto_incremental_review`
  設成 `false`（只審第一次 push）。
- **OSS 層的額度是「每小時 1 次」**（2026-11-28 查官方 plans 表格）：`Reviews per developer per
  hour` 的 OSS 列，PR 是 **1**，而且 OSS 的 PR 限額**額外以 repository 為單位**。也就是說一次 push
  就吃掉整小時的額度——這是連續推送會立刻撞限的原因。`.coderabbit.yaml` 因此把
  `auto_incremental_review` 設成 `false`：只審第一次 push，要重審就手動 `@coderabbitai review`。
  查剩餘額度：`@coderabbitai rate limit` 或 `@coderabbitai reviews remaining?`。
- **public repo 少於 10 stars 不會自動審查**：CodeRabbit 要求在 status 留言按「Trigger review」，
  或留言 `@coderabbitai review`。本倉庫 29 stars，在自動審查範圍內。
- **沒有 BYOK**：CodeRabbit 用自家模型，**不支援帶自己的 API key**，`.coderabbit.yaml` 也不接受
  金鑰（那個檔案是公開的）。要完全自控金鑰與成本只能走自架路線——自己寫 Action 呼叫 LLM API，
  不是改設定能解決的。
- **誤報的處理**：判定為誤報時，在 PR 回覆「為什麼這則意見不適用」並請它重審，等狀態轉為
  `APPROVED` 再合併；不要直接合併略過，也不要為了消掉意見而改壞程式碼。
- **啟用方式（一次性、需要 repo 管理權）**：在 GitHub Marketplace 安裝 CodeRabbit App、只授權
  這個倉庫，之後它會自動讀 `.coderabbit.yaml`。
- 與 CI 的分工：`CI 總結` 負責「建置能不能過」，CodeRabbit 負責「程式碼該不該改」。兩者是不同層，
  不要把 CodeRabbit 的意見硬接進 `ci-status` 的 `needs`。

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
  `1.13/version-{ornithe,legacy}.gradle`、`1.14-1.15/version-stub.gradle`、`legacy/version.gradle`）。
  `settings.gradle` 的 `fabricVersionBuildScript` 依專案目錄決定套哪一份，並以相對路徑設 `buildFileName`；
  座標由 `gradle.ext.fabricVersionCoordinate` 用專案名＋慣例鍵從 `gradle.properties` 讀出
  （`minecraft_<底線化版本>_version`、`yarn_..._mappings`、`loader_..._version`、`fabric_api_..._version`），
  唯二的例外鍵（1.13.2、1.20.1）集中在 `fabricIrregularCoordinates`。新增版本只改 `platformProjects`、
  `gradle.properties` 的鍵與 bundle 的 `supportedVersions`，**不要**再新增 `versions/<版本>/build.gradle`。
- **Fabric 的 `fabric.mod.json` 每棵樹只有一份模板**：`platforms/fabric/<樹>/shared/common/src/main/resources/
  fabric.mod.json`，由該樹的 `shared.gradle` 在建置期 `expand` 出版本專屬值（1.21 樹展開 `version`、
  `fabricMinecraftVersion`、`fabricLoaderVersion`；1.0-1.8 與 1.8-1.12 樹展開 `version`、`minecraftVersion`、
  `loaderVersion`）。**不要**在 `platforms/fabric/*/versions/<版本>/src/main/resources/` 再放一份——2026-11-14
  之前那裡有 53 份只差版本號的副本（1.0-1.8 26 份、1.8-1.12 15 份、1.21 12 份），`version` 還寫成 `${version}`。
  `build.gradle` 的 `versionOwnedModMetadata` 會擋下這類檔案重新加回來。1.16、1.17-1.18、1.19、1.20 四棵樹
  早就走 `platforms/fabric/legacy/shared/common` 的同一份模板；`1.14-1.15` 的三個 stub 共用 `shared/family/1.14-1.15/src/main/resources/fabric.mod.json`（描述裡的版本號由 `${minecraftVersion}` 展開）；`1.13` 的三份仍各自保留，因為它們的描述是逐版手寫的文案，不是座標。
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
- **`TargetLanguage.displayName()` 保持各語言的自稱**（简体中文／繁體中文／日本語）：`TranslationPrompt`
  用它組提示詞，`CoreSelfTest` 也把它當契約測，不要改成語言鍵。
- **改到非 PR 路徑的程式碼要手動觸發 `legacy-targets.yml` 驗證**：`platforms/forge/shared/legacy-common`
  （Forge 1.8.9／1.12.2）與 `platforms/fabric/shared/{settings/legacy,runtime-legacy}`（Fabric 1.0–1.15）
  只在 `legacy-targets.yml` 編譯，PR 的 `主要建置` 完全看不到它們。改到那些層之後要跑
  `gh workflow run legacy-targets.yml --ref <branch>` 並確認 22 個目標全綠，否則會等到每週排程
  才發現紅燈（2026-10-22 就差點把未編譯過的 `legacy-common` 改動合進 `main`）。
- **NeoForge 複用 Forge 的層**：`neoforgeForgeLayers`（各版本 `build.gradle`）決定 NeoForge 從哪幾個
  `platforms/forge/<樹>/shared` 層取 Java 原始碼。把某個類別從那些層搬到新的共用層時，**必須同時**
  在 `platforms/neoforge/shared.gradle` 掛上新層（有例外版本時用 `neoforgeEntryLayer` 或
  `sourceLayer` 條件），並在 `platforms/neoforge/1.20.1/build.gradle` 這個手寫 `srcDirs` 也補一行。
  2026-10-22 就是漏了這一步，讓 4 個 neoforge job 全紅（#141）。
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
- 文件為三語：`docs/Zh-cn`（主）、`docs/Zh-tw`、`docs/en`；改一份時要考慮同步其餘兩份。
- 不要提交 `build/` 產物或 `hs_err_pid*.log`；也不要為了方便而修改 `.gitignore` 讓產物進版控。
- 回報時附上對應的 GitHub Actions run 連結。尚未推送、尚未經 CI 驗證的變更，必須明確說明
  「尚未經 CI 驗證」，不得描述成「已通過」。
- **不要用整顆 JAR 的位元組比對當唯一回歸判準**：ForgeGradle 產生的 `main.refmap.json` 每次建置的
  key 順序都不同（HashMap 迭代序），長度、行數、內容都一樣，位元組卻不同。比對 CI 產物時要逐 entry
  比對，並把 `main.refmap.json` 當成集合比較，否則會得到假的「有變更」。
  （2026-10-21：`forge-1.16.5` 在一次沒有任何相關改動的執行裡「變成不同」，實際 196 個 entry 完全相同，
  只有 refmap 的 key 排序換了。）
