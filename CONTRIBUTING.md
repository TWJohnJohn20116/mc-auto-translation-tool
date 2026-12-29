# 貢獻指南

謝謝你願意幫忙。回報問題和送程式碼都算貢獻。

## 回報問題與建議

請到 [新增 Issue](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/issues/new/choose) 選對應的表單：

| 表單 | 什麼時候用 |
| --- | --- |
| 🐛 問題回報 | 功能不正常、顯示錯誤、設定沒有生效 |
| 💥 當機 | 遊戲打不開、閃退、卡死 |
| 🌐 翻譯問題 | 漏翻、錯翻、顏色或排版跑掉 |
| 🧩 版本與模組相容 | 想支援新版本，或和其他模組衝突 |
| ✨ 功能建議 | 新功能或體驗改進 |
| 🛠 工程改進 | 重構、測試、建置與發布流程 |

安全問題不要公開發 Issue，請看 [`SECURITY.md`](SECURITY.md)。
公開頁面上不要貼 API Key、伺服器位址或私人聊天。

## 送出 Pull Request

1. 從最新的 `main` 開分支。一個 PR 只處理一件事。
2. **不要在本機建置後就當作驗證過**：本專案以 GitHub Actions 的結果為準，詳見 [`docs/agent/CI.md`](docs/agent/CI.md)。
3. 改到平台共用層、`translator-core`、設定或測試前，先讀 [`docs/agent/CONVENTIONS.md`](docs/agent/CONVENTIONS.md)。
4. Commit 與 PR 標題用 Conventional Commits，主旨寫繁體中文，例如 `fix(fabric): 修正設定畫面的捲動位置`。
5. 值得記錄的變更寫進 `CHANGELOG.md` 最上方的「待發布」區塊。
6. 使用者文件有簡中、繁中、英文三份（`docs/Zh-cn`、`docs/Zh-tw`、`docs/en`），改一份請同步其他兩份。
7. 照 PR 範本填寫；`CI 總結` 通過後才能合併。

完整的專案規則在 [`AGENTS.md`](AGENTS.md)。貢獻的內容以本專案的 [MIT License](LICENSE) 授權。

## English

Report problems through the [issue forms](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/issues/new/choose);
report security issues privately as described in [`SECURITY.md`](SECURITY.md).

For pull requests: branch from the latest `main`, keep one topic per PR, use Conventional Commits,
keep the three language versions of the user documentation in step, and add notable changes to the
pending section of `CHANGELOG.md`. GitHub Actions is the reference for verification, and the
`CI 總結` check must pass before merging.
