# 构建说明

[简体中文](BUILDING.md) · [繁體中文](../Zh-tw/BUILDING.md) · [English](../en/BUILDING.md) · [返回简中 README](README.md)

项目由一个兼容 Java 8 的通用核心、各版本 Fabric、Forge、NeoForge 模块，以及两个独立旧 Forge 构建组成。
旧 ForgeGradle 使用各自的 Wrapper 与 JDK。

## 选择根构建平台

根构建默认只注册 `translator-core`。使用完整任务路径时，Gradle 会自动注册指定平台及整合包依赖模块：

```bash
./gradlew :platform-forge-1.21.1:build
```

IDE 导入、查看项目或同时处理多个平台时，可明确指定稳定的选择器：

```bash
./gradlew -PtargetPlatform=forge-1.21.1 projects
./gradlew -PtargetPlatform=fabric-1.21.11,neoforge-1.21.1 projects
./gradlew -PtargetPlatform=all projects
```

简写名称省略 `platform-` 前缀；`fabric-1.21.x` 等整合包会自动加入所有精确版本实现。
旧有 `FORGE_TARGET` 仍保留兼容性。

根构建使用 Gradle Java Toolchain：核心至 Minecraft 1.21.x 使用 JDK 21 编译，26.x 自动选择 JDK 25；
现有 `options.release` 仍分别生成 Java 8、17、21 或 25 字节码。`JAVA_HOME` 失效时，两个 Wrapper
会改用 `PATH` 中可执行的 `java`。仅做本地兼容性诊断时可用
`-PtoolchainVersion=25` 覆盖根构建的编译 Toolchain；正式发布仍必须分别使用目标要求的
JDK 21／25 完成全量构建，不能用此参数替代运行时验证。

## Fabric 26.x 单一 JAR

需要 JDK 25 或更高版本：

```bash
./gradlew :platform-fabric-26.x:build
```

输出位于 `platforms/fabric/26.x/bundle/build/libs/`。这个单一 JAR 支持当前已有适配的
Minecraft 26.x 版本：26.1、26.1.1、26.1.2、26.2 与 26.3。它内嵌五个精确版本实现，再由 Fabric Loader
选择匹配实现；构建会检查每个内嵌 JAR，并为全部五个版本执行真实 Loader 解析测试。

## 单一 Fabric 1.17/1.18 JAR

需要 JDK 17。请将 Gradle 发行版和依赖缓存放在 D: 盘，并设置 `GRADLE_USER_HOME`：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.17-1.18.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.17-1.18/bundle/build/libs/`。该包内嵌 1.17、1.17.1、1.18、1.18.1
和 1.18.2 的精确版本实现；Fabric Loader 会选择匹配实现，构建会验证全部五个选择。

## 单一 Fabric 1.19.x JAR

需要 JDK 17：

```bash
./gradlew :platform-fabric-1.19.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.19/bundle/build/libs/`。该包内嵌 Minecraft 1.19、1.19.1、1.19.2、
1.19.3 和 1.19.4 的精确版本实现；Fabric Loader 会选择匹配实现，构建会验证全部五个选择。

## 单一 Fabric 1.20.x JAR

Minecraft 1.20 至 1.20.4 需要 JDK 17；1.20.5 和 1.20.6 需要 JDK 21。该包可使用 JDK 21 或更高版本构建。

```bash
./gradlew :platform-fabric-1.20.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.20/bundle/build/libs/`。这个单一 JAR 内嵌 1.20、1.20.1、1.20.2、1.20.3、
1.20.4、1.20.5 和 1.20.6 的精确版本实现；Fabric Loader 会选择匹配实现，构建会验证全部七个选择。

## 单一 Fabric 1.16.x JAR

Minecraft 1.16 系列需要 JDK 8。请将 Gradle 缓存放在 D: 盘：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.16.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.16/bundle/build/libs/`。该包内嵌 1.16 至 1.16.5 的精确版本实现；
Fabric Loader 会选择匹配实现，构建会验证全部六个选择。

## Fabric 1.21.x 单一 JAR

需要 JDK 21 或更高版本：

```bash
./gradlew :platform-fabric-1.21.x:build
```

输出位于 `platforms/fabric/1.21/bundle/build/libs/`。这个单一 JAR 支持从 1.21 到 1.21.11 的全部
十二个正式 1.21 版本；它内嵌十二个精确版本实现，再由 Fabric Loader 选择匹配实现。
构建会检查每个内嵌 JAR，并为全部十二个版本执行真实 Loader 解析测试。

## 1.21.11 Fabric

需要 JDK 21 或更高版本：

```bash
./gradlew :platform-fabric-1.21.11:build
```

输出位于 `platforms/fabric/1.21/versions/1.21.11/build/libs/`。

## 1.21.5 与 1.21.4 Fabric

需要 JDK 21 或更高版本：

```bash
./gradlew :platform-fabric-1.21.5:build :platform-fabric-1.21.4:build
```

输出分别位于对应模块的 `build/libs/`。

## 26.x Forge

使用 JDK 25，并在一次建置中选择一个精确目标：

```powershell
./gradlew.bat -PtargetPlatform=forge-26.2 :platform-forge-26.2:build
```

可将 `26.2` 替换为 `26.1`、`26.1.1` 或 `26.1.2`。输出位于 `platforms/forge/26.x/versions/<版本>/build/libs/`。26.1.2 与 26.2 之间的 Forge API 差异由独立适配器处理，每个 JAR 都声明精确的 Minecraft 版本范围。

## 1.21.x Forge

使用 JDK 21。Forge 发布了 Minecraft 1.21、1.21.1 以及 1.21.3 至 1.21.11；Minecraft 1.21.2 没有 Forge 构建。请选择精确目标，避免一次配置所有 ForgeGradle 映射工作区：

```powershell
./gradlew.bat -PtargetPlatform=forge-1.21.10 :platform-forge-1.21.10:build
```

可将 `1.21.10` 替换为 `1.21`、`1.21.1` 或 `1.21.3` 至 `1.21.11` 中的版本。输出位于 `platforms/forge/1.21/versions/<版本>/build/libs/`，每个 JAR 都声明精确的 Minecraft 版本范围。

## 1.20.1 Fabric

需要 JDK 17 或更高版本：

```bash
./gradlew :platform-fabric-1.20.1:build
```

输出位于 `platforms/fabric/1.20/versions/1.20.1/build/libs/`。1.16.5／1.19.2／1.20.1 的专案分别在 `platforms/fabric/1.16/versions/1.16.5`、`platforms/fabric/1.19/versions/1.19.2`、`platforms/fabric/1.20/versions/1.20.1`（见 `settings.gradle` 的 `projectDir`）。

## 1.20.1 Forge

需要 JDK 17 或更高版本：

```bash
./gradlew :platform-forge-1.20.1:build
```

Forge 47.4.10 从官方 Maven 解析。1.20.1 仍需将 Mojmap 开发产物转换为 SRG 运行时
命名。构建产物会标记为 `-dev.jar` 与 `-runtime.jar`；发布时使用 `build/release/` 中的标准命名 JAR。

## 1.18.2 Forge

需要 JDK 17 或更高版本：

```bash
./gradlew :platform-forge-1.18.2:build
```

Forge 40.2.21 从 Forge 官方 Maven 解析。发布时应使用
`platforms/forge/modern/1.18.2/build/release/` 中包含运行时映射与 Mixin refmap 的标准命名 JAR。
画面与翻译来自 `platforms/shared/client`，与其他版本相同。

## 1.19.2 Forge

需要 JDK 17 或更高版本：

```bash
./gradlew :platform-forge-1.19.2:build
```

Forge 43.5.2 从 Forge 官方 Maven 解析。发布时应使用
`platforms/forge/modern/1.19.2/build/release/` 中包含运行时映射与 Mixin refmap 的标准命名 JAR。

## 1.19.2 Fabric

需要 JDK 17 或更高版本：

```bash
./gradlew :platform-fabric-1.19.2:build
```

## 1.16.5 Forge

该适配输出 Java 8 字节码，并使用 Forge 36.2.42：

```bash
./gradlew :platform-forge-1.16.5:build
```

发布时使用 `platforms/forge/modern/1.16.5/build/release/` 中的标准命名运行时 JAR。

## 单一 Fabric 1.14/1.15 JAR

1.14 和 1.15 兼容模块使用 Java 8。请将 Gradle 缓存放在 D: 盘：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.14-1.15.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.14-1.15/bundle/build/libs/`。该包内嵌 1.14 至 1.15.2 的精确版本实现；构建会验证全部八个选择。

## 单一 Fabric 1.13.x JAR

1.13、1.13.1（Ornithe）与 1.13.2（Legacy Fabric）使用 Java 8。请将 Gradle 缓存放在 D: 盘：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.13.x:build --max-workers=1
```

输出位于 `platforms/fabric/1.13/bundle/build/libs/`。启动器把 Minecraft 1.13.0 标记为 `1.13`；
内嵌 JAR 与 Loader 选择均使用该别名。

## Legacy Fabric 1.13.2

Legacy Fabric 1.13 支持由 1.13.2 目标提供，使用 Java 8。请将 Gradle 缓存放在 D: 盘：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.13.2:build --max-workers=1
```

输出位于 `platforms/fabric/1.13/versions/1.13.2/build/libs/`。

## Fabric 1.13.0 和 1.13.1（Ornithe）

Ornithe 为这两个版本提供 Fabric Loader 配置和第二代 Calamus intermediary 映射。启动器把 Minecraft
1.13.0 标记为 `1.13`；生成的文件名保留 `1.13.0` 别名。两个目标均使用 Java 8，可一次构建：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.13.0:build :platform-fabric-1.13.1:build --max-workers=1
```

输出位于 `platforms/fabric/1.13/versions/1.13.0/build/libs/` 和
`platforms/fabric/1.13/versions/1.13.1/build/libs/`。

## Fabric 1.3.1–1.8.8（Ornithe bundle）

Ornithe 目前为这个区间里的 26 个正式版本提供 Fabric Loader 配置，名称为第二代 Calamus（`calamus-intermediary-gen2`）。bundle 按游戏版本
选择精确的内嵌实现，把这批旧版本收成一个可安装 JAR：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.0-1.8.x:build --max-workers=1
```

验证过的 bundle 输出到
`platforms/fabric/1.0-1.8/bundle/build/libs/mc-auto-translation-tool-fabric-1.3.1-1.8.8-<mod_version>.jar`。

## Fabric 1.8.9–1.12.2（Ornithe bundle）

Ornithe 为这个区间的全部 15 个版本提供 Fabric Loader 配置与第二代 Calamus intermediary 映射。
bundle 用一份 `META-INF/jars/` 嵌套实现按当前游戏版本选择，把可安装产物收成一个 JAR：

```powershell
$env:GRADLE_USER_HOME = "D:\Gradle\cache"
.\gradlew.bat :platform-fabric-1.8-1.12.x:build --max-workers=1
```

验证过的 bundle 输出到
`platforms/fabric/1.8-1.12/bundle/build/libs/mc-auto-translation-tool-fabric-1.8.9-1.12.2-<mod_version>.jar`。

## 1.16.5 Fabric

需要 JDK 17 或更高版本运行当前 Gradle/Loom，但产物按 Java 8 编译：

```bash
./gradlew :platform-fabric-1.16.5:build
```

## 1.12.2 Forge

需要完整 JDK 8。这个目标与 1.8.9 各自是独立 Gradle 建置（有自己的 wrapper 与 `build.gradle`，不在根专案的 `settings.gradle` 里）。进入 `platforms/forge/legacy/1.12.2/` 后运行：

```bash
./gradlew build
```

Wrapper 固定 Gradle 4.10.3，ForgeGradle 固定 3.0.197，Forge 固定 14.23.5.2860。
画面与翻译来自 `platforms/shared/client`；它以 `names/1.12.2/names.tiny` 代替 MCP 名称，
并以 `verifyHooks` 确认 `GameTransformer` 的每个插入位置都存在。

## 1.8.9 Forge

需要完整 JDK 8。进入 `platforms/forge/legacy/1.8.9/` 后运行：

```bash
./gradlew build
```

Wrapper 固定 Gradle 2.14.1，ForgeGradle 使用 2.1 系列，Forge 固定
11.15.1.2318-1.8.9。画面与翻译同样来自 `platforms/shared/client`，名称列在 `names/1.8.9/names.tiny`。

若 Gradle 本身运行在只有 `java`、没有 `javac` 的旧 JRE 中，可以显式指定另一个
兼容编译器：`./gradlew build -PlegacyJavac=/absolute/path/to/javac`。正常完整 JDK 8
环境不需要这个参数。

## 发布 JAR 验证与缩减

下面的 `<mod_version>` 换成 `gradle.properties` 的现行值；`downloads/` 只保留现行版本的 `release-assets.txt` 清单，JAR 与分片不进版控（#229）。

PR 必经的 `./gradlew check` **不验证发布资产**：它需要 `downloads/<mod_version>` 的原始 JAR 与 `SHA256SUMS.txt`，这些只在发布准备时由 `prepared-release-<version>` Actions artifact 提供（保留 30 天），挂回 `check` 会让「改版本号」与「必经检查」互锁（C2-163）。发布资产的验证入口是三个：
`./gradlew verifyReleaseJars` 验证任意已构建的 JAR（ZIP/metadata/Mixin/refmap/选版）；
`./gradlew verifyPreparedReleaseAssets` 验证 `downloads/<版本>` 的 54 颗与缩减后的 25 颗；
`./gradlew verifyPublishedRelease` 是上面两者的聚合，由 `build.yml` 的 `release-assets` job 在 `workflow_dispatch` 时明确调用：它先从 artifact 下载原始 JAR 还原到 runner 的 `downloads/<mod_version>/`（只写 runner，不 commit），再执行 Gradle 任务。`prepare-release.yml` 则直接用 `scripts/verify_release_jars.py` 验证暂存目录。

也可直接验证任意构建产物：

```bash
python3 scripts/verify_release_jars.py path/to/mod.jar
```

验证器会检查 ZIP 结构、metadata、entrypoint、Mixin class/refmap、Fabric 内嵌 JAR、
Forge 旧版运行时映射、版本一致性、checksum 内容与覆盖范围。Fabric/Forge 1.16.5、
1.19.2 与 1.20.1 的 `build` 任务也会验证它们生成的 JAR。

验证与缩减是两件事：验证只确认产物结构正确，缩减才改变产物数量。发布流程会将 54 个发布构建产物缩减为 25 个可直接安装的 JAR：53 个 Fabric 实现会
放进一个由 Loader 自动选版的 JAR；五个 Forge 家族（含 26.4–26.4.1）与六个 NeoForge 家族只在排除 metadata 后 payload 逐 entry 相同时合并，并把成员版本的精确 restriction 联集写入 metadata（NeoForge 另合并各成员的 neoforge 相依范围）；
Forge／NeoForge 1.20.1 与其他位元组不同的版本保留为各自独立的加载器专用 JAR。不同 API 仍保持独立：

```bash
python3 scripts/prepare_release_assets.py \
  --release-dir build/prepared-release/<mod_version> \
  --output-dir build/release-assets \
  --version <mod_version>
```

发布目标和 source-only bundle 是两种不同的东西，混成一类就会写与实际产出相反的说明：

| 类别 | 内容 | 是否随正式版发布 |
| --- | --- | --- |
| 发布目标（54 个） | Fabric 1.13–26.4.1（连续）、Forge 1.8.9／1.12.2／1.16.5／1.18.2／1.19.2／1.20.1／1.21、1.21.1、1.21.3–1.21.11／26.1–26.4.1（缺口版本由 `mods.toml` 拒绝载入）、NeoForge 1.20.1、1.20.4、1.20.6、1.21、1.21.1–1.21.11、26.1–26.4.1（22 个版本；1.20.2、1.20.3、1.20.5 没有目标） | 是，缩减为 25 个可安装 JAR |
| source-only bundle（2 个） | `fabric-1.0-1.8.x`（1.3.1–1.8.8 中的 26 个版本）与 `fabric-1.8-1.12.x`（1.8.9–1.12.2，15 个版本） | 否，只在 `legacy-targets.yml` 建置，从不出现在 `downloads/<版本>/` |

所以 `fabric-all` 只含 1.13–26.4.1 的 53 个精确实作；1.3.1–1.12.2 的玩家要自行构建这两个 bundle。
要把覆盖范围写进 CHANGELOG 或 README 时引用这一节，不要另写一份数字。

## 核心自测

根项目的 `translator-core` 不依赖 Minecraft。测试源码位于
`translator-core/src/test/java/`，可以用 JDK 8 兼容编译后运行
`org.universaltranslator.core.CoreSelfTest`。测试覆盖格式保护、动态模板、缓存、
并发去重、失败回退、端点安全、非阻塞渲染和哈希持久化。

不要提交任何本机 `config/universal-translator.properties`、API 密钥、游戏日志、
Gradle 缓存或 Minecraft 资源。
