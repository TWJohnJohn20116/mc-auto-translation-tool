# Legacy Forge Modules (1.8.9 & 1.12.2)

本目錄存放 Minecraft 1.8.9 與 1.12.2 的 Forge 獨立模組工程。

## 架構說明

Minecraft 1.8.9 與 1.12.2 的官方構建外掛為 **ForgeGradle 2.x / 3.x**，該版本歷史悠久且強制依賴 **Gradle 4.x 以下** 與 **Java 8**。
由於其 Gradle DSL 語法與現代 Gradle 8.x 完全不相容，因此本目錄下的兩個版本各自擁有獨立的 `gradlew` 封裝，不作為根專案的 subproject 註冊。

* `1.8.9/`: Forge 1.8.9-11.15.1.2318 (Java 8)
* `1.12.2/`: Forge 1.12.2-14.23.5.2860 (Java 8)

畫面、執行環境與翻譯來自 `platforms/shared/client`，`shared/` 只有入口、把遊戲接上共用程式的 `GameHooks`，
以及代替 mixin 的 `GameTransformer`；每個插入位置由 `verifyHooks` 在建置時檢查。兩個版本目錄各自只留下遊戲不同的部分：
`ForgeEvents`（載入器事件）與 `OwnHooks`（只屬於該版本的插入位置）。

## 編譯方式

可直接透過全平台構建工具或單模組工具編譯：
```powershell
.\scripts\build_single.ps1 1.8.9
.\scripts\build_single.ps1 1.12.2
```
或進入該目錄手動執行：
```powershell
.\gradlew.bat build
```
