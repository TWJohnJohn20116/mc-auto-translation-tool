# CI、workflow 與建置細則

本文件是 [`AGENTS.md`](../../AGENTS.md) 的細則延伸，與主檔同等效力；與主檔衝突時以主檔為準。碰到 CI、workflow、建置目標、分支保護、驗證流程、推送或產物下載時先讀本檔。

## 唯一建置途徑：GitHub Actions

| Workflow | 檔案 | 觸發條件 | 用途 |
| --- | --- | --- | --- |
| 主要建置 | `.github/workflows/build.yml` | PR、push `main`、`workflow_dispatch` | workflow 靜態檢查（actionlint + shellcheck）、核心檢查、網站檢查（PR 動到 `website/`、`README.md` 或 `docs/` 才跑）、由 `plan` 依事件與變更路徑選出的 19 個平台目標與 7 個舊版目標（動態 matrix，各自獨立 job 平行跑）、發布資產驗證，最後由 `CI 總結` 彙總。這是 PR 必經路徑，牆鐘依變更範圍而異（實測見下方「受影響目標偵測」） |
| 舊版目標 | `.github/workflows/legacy-targets.yml` | 每週排程（週一 03:17 UTC）、`workflow_dispatch` | 4 個 Ornithe／舊版 Fabric bundle（1.3.1–1.15）、2 個獨立 Forge 1.8.9／1.12.2 建置，以及 18 個 NeoForge 目標（1.20.4～26.4.1）。這些要 remap／decompile 或跑 Minecraft Mavenizer，刻意不放在 PR 路徑 |
| 準備發布資產 | `.github/workflows/prepare-release.yml` | 只有 `workflow_dispatch` | 一鍵準備 `<mod_version>`：建置 54 個目標、收集到 `build/prepared-release/<version>/`、對完整 JAR 產生 `SHA256SUMS.txt`、跑 `verify_release_jars.py`，全量時上傳 `prepared-release-<version>` Actions artifact（原始 JAR＋checksum＋清單，保留 30 天）。同時用 `scripts/ci/release_banner.py` 與 `release_notes.py --write` 產生三語橫幅與日誌頁，橫幅另存 `release-banners-<version>` artifact。在 `main` 上再開只提交 `downloads/<version>/release-assets.txt`、橫幅與日誌頁的 PR，橫幅直接顯示在 PR 說明與執行摘要；非 `main` 只驗證與上傳 artifact，不開 PR。手動觸發，不在 PR 路徑上（一次約 10～20 分鐘牆鐘時間） |
| 發布下載資產 | `.github/workflows/publish-release.yml` | push `main`（限特定路徑）、`workflow_dispatch` | 新版本從 `prepared-release-<version>` artifact 取回原始 JAR、比對版控清單、驗證原始與可安裝 JAR 後建立 GitHub Release；push 遇到既有 Release 只更新說明，`workflow_dispatch` 可重建目前版本，`dry_run=true` 供分支乾跑驗證 |
| 部署官網 | `.github/workflows/deploy-pages.yml` | push `main`（`website/**` 或該 workflow 有變動）、`workflow_dispatch` | 以 `output: "export"` 建置 `website/`，用官方 Pages actions 部署 `website/dist/client` 到 `https://twjohnjohn20116.github.io/mc-auto-translation-tool/`；與 `build.yml` 的 `website` job 用相同的 `NEXT_PUBLIC_SITE_URL` 執行 `pnpm test`，首次啟用需管理員在 Settings → Pages 選 GitHub Actions |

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
   的執行。個別建置產物保留 **3 天**，過期就取不到；唯一的例外是發布交接用的
   `prepared-release-<version>`，保留 **30 天**（見下）。

   - 平台目標 → artifact 名稱 `platform-<target>`（內容 `platforms/**/build/libs/*.jar`）
   - 舊版目標 1.16.5–1.20.1 → artifact 名稱 `legacy-<target>`（同時涵蓋 Fabric 的 `build/libs` 與
     Forge 的 `build/release`）
   - 舊版 Fabric bundle 1.3.1–1.15 → artifact 名稱 `legacy-fabric-<target>`
   - 獨立 Forge 1.8.9／1.12.2 → artifact 名稱 `forge-legacy-1.8.9`、`forge-legacy-1.12.2`
   - 發布交接 → artifact 名稱 `prepared-release-<version>`（`build/prepared-release/<version>/` 的 54 顆
     原始 JAR、`SHA256SUMS.txt`、`release-assets.txt`）；只有 `prepare-release.yml` 全量執行會上傳，
     `publish-release.yml` 與 `build.yml` 的 `release-assets` job 下載同一份 artifact。過期就重跑 prepare-release
   - 可直接安裝的正式版 JAR → artifact 名稱 `release-assets`（`build/release-assets/*.jar` 與
     `SHA256SUMS.txt`）；只有 `build.yml` 明確要求發布驗證的 `workflow_dispatch` 才有（保留 3 天）

6. 確認你要的 job 真的有跑，而不是被略過：`gh run view <run-id> --json jobs` 中該 job 的
   `conclusion` 不能是 `skipped`。分支保護要求 **`CI 總結`**（彙總 job，**只接受 `success`**；
   `skipped` 也會讓它紅，因為這個 workflow 沒有任何 job 層級 `if`，要省成本一律用「步驟略過、
   job 成功」表達）。

### 分支保護（`main`）

`main` 已設定分支保護，要求 **`CI 總結`**（建置彙總 job）。更早的 `開 PR 時自動審查`
（PR-Agent）與 `CodeRabbit` 都已移除；自架 AI 審查的程式碼與 workflow 也已移除。若 GitHub
分支保護仍保留 `AI 審查` 必要檢查，必須同步移除。目前設定：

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
- 目標名稱必須與 `scripts/ci/build-targets.json` 完全一致。`主要建置` 的 `plan` 會先驗證名稱，
  打錯或只打逗號會直接以 `::error::` 失敗並列出可用目標；不再有「名稱打錯但 job 全部 skipped、
  整體仍成功」的假綠燈。
- **`build.yml` 與 `legacy-targets.yml` 都使用動態 matrix**：`build.yml` 的 `plan` 呼叫
  `scripts/ci/affected-targets.py`，由 `build-targets.json` 產生 `platform_matrix`／`legacy_matrix`
  與 count；`platform-build`／`legacy-build` 以 `fromJSON` 消費。沒被選到的群組整個 job 顯示
  `skipped`（不開 runner），由 `CI 總結` 對照 count 明確接受；其餘任何 `skipped` 仍算失敗。
  `legacy-targets.yml` 的 `plan` 持有自己的 24 個目標清單，依 `targets` 過濾三組 matrix。
- **`legacy-targets.yml`**：打錯的目標名稱會在 `plan` 以 `::error::` 失敗並列出可用目標；要增刪
  legacy 目標，改 `plan` 裡那份 JSON 就好，三個 job 的 matrix 會自動跟隨。
- 2026-10-21 之前 matrix 是靜態的：未指定的目標仍會開 job、建置步驟被 `if` 略過、job 卻回報
  `success`，於是誤以為 4 個 26.x NeoForge 目標建置通過，錯誤直到 `prepare-release` 第一次真正
  編譯 50 個目標才暴露。

### 目標名稱

`build.yml` → `platform-build`（19 個，PR 必經）：

`fabric-1.16.x`、`fabric-1.17-1.18.x`、`fabric-1.19.x`、`fabric-1.20.x`、`fabric-1.21.x`、
`fabric-26.x`、`neoforge-1.20.1`、`forge-1.21.1`、`forge-1.21.7`、
`forge-1.21.9`、`forge-1.21.11`、`forge-26.1.1`、`forge-26.2`、`forge-26.3`、`forge-26.4`、`forge-26.4.1`、`neoforge-1.21.1`、`neoforge-1.21.3`、
`neoforge-1.21.11`

`fabric-1.21.4-1.21.5` 這個目標已於第四輪審計（B07-004）刪除：它每個 PR 都吃掉一個完整 Loom 專案，
卻不在任何 bundle、也不在 `downloads/` 的收集範圍裡；1.21.4／1.21.5 本來就由 `fabric-1.21.x`
的 bundle 涵蓋。刪除它不影響 54 顆發布資產，所以 `downloads/` 與四份 `README.md` 都不必跟著動。

`build.yml` → `legacy-build`（7 個，各自獨立平行 job；關鍵字 `legacy` 可全選）：

`fabric-1.16.5`、`fabric-1.19.2`、`fabric-1.20.1`、`forge-1.16.5`、`forge-1.18.2`、`forge-1.19.2`、
`forge-1.20.1`

`legacy-targets.yml`（排程／手動，不擋 PR；權威清單是 `plan` job 裡那份 JSON，三個 job 的 matrix 由它過濾出來）：

`fabric-1.0-1.8.x`、`fabric-1.8-1.12.x`、`fabric-1.13.x`、`fabric-1.14-1.15.x`、`forge-legacy-1.8.9`、
`forge-legacy-1.12.2`（後兩者位於 `platforms/forge/legacy/<版本>/`，是獨立 Gradle 建置，需要 JDK 8）

`legacy-targets.yml` → `neoforge-targets`（18 個，排程／手動，不擋 PR）：

`neoforge-1.20.4`、`neoforge-1.20.6`、`neoforge-1.21`、`neoforge-1.21.2`、
`neoforge-1.21.4`、`neoforge-1.21.5`、`neoforge-1.21.6`、`neoforge-1.21.7`、`neoforge-1.21.8`、
`neoforge-1.21.9`、`neoforge-1.21.10`、`neoforge-26.1`、`neoforge-26.1.1`、`neoforge-26.1.2`、
`neoforge-26.2`、`neoforge-26.3`、`neoforge-26.4`、`neoforge-26.4.1`（1.20.x 與 1.21.x 用 JDK 21，26.x 用 JDK 25。這些目標原本只存在於 `settings.gradle`，
從來沒有被任何 workflow 建置、也沒有發布過）

`neoforge-1.20.2` **不在**清單裡：它的 `net.neoforged:neoforge:20.2.93` 在
`neoFormRuntimeDependenciesNeoForgeClasses` 這個 configuration 解析不到。POM 與 `-universal.jar`
都存在（實測 HTTP 200），所以是 plugin／layout 層的問題，不是版本打錯。


## 修改 CI 的規則

- `prepare-release.yml` 的 54 筆 `TARGETS_JSON`（52 個一般目標 + 2 個獨立 Forge 舊版）是「**要建置什麼**」；
  實際發布什麼由全量執行上傳的 `prepared-release-<version>` artifact 決定：其中的 `SHA256SUMS.txt` 是
  原始 JAR 的清單，`release-assets.txt` 是 PR 提交、審查過的可安裝清單。`publish-release.yml` 沒有手寫的
  `expected` 陣列，也沒有 `-ne <數量>`；它從 artifact 下載、驗證，再把實際縮減出的清單與版控清單 `cmp`。
  兩者的關係是**只有前者可以隨時改**：
  - `TARGETS_JSON` 可以隨時改動——`prepare-release.yml` 只有 `workflow_dispatch`，改了不會觸發任何
    執行。要在**同一個 PR** 裡跟著同步的是消費端：四份 `README.md`、三份 `USER_GUIDE.md` 的表格與
    `website/app/page.tsx` 的數字與覆蓋範圍（見「發布流程」第 6 步）。
  - **不要**在 `publish-release.yml` 裡加回手寫清單或數字：它從 artifact 的 `SHA256SUMS.txt` 推導原始 JAR，
    再用兩條自我一致關係（`assets == jars + 1`、`checksum_lines == jars`）驗證可安裝資產，並以 `cmp`
    確認 artifact 內與實際縮減後的 `release-assets.txt` 都等於 `downloads/<version>/release-assets.txt`。
    手寫清單在版本 bump 之後必然漂移，而 `prepare-release` 開的 PR 只 `git add -A downloads docs/releases`（清單、橫幅與日誌頁），
    沒有人會記得改那一段。
  - 每個目標的 `project` 與 `jar_dir` 也要對得上 `settings.gradle`（`jar_dir` 是專案目錄，JAR 會在
    它的 `build/release-assets`、`build/release` 或 `build/libs` 下）。收集時是用**版本號精確比對**
    `*-<version>.jar`，不要改成「目錄裡唯一的 JAR」：本機與快取目錄常留有舊版本的 JAR。
  - **二進位產物不進版控（#229）**：`downloads/` 只追蹤 `release-assets.txt`，`.gitignore` 擋下
    `downloads/**/*.jar`、`downloads/**/*.jar.part-*` 與 `*.jar.part-*`；不要恢復 `!downloads/**` 的放行規則，
    也不要把 artifact 解到 repo 後 commit。prepared artifact 直接存完整 JAR，新流程不再切 `.part-aa` 分片。
- `prepare-release.yml` 用動態 matrix（`fromJSON`）：54 個目標的清單在 `plan` job 裡，只有被要求的
  目標才會開 runner，打錯名稱會直接以 `::error::` 失敗。`build.yml` 現在同樣使用 `plan`＋動態
  matrix，但矩陣來源是 `scripts/ci/build-targets.json`，並多了 PR 的受影響目標偵測（見下方）。
- **沒有**對 PR 開啟 Gradle 快取寫入（`cache-read-only: false`），這是刻意的：GitHub 每個倉庫的快取
  上限是 10 GB，讓每個 PR 各寫一份快取會把 `main` 的快取擠掉（LRU），反而讓每次合併後的建置變慢。
  單一 PR 內重複推送所省下的時間不值得這個代價。若確定要開，就在 `setup-gradle` 加
  `cache-read-only: false`，並先確認快取用量沒有逼近上限。
- 不要降低既有檢查強度：`check`、`verifyBundle`、`verifyLoaderSelection`、`verifyPreparedReleaseAssets`
  與 `scripts/verify_release_jars.py` 的驗證都必須保留。
- **`check` 不再包含發布驗證**（2026-10-29，第二輪審計 C2-163）：`verifyPreparedReleaseAssets` 需要
  `downloads/<mod_version>` 的原始 JAR 與 `SHA256SUMS.txt`，而它們只在發布準備時由 artifact 提供，
  掛在 PR 必經的 `check` 等同讓「改版本號」與「必經檢查」互鎖。現在它是獨立任務，由 `verifyPublishedRelease`
  聚合：`build.yml` 的 `release-assets` job 只在 `workflow_dispatch` 且清單存在（或指定 `release`）時，
  先用 `scripts/ci/find_prepared_release.py` 找到 `prepared-release-<version>`、`gh run download` 後把原始 JAR
  與 checksum 還原到 runner 的 `downloads/<version>/`（只寫 runner，不進版控），再跑既有的
  `verifyPublishedRelease` 與 8 個 `verifyPreparedReleaseBundle`；`prepare-release.yml` 則直接以腳本驗證。
  改動時不要把它加回 `check`，也不要讓 `check` 依賴 `downloads/`。
- 新增或調整平台目標時，必須同步四處：`settings.gradle` 的 `platformProjects`、`build.yml` 的權威清單
  `scripts/ci/build-targets.json`（動態 matrix 由此投影；`legacy-targets.yml` 是 `plan` job 裡那份
  JSON）、`gradle.properties` 的版本變數，以及本檔的目標名稱清單。若新增版本樹或共用目錄，也要同步
  `scripts/ci/affected-targets.py` 的路徑對應與 `scripts/ci/test_affected_targets.py`。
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
  | `26.4` | 26.4、26.4.1 | 兩版共用 NeoForge entrypoint 層 `26.4`（目前兩個 entrypoint 與 26.3 相同）；差異在重用的 Forge `api/26.4` 調適層、FML `[10,)` 與 resource pack format 104。Forge 67.0.0 用於 26.4，Forge 68.0.2 用於 26.4.1 |

  metadata 層則只有 4 種（`1.20-1.20.4`、`1.20.6`、`1.21`、`26.x`），差異在 mixin 清單
  （1.20.x 沒有 `InGameHudStatusIndicatorMixin`，26.x 沒有 `ChatHudContextMixin`；`PlayerListHudContextMixin` 已登記）與 `compatibilityLevel`。
- 慢的目標不要放進 PR 必經的 `build.yml`：需要 ForgeGradle decompile 或大量舊版 remap 的目標放
  `legacy-targets.yml`。PR 的牆鐘時間由最慢的 job 決定——曾經有一個 job 序列跑 7 個舊版目標，
  讓整體變成 15.9 分；拆成各自獨立的 matrix job 平行跑之後瓶頸才回到單一目標。
  同類目標一律拆成獨立 job，不要串在同一條 Gradle 指令裡。
- **受影響目標偵測（#221）**：`build.yml` 的 `plan` 依事件決定模式，再呼叫
  `scripts/ci/affected-targets.py` 產生 `platform_matrix`／`legacy_matrix` 與 count：
  - `push main`、未指定 `targets` 的 `workflow_dispatch` → `all`：全部 19＋7 個目標照常建置，
    作為合併後的兜底。
  - 指定 `targets` 的 `workflow_dispatch` → `requested`：只建置點名的目標；`legacy` 選 7 個舊版
    目標、`release` 不選建置目標（發布資產由 `release_verify` 另行驅動）。
  - PR → `changed`：用 `git diff --no-renames --name-only FETCH_HEAD HEAD` 取得變更路徑，再保守對應。
    文件（`docs/`、`*.md`）、`website/`、`downloads/`、`.gitignore` 不觸發建置；但 `LICENSE` 與
    `docs/en/THIRD_PARTY_OFFLINE.md` 會被打包進每顆 JAR，仍全量建置。
  - 共用層（`translator-core/`、`build.gradle`、`settings.gradle`、`gradle.properties`、`gradle/`、
    wrapper、`.github/`、`scripts/`）與任何無法辨識的路徑一律全量。`platforms/forge/26.x` 只建
    Forge 26.x（NeoForge 26.x 不在 build.yml）；`platforms/forge/1.21` 同時建 Forge 與 NeoForge 的
    1.21 目標（NeoForge 重用 Forge 1.21 來源）；`platforms/forge/modern/1.20.1` 同時建 legacy
    `forge-1.20.1` 與 `neoforge-1.20.1`；`platforms/forge/shared/` 建所有 Forge／NeoForge 目標。
  - Fabric 依版本樹映射：`1.16` 建 `fabric-1.16.x` 與 legacy `fabric-1.16.5`；`1.19`、`1.20` 同理
    含 legacy 的 `1.19.2`／`1.20.1`；`1.21/shared/screens/1.20.1-1.21.11` 與 `input/pre-1.21.9`
    同時建 `fabric-1.21.x`、`fabric-1.20.x`、`fabric-1.20.1`（1.20.x 共用這兩個層）；
    `platforms/fabric/shared/`、`legacy/`、`modmenu/`、`bundles/` 等共用目錄建所有 Fabric 目標。
    只由 `legacy-targets.yml` 建置的樹（`platforms/forge/legacy/`、Fabric 1.0–1.15、
    `platforms/neoforge/1.20/` 與 `26.x/`）不選任何 build.yml 目標。
  - 空矩陣不能傳給 GitHub，所以腳本輸出只有 `none` 的哨兵；`platform-build`／`legacy-build` 的
    job 層級 `if` 讀 count，`0` 時整批略過（不開 runner）。`CI 總結` 只在 `plan` 成功且對應 count
    為 `0` 時接受該矩陣 job 為 `skipped`；count>0 卻 skipped、count=0 卻真的跑、或 count 不是數字
    都會失敗。其他 job 仍只接受 `success`，`skipped` 不再被一律當通過。
  - 新增版本樹或共用目錄時，必須同步更新 `scripts/ci/affected-targets.py` 的路徑對應與
    `scripts/ci/test_affected_targets.py`；不確定時回傳全量，不要靠目錄名稱猜。
  - 建置 job 的 checkout 以 `sparse-checkout-cone-mode: false`＋`/*`、`!/downloads/` 排除清單目錄；
    `downloads/` 現在只有數 KB 的 `release-assets.txt`，`release-assets` job 保留完整 checkout 並從
    prepared artifact 還原原始 JAR 到 runner。`website` 改用 `fetch-depth: 1`，需要比對 base 時再
    `git fetch --no-tags --depth=1 origin "$BASE_REF"`，不再拉完整 `.git` 歷史。
  - 實測牆鐘（2026-12-26，GitHub Actions run 建立至結束）：全量 26 目標的 PR #224（動到 `.github/workflows`）9 分 48 秒；只動 `docs/agent/CI.md` 的 PR 50 秒（平台／舊版皆 0 個建置 job）；只動 `platforms/fabric/26.x` 的 PR 2 分 33 秒（只建 `fabric-26.x`）；`workflow_dispatch` 指定 `targets=fabric-1.16.x` 2 分 20 秒（只建該目標）。以上是單次實測，牆鐘仍受 runner 排隊與快取狀態影響。
- **產物只在非 PR 的執行上傳**：個別建置的 `upload-artifact` 步驟都帶 `github.event_name != 'pull_request'`，
  `retention-days` 是 **3 天**；PR 是最頻繁的觸發來源，產物對審查沒有幫助卻會佔用儲存與頻寬。
  唯一例外是 `prepare-release.yml` 的 `prepared-release-<version>`：它只在全量 `workflow_dispatch` 上傳、
  保留 **30 天**，是 `publish-release` 與 `build.yml` 發布驗證共用的交接產物；同一次執行也會上傳幾百 KB 的
  `release-banners-<version>` 供預覽橫幅。PR 本身仍不上傳任何產物。
  要取個別建置產物就手動觸發或看 push `main` 的執行。
- `downloads/` 只保留目前 `mod_version` 的目錄，且目錄裡只有 `release-assets.txt`：`prepare-release.yml` 的
  `assemble` job 會在開 PR 前移除其他版本目錄，`git add -A downloads` 只會納入清單的新增與舊清單刪除。
  舊版本早已隨 Release 發布；先前把 JAR 分片提交進 git 讓每版永久膨脹約 50MB（#229），現在二進位只走
  Actions artifact 與 GitHub Releases。
- **發布模式判定：拿不到 push 變更資訊時必須保守處理**（2026-11-14 踩到）：
  `publish-release.yml` 的「決定發布模式」在 `push` 事件讀 payload 的 `commits[].added/modified/removed`：
  只有 `CHANGELOG.md` 時走 `notes`（只更新 Release 說明）。**squash merge 的 commit 由 GitHub 服務端合成，
  payload 裡根本不帶檔案清單**，舊寫法把空集合當成「只改了 CHANGELOG.md」，1.4.1-beta1 因此整個發布被跳過、
  Release 沒建立而 run 回報 success。現在空集合或截斷（≥20 筆）一律當成有變更；接著查 `gh release view $TAG`：
  已存在（包含舊流程發布的 beta4）→ `notes`，不覆寫已上架資產；不存在 → `assets`，下載
  `prepared-release-<version>` artifact 重新驗證上架。`workflow_dispatch` 一律走 `assets`（可用來重建目前版本），
  勾選 `dry_run=true` 時只允許在分支驗證、不建立或修改 Release。遇到「合併了新版本但 Release 沒出現」，
  先看 `::notice::` 與 `prepared-release-<version>` artifact 是否還在 30 天保留期內，再用
  `gh workflow run publish-release.yml -R TWJohnJohn20116/mc-auto-translation-tool --ref main` 補跑。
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
  （見 `website/README.md` 的「驗證」一節）。website job 的 checkout 已改 `fetch-depth: 1`，只在需要
  比對 base 時單獨淺抓 `$BASE_REF`，不要改回 `fetch-depth: 0`。
- `fabric-1.0-1.8.x` 這個 bundle 覆蓋 **1.3.1～1.8.8 當中的 26 個版本**，排除 12 個上游 mappings
  有問題的版本：1.0.0～1.2.5 上游只發佈帶側別後綴的 feather（`1.0.0-client+build.3`），而
  `ploceus.featherMappings` 只會組出一般命名（`1.0.0+build.31`）；1.6.2／1.7.3／1.7.5／1.7.7 雖然
  有部分 build 的成品，但 ploceus 的 version manifest 對不上（`unable to read version details`，
  來自 `manifest/VersionDetails.java` 的解析）。這 12 個目錄已於 2026-10-29（第二輪審計 S2-128）
  **整個刪除**——它們從未被任何 workflow 建置、也沒有發布過，留著只會被誤認為可用目標。要恢復某個
  版本，必須同時（1）在 `gradle.properties` 補上 `minecraft_<底線化版本>_version`、`yarn_..._mappings`、
  `loader_..._version`、`fabric_api_..._version`（版本目錄本身已沒有 `build.gradle`，座標由樹級
  `version.gradle` 依專案名推導）、（2）加回 `settings.gradle` 的 `platformProjects` 與
  `platformDependencies`、（3）加回 bundle 的 `supportedVersions`。這個 bundle 不在 54 顆發布資產裡，所以它紅燈時對使用者沒有影響，
  但排程紅燈會掩蓋其他目標真正的失敗。
- 判斷「某個版本的 mappings 能不能用」**不能只看 artifact 有沒有回 200**：`1.6.2+build.5` 的 `.pom`
  與 `.jar` 都存在，ploceus 仍然建不起來。反過來說，**`maven-metadata.xml` 是過期不完整的**
  （它沒有列出 `1.3.1+build.31`，但那個檔案確實存在），用它判斷會得到完全錯誤的結論
  （2026-10-04 就因此誤判成「整個平台都建不起來」，實際上只有 12 個版本有問題）。
  唯一可靠的判斷方式是實際跑 CI。
- 顯示名稱一律用繁體中文（workflow 名稱、job 名稱、step 名稱），但 **artifact 名稱維持 ASCII**
  （`platform-<target>`、`release-assets`、`prepared-release-<version>` 等），因為 `gh run download -n` 與腳本會用到。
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
  Ubuntu 26，會讓 24 個建置目標同時面對環境突變。要升級時應一次性改版號並用 CI 驗證。
- 不要為了讓 CI 變綠而刪除測試或放寬驗證；要修的是程式碼。
- GitHub 運算式**沒有** `replace`、`trim` 這類字串函式；可用的只有 `contains`、`startsWith`、
  `endsWith`、`format`、`join`、`toJSON`、`fromJSON`、`hashFiles` 與狀態函式。需要字串正規化時，
  放到 `run:` 步驟用 bash 做（例如 `plan` job 用 `tr -d '[:space:]'` 剝除空白）。用到不存在的函式會讓
  整份 workflow 解析失敗：run 名稱會變成檔案路徑 `.github/workflows/build.yml`、`jobs` 數為 0。
  遇到這種症狀時，去 run 頁面的 HTML 找 `Invalid workflow file` 的訊息，裡面有行號與原因。
- 修改 workflow 後，仍需以 GitHub Actions 的實際執行結果為準，不得以「看起來沒問題」結案。
