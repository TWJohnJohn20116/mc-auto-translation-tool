# 日誌撰寫規範

本文件是 [`AGENTS.md`](../../AGENTS.md) 的細則延伸，與主檔同等效力；與主檔衝突時以主檔為準。寫 `CHANGELOG.md`、版本日誌或 GitHub Release 說明前先讀本檔。

## 兩種日誌，各寫各的

| | `CHANGELOG.md` | `docs/releases/source/<版本>.md` |
| --- | --- | --- |
| 給誰看 | 維護者、貢獻者 | 玩家 |
| 寫什麼 | 改了哪裡、為什麼、怎麼驗證 | 這版對我有什麼影響、要不要更新 |
| 語言 | 繁體中文 | 簡中、繁中、英文，**三語缺一不可** |
| 何時寫 | 每次完成值得記錄的變更 | 發版前，由 `## 待發布` 整理而成 |
| 顯示在哪 | Release 頁最下方的「完整技術紀錄」 | Release 頁主體（簡中），以及三種語言各一份的獨立文件 |

### 語言按鈕與獨立文件

每一版的 Release 頁和文件最上方，都有一排和 README 相同的語言按鈕。目前的語言會亮起並打勾，點其他語言會打開那個語言的獨立文件：

| 檔案 | 用途 | 誰來改 |
| --- | --- | --- |
| `docs/releases/source/<版本>.md` | 三語來源 | 人工撰寫，只改這一份 |
| `docs/releases/zh-cn/<版本>.md`<br>`docs/releases/zh-tw/<版本>.md`<br>`docs/releases/en/<版本>.md` | 按鈕打開的獨立文件 | 由 `release_notes.py --write` 產生，**不要手改** |

改完來源後執行下面的指令，再把來源和三份文件一起提交。這個指令只產生文字檔，不會編譯，可以在本機執行：

```powershell
python scripts/ci/release_notes.py --version <版本> --assets downloads/<版本>/release-assets.txt --write
```

三份文件缺少或過期時，CI 和發布流程都會失敗，所以按鈕不會連到舊內容或不存在的頁面。

Release 說明由 `scripts/ci/release_notes.py` 把兩者組合而成，**不要直接在 GitHub 網頁上改**：目前版本會被下一次發布流程覆蓋，舊版本則會和倉庫裡的檔案對不上。

## `CHANGELOG.md` 怎麼寫

1. 日常變更寫在最上方的 `## 待發布`；沒有這個區塊就新增。
2. 每項變更一條，格式是「**改了什麼**：為什麼改，現在有什麼不同」。關聯的 issue 或 PR 寫在粗體後面，例如 `（#229）`。
3. 發版時把待發布條目整理成 `## <mod_version> - <YYYY-MM-DD>`，放在上一個版本之前。
4. 已發布版本的區段不再修改。發現寫錯時，在 `## 待發布` 加一條更正。
5. 沒有驗證的事要寫明「尚未驗證」，不要寫成已通過。

## 版本日誌怎麼寫

### 檔案格式

來源是一個版本一個檔案，三語寫在一起方便對照，順序固定為簡中、繁中、英文：

```markdown
---
fabric: 1.13–1.21.11, 26.1–26.4.1
loader: 0.19.3
prev: 1.4.1-beta3
---

<!-- lang: zh-cn -->

### 一句话说完这一版的重点。

> [!NOTE]
> 这是测试版。最新正式版是 [v1.4](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4)。

## 新内容

- **功能名称**：玩家会看到什么不同。

## 修好的问题

- 玩家遇到的现象。

<!-- download -->

<!-- lang: zh-tw -->

（同樣的內容，繁體中文）

<!-- lang: en -->

(The same content in English)
```

### 欄位

| 欄位 | 用途 | 必填 |
| --- | --- | --- |
| `fabric` | Fabric 通用版實際支援的 Minecraft 範圍，用 `–` 連接、`, ` 分隔 | 有 `fabric-all` 時要寫 |
| `loader` | Fabric Loader 最低版本 | 有明確下限時寫 |
| `loader-from-26.4` | Minecraft 26.4 起的 Fabric Loader 下限 | 支援 26.4 以上時寫 |
| `prev` | 上一個版本，用來產生程式碼差異連結 | 除了第一版都要寫 |
| `record: no` | 不附完整技術紀錄；只用在正文已經寫完所有內容的小版本 | 否 |

`fabric` 要依 JAR 裡實際的 `fabric.mod.json` 填寫，不要照抄 README。v1.3.6 到 v1.3.11 的 README 就曾把安裝檔裡沒有的 1.16–1.16.4 寫成支援。

### 段落標題

只能用下表的標題，順序也照這張表；沒有內容的段落直接省略。三語要用同一列的標題。

| 簡體中文 | 繁體中文 | English | 放什麼 |
| --- | --- | --- | --- |
| 新内容 | 新內容 | What's new | 新功能、新支援的版本 |
| 更快更顺 | 更快更順 | Smoother play | 玩家感覺得到的效能改善 |
| 修好的问题 | 修好的問題 | Fixed | 修好的錯誤 |
| 升级前先看 | 升級前先看 | Before you update | 行為改變、限制、還沒測過的部分 |

以修復為主的版本，可以把「修好的問題」放到最前面。「下載」段落由 `<!-- download -->` 自動產生，不要自己寫檔名或下載連結。

### 提示框

重點句下面放一個提示框（只用 `[!NOTE]` 或 `[!WARNING]`），告訴讀者這版適不適合他：

- **測試版**：寫明是測試版，並連到最新正式版。
- **舊版本**：連到 `releases/latest`。
- **有嚴重問題的版本**：改用 `[!WARNING]`，寫出哪些組合會出事、該換哪一版。

出了新版本後，記得回頭更新上一版的提示框。

## 用字

1. **寫玩家看到的現象，不寫程式怎麼改。**

   | 不要這樣寫 | 改成這樣 |
   | --- | --- |
   | 修正 `outgoingChat` 以 boolean 回傳值取消事件的問題 | 開啟傳送翻譯後，每條聊天會傳送兩次 |
   | 改用 `LinkedHashSet` 做玩家名快照去重 | 大型伺服器上每 5 秒一次的卡頓來源已改寫 |

2. 「修好的問題」只描述原本的現象，不必每條都寫「修正了」。
3. 類別名、函式名、CI 執行連結留在 `CHANGELOG.md`。設定鍵、檔名、按鍵可以寫，並用反引號包住。
4. 數字要有根據，前後兩個數字都寫，例如「從 9.22 MB 減到約 7.06 MB」。不寫「大幅提升」「完美相容」這類沒有證據的話。
5. 影響到特定版本時，寫出載入器和 Minecraft 版本，例如「Forge 1.21–1.21.5」。範圍中間有缺口要寫明，例如「沒有 1.21.2」。
6. 介面名稱照遊戲內的語言檔（`platforms/shared/lang/json/.../lang/`）寫。

## 三語規則

- 三語要說同一件事，但各自用自然的說法，不要逐字硬翻。
- 繁體中文用台灣用語，不能只做字形轉換。常見的有：

  | 簡體中文 | 繁體中文 | English |
  | --- | --- | --- |
  | 设置 | 設定 | settings |
  | 文件／文件夹 | 檔案／資料夾 | file / folder |
  | 服务器 | 伺服器 | server |
  | 缓存 | 快取 | cache |
  | 质量模式 | 品質模式 | quality mode |
  | 加载器 | 載入器 | loader |
  | 密钥 | 金鑰 | key |
  | 默认 | 預設 | default |
  | 发送翻译 | 傳送翻譯 | outgoing translation |

- 改一種語言時，另外兩種要一起改。CI 會比對三語的段落順序、條目數、表格列數、圖示、提示框、版本號、反引號內容與連結，不一致就失敗。
- CI 看不出語意對不對，提交前仍要自己讀過三語。

## 橫幅

- 每種語言一張，檔案是 `docs/releases/banner/<語言>/<版本>.webp`，尺寸 1350×390。正式版亮燈，測試版不亮燈。
- **每個版本發布前，三種語言都要有專屬橫幅**，修復版也一樣。圖上要有版本號、發布日期與「正式版／測試版」招牌。
- **不要手工製圖。** 「準備發布資產」會執行 `scripts/ci/release_banner.py --version <版本>` 產生三張圖，放進發版 PR；日期取自 `CHANGELOG.md` 的版本標題，招牌依版本號決定。
- **發版 PR 的圖要先給使用者看過，同意後才能合併發布。** 圖在 PR 說明裡；PR 沒開成時看該次執行的摘要。
- 改了 `CHANGELOG.md` 的發布日期就要重新執行 `release_banner.py` 並提交。`publish-release` 會用 `--check` 核對圖上的版本號與日期，缺圖或不一致就不發布；沒有通用圖可以頂替。
- 沒有字的背景在 `docs/releases/banner/blank/`，字型是網站的 `lantern-16`／`lantern-24`。`stable.webp` 與 `preview.webp` 是舊的通用圖，不再使用。
- 本機要看圖時可以執行這支腳本，需要 `scripts/ci/banner-requirements.txt` 的 Pillow。

## 發版前檢查

- [ ] `CHANGELOG.md` 已有這一版的區段
- [ ] `docs/releases/source/<版本>.md` 三語都寫好，也都讀過一遍
- [ ] 發版 PR 裡的三語橫幅使用者看過並同意
- [ ] 三份獨立文件是最新的；PR 裡又改過 `source` 或 `CHANGELOG.md` 時，已重新執行 `release_notes.py --write`
- [ ] 每一條都能在 `CHANGELOG.md`、程式碼或實際檔案裡找到根據
- [ ] 還沒測過的項目寫進「升級前先看」
- [ ] 上一版的提示框已更新

格式檢查由 CI 的 `scripts/ci/test_release_notes.py` 執行，不要在本機跑測試。

## 修改舊版本的日誌

發布流程只會更新目前版本。舊版的安裝檔清單不在倉庫裡，先用 `gh release view <tag> --json assets --jq ".assets[].name"` 存成文字檔，當作 `--assets`。

1. 改 `docs/releases/source/<版本>.md`，執行 `--write`，把三份文件一起提交並合併到 `main`。
2. 改用 `--output <檔案>` 產生 Release 說明，再以 `gh release edit <tag> --notes-file <檔案>` 套用。

第 2 步只改說明，不動安裝檔、標題或「最新版」標記；公開頁面會立刻改變，執行前先取得使用者同意。
