# 工具腳本索引 (Scripts Overview)

此目錄包含專案的建置、測試、發布與環境調校腳本。

**這些指令只供 GitHub Actions 與已授權的環境使用；本機不得執行建置或測試（見 `AGENTS.md`）。**
下表的範例是介面說明，版本號與路徑請按當下的 `gradle.properties` 替換。`downloads/` 只追蹤 `release-assets.txt` 清單；發布用的原始 JAR 由 `prepare-release.yml` 放在 `build/prepared-release/<version>/` 並上傳為保留 30 天的 `prepared-release-<version>` Actions artifact，不會進版控。

## 常用工具

| 腳本名稱 | 語言 | 用途說明 | 使用範例 |
| :--- | :--- | :--- | :--- |
| **`build_all.ps1`** | PowerShell | 全平台全量構建（利用 8 Worker + 常駐 Daemon + Build Cache 並行編譯）。目標分組對齊 `prepare-release.yml` 的 54 個發布目標（52 個一般目標 + 2 個獨立 Forge 舊版）；根目錄與 Gradle 快取由腳本位置與 `GRADLE_USER_HOME` 推導 | `.\scripts\build_all.ps1` |
| **`build_single.ps1`** | PowerShell | 單一模組靶向編譯（自動切換對應 JDK）。實際耗時依目標與快取狀態而定，沒有固定秒數 | `.\scripts\build_single.ps1 fabric-1.21.4` |
| **`prepare_release_assets.py`** | Python 3 | 將各平台產物組裝為發布用 JAR（含超壓縮 `fabric-all.jar`、Forge／NeoForge 族群合併與 SHA256 驗證碼）；加 `--manifest-only` 時只印出 `release-assets.txt` 的內容、不解壓也不重建任何 JAR | `python scripts\prepare_release_assets.py --release-dir build\prepared-release\1.4 --output-dir build\release-assets --version 1.4` |
| **`verify_release_jars.py`** | Python 3 | 檢驗發布資產的位元碼完整性與 Fabric Loader 解壓正確性（`.class` 預設只串流讀 8 bytes 檔頭，完整性由 `--checksum-file` 的 SHA-256 負責；要逐 entry 完整讀取以恢復 CRC32 校驗時加 `--verify-class-crc`） | `python scripts\verify_release_jars.py --checksum-file build\prepared-release\1.4\SHA256SUMS.txt --require-complete-checksums build\prepared-release\1.4\*.jar` |
| **`setup_defender_exclusions.bat`**| Batch / PS | 只將專案目錄與 Gradle 快取兩個資料夾加入 Windows Defender 排除名單；刻意**不**排除 `java.exe` 程序（那會關掉整台機器的即時掃描）。專案目錄由腳本位置推導 | 右鍵 ->「以系統管理員身分執行」 |

## 內部工具 (`tools/`)

`scripts/tools/` 存放歷史版本發布組裝腳本與離線開發時的快取種子工具（如 Mojang POMs 與 Loom 鏡像快取）。平時開發無需手動調用。

- `_assemble_1_3_11_beta.py`：舊手動發布組裝流程的歷史參考實作，**不是現在的發布途徑**。
  目標清單從 `prepare-release.yml` 的 `TARGETS_JSON` 讀出（54 個，並用 `settings.gradle` 交叉驗證），
  先寫進 `downloads/<version>.staging` 驗證無誤後才替換；它仍會寫 `release-assets.txt`（與
  `prepare_release_assets` 同一份實作）。自 #229 起 `downloads/` 只追蹤清單，它在工作樹寫出的 JAR
  會被 `.gitignore` 擋下；正式流程請用 `prepare-release.yml` 上傳的 `prepared-release-<version>` artifact。
- `_build_1_3_11_beta.ps1`：已收斂為 `build_all.ps1` 的包裝，不再維護自己的（過期的 33 目標）清單。
- `_seed_forge_1182_cache.py`、`_seed_loom_jars.py`、`_seed_loom_versions.py`、`_gen_mojang_poms.py`：
  離線快取種子。快取位置集中在 `_cache_paths.py`（`GRADLE_USER_HOME` → `~/.gradle`），不再硬編 `D:\`；
  `APPDATA` 無法定位時只寫 Gradle 快取，不會把 library 寫進當前工作目錄。`_gen_mojang_poms.py`
  只在「缺目錄」或「一個 `*.jar` 都沒有」時回非零；POM 全部已存在（最常見的健康狀態）回 0。

## CI 共用腳本 (`ci/`)

- `ci/write-build-summary.sh`：`build.yml` 與 `legacy-targets.yml` 共 7 個建置 job 的繁中摘要，
  只留這一份（參數走 `TARGET`／`OUTCOME`／`ARTIFACT` 三個 env），`lint` job 會逐檔 `bash -n` 檢查語法。
- `ci/read-mod-version.sh`：`gradle.properties` 的 `mod_version` 讀取＋字元白名單的**唯一**實作。
  版本號會被拼進 `find -name` 與 `rm -rf`，所以含空白／`*`／`[`／CRLF 的值必須在這裡就被擋下。
  呼叫端：`prepare-release.yml`（`plan`）與 `publish-release.yml`（讀取並驗證發布版本）。
- `ci/derive-prepare-targets.py`：把發布資產名稱（`mc1.21.7-forge`）推導成 `-PtargetPlatform`
  吃的平台名稱（`forge-1.21.7`），推錯會在 settings 評估階段以 `Unknown targetPlatform` 失敗。
  呼叫端：`prepare-release.yml`（`plan`）。
- `ci/find_prepared_release.py`：查詢 GitHub Actions artifacts，挑出最新且未過期的 `prepared-release-<version>` 並輸出其 workflow run id；`publish-release.yml` 與 `build.yml` 的 `release-assets` job 用來 `gh run download`。可用重複的 `--branch` 限制 `workflow_run.head_branch`（正式發布只認 `main`，分支乾跑加認目前分支）。挑選邏輯的單元測試在 `ci/test_find_prepared_release.py`。
- `ci/release_banner.py`：用 `docs/releases/banner/blank/` 的背景與網站的像素字型，畫出一個版本的三語橫幅；`--check` 只核對圖上的版本號與日期。需要 `ci/banner-requirements.txt` 的 Pillow。
  呼叫端：`prepare-release.yml`（`plan`、`assemble`）、`publish-release.yml`。單元測試在 `ci/test_release_banner.py`。
- `ci/affected-targets.py`：`build.yml` 的受影響目標偵測。PR 依 `git diff` 路徑保守對應到
  目標，`workflow_dispatch` 依 `targets` 篩選，其餘全量；輸出 `platform_matrix`／`legacy_matrix`
  與 count 給 `fromJSON` 動態 matrix。路徑→目標的單元測試在 `ci/test_affected_targets.py`。
- `ci/build-targets.json`：`build.yml` 的**權威**目標清單（平台 19 筆、舊版 7 筆，共 26 筆，
  各帶 `java`／`bundle`）。`plan` 用它驗證 `-f targets=...` 的名稱，`affected-targets.py`
  直接由它產生動態 matrix；`ci/test_build_targets.py` 會交叉比對 workflow 接線與 JDK 規則。
- `ci/set-defender-exclusions.ps1`：Defender 資料夾排除的**唯一**實作，路徑全部由 `$PSScriptRoot`
  推導（批次檔不再把路徑插進 `-Command`）。Gradle 快取走 `GRADLE_USER_HOME`、未設定時退到
  `~/.gradle`（與 `tools/_cache_paths.py` 同一條規則，批次檔不再自帶一份不同的 fallback）；
  快取目錄不存在時以非零碼結束，不再讓 `Add-MpPreference` 對不存在的路徑無聲成功。
  呼叫端：`setup_defender_exclusions.bat`。

`scripts/ci/` 的 `*.sh` 由 `lint` job 逐檔 `bash -n`、`*.py` 逐檔 `py_compile`，`test_*.py` 由
`python -m unittest discover -s scripts/ci` 執行（`scripts/ci` 沒有 `__init__.py`，`discover -s scripts`
進不到這一層，所以那一步另外指定這個起點）。
