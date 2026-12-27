<div align="center">

[![按下 F8 前后的对比：港口的灯逐盏亮起，任务板、聊天、计分板和角色名牌从英文变成中文](docs/readme/hero-zh-cn.webp)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

# MC 自动翻译工具

**Minecraft Java 版的全界面翻译模组**<br>
聊天、任务书、物品说明、告示牌和模组菜单，都换成你看得懂的文字。<br>
只装在自己电脑上，服务器不用动。

[![构建状态](https://img.shields.io/github/actions/workflow/status/TWJohnJohn20116/mc-auto-translation-tool/build.yml?branch=main&label=build&style=for-the-badge&labelColor=2a1e18)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/actions/workflows/build.yml) [![最新版本](https://img.shields.io/github/v/release/TWJohnJohn20116/mc-auto-translation-tool?include_prereleases&label=release&style=for-the-badge&labelColor=2a1e18&color=ffc65c)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![下载次数](https://img.shields.io/github/downloads/TWJohnJohn20116/mc-auto-translation-tool/total?label=downloads&style=for-the-badge&labelColor=2a1e18&color=38a9a3)](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases) [![MIT License](https://img.shields.io/badge/license-MIT-d9604f?style=for-the-badge&labelColor=2a1e18)](LICENSE)

[![选版本下载](docs/readme/button-get-zh-cn.svg)](#下载) [![三步装好](docs/readme/button-install-zh-cn.svg)](#安装) [![试按 F8](docs/readme/button-try-zh-cn.svg)](https://twjohnjohn20116.github.io/mc-auto-translation-tool/)

[![简体中文（当前语言）](docs/readme/lang-zh-cn-on.svg)](README.md) [![繁體中文](docs/readme/lang-zh-tw-off.svg)](docs/Zh-tw/README.md) [![English](docs/readme/lang-en-off.svg)](docs/en/README.md)

<sub>画面为示意。点「试按 F8」可以在官网亲手开关翻译。</sub>

</div>

## 它能做什么

<table>
<tr>
<td width="33%" align="center" valign="top">

![对话气泡](docs/readme/icon-speech.svg)

**看得见的字都能翻**

聊天、任务书、配方、模组菜单、计分板、Tab、标题、Boss Bar、物品名与 Lore、书、告示牌、全息文字

</td>
<td width="33%" align="center" valign="top">

![电脑屏幕](docs/readme/icon-screen.svg)

**只装客户端**

服务器不用安装任何东西，也不会收到额外的模组数据包

</td>
<td width="33%" align="center" valign="top">

![提灯](docs/readme/icon-lamp.svg)

**离线也能翻**

默认使用本机模型，不需要 API Key，翻译在你的电脑上完成

</td>
</tr>
<tr>
<td width="33%" align="center" valign="top">

![一叠书](docs/readme/icon-books.svg)

**也能接在线服务**

百度、腾讯云、DeepL、DeepSeek、Gemini、Claude 等，也支持 OpenAI 兼容接口和自定义 HTTP JSON

</td>
<td width="33%" align="center" valign="top">

![盾牌](docs/readme/icon-shield.svg)

**名字和地址不外流**

玩家名默认留在本机，服务器地址、网址、数字和格式代码始终不动

</td>
<td width="33%" align="center" valign="top">

![箱子](docs/readme/icon-chest.svg)

**翻过的会记住**

相同的文字只翻一次，译文存在本机，省时间也省在线服务的费用

</td>
</tr>
</table>

翻译在后台进行。还没翻好，或者服务出错时，游戏会继续显示原文，不会卡住画面。

<details>
<summary><b>还能怎么调</b></summary>

<br>

- **屏蔽关键词**：包含关键词的整段文字保持原样，不会交给任何翻译服务。
- **停用内容面**：填 `chat`、`titles`、`sign` 等名称，就能单独关掉那一类文字。
- **显示方式**：只看译文，或者原文和译文一起看；译文颜色也可以换。
- **发送翻译**：把你要发的聊天先翻译再送出。默认关闭，命令永远不翻译。
- **玩家名翻译**：默认关闭，需要时可以自己打开。

</details>

## 下载

![仓库柜台后的店员问：你玩哪一版？](docs/readme/download-zh-cn.webp)

找到你的 Minecraft 版本，再选你用的加载器，**只需要下载一个文件**。

| Minecraft | Java | ![Fabric](docs/readme/loader-fabric.svg)<br>Fabric | ![Forge](docs/readme/loader-forge.svg)<br>Forge | ![NeoForge](docs/readme/loader-neoforge.svg)<br>NeoForge |
| :--- | :---: | :---: | :---: | :---: |
| **26.4–26.4.1** | 25 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.4-26.4.1-neoforge.jar) |
| **26.3** | 25 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.3-neoforge.jar) |
| **26.2** | 25 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.2-neoforge.jar) |
| **26.1–26.1.2** | 25 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc26.1-26.1.2-neoforge.jar) |
| **1.21.9–1.21.11** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.9-1.21.11-neoforge.jar) |
| **1.21.6–1.21.8** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.6-1.21.8-neoforge.jar) |
| **1.21.3–1.21.5** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21.2** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21.2-1.21.5-neoforge.jar) |
| **1.21–1.21.1** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.5-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.21-1.21.1-neoforge.jar) |
| **1.20.6** | 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.6-neoforge.jar) |
| **1.20.4** | 17 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.4-neoforge.jar) |
| **1.20.1** | 17 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-forge.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.20.1-neoforge.jar) |
| **1.19.2** | 17 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.19.2-forge.jar) | — |
| **1.18.2** | 17 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.18.2-forge.jar) | — |
| **1.16.5** | 8 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.16.5-forge.jar) | — |
| 1.13–1.20.5 的其他版本 | 8 / 17 / 21 | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-fabric-all.jar) | — | — |
| **1.12.2** | 8 | — | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.12.2-forge.jar) | — |
| **1.8.9** | 8 | — | [下载](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/MCAutoTranslationTool-1.4.1-beta4-mc1.8.9-forge.jar) | — |

「—」表示这一版没有对应的文件。加载器或版本对不上的 JAR 不能混用。

> [!IMPORTANT]
> **Fabric 玩家请先确认两件事：**
>
> 1. Fabric Loader 要 **0.19.3 或更新**；Minecraft 26.4 与 26.4.1 要 **0.20.1 或更新**。版本太旧时，模组不会加载。
> 2. 另外安装对应游戏版本的 **Fabric API**。
>
> Forge 与 NeoForge 不需要另装其他模组。

> [!NOTE]
> 上面的链接对应 **v1.4.1-beta4（测试版）**。其他版本见 [Releases](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases)，本版的变更见[更新说明](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v1.4.1-beta4)，文件校验见 [SHA256SUMS.txt](https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v1.4.1-beta4/SHA256SUMS.txt)。

<details>
<summary><b>Fabric 为什么每个版本都是同一个文件</b></summary>

<br>

这颗 JAR 内含 **53 个精确版本实现**，启动时由 Fabric Loader 挑出对应的那一个。

覆盖：1.13、1.13.1、1.13.2；1.14–1.14.4、1.15–1.15.2；1.16–1.16.5；1.17、1.17.1、1.18、1.18.1、1.18.2；1.19–1.19.4；1.20–1.20.6；1.21–1.21.11；26.1、26.1.1、26.1.2、26.2、26.3、26.4、26.4.1。列表之外的版本不会载入任何实现。

- 1.14–1.14.2 只有引导实现，没有完整设置页，建议改用 1.14.3 以上。
- 1.3.1–1.12.2 的 Fabric／Ornithe 没有随本版提供，其中 41 个版本可以自行从源码构建，见[构建指南](docs/Zh-cn/BUILDING.md)。

</details>

<details>
<summary><b>Forge 与 NeoForge 为什么要分这么多个</b></summary>

<br>

这两个加载器不能像 Fabric 那样，在一个 JAR 里放多套实现再自动挑选。只有编译内容完全相同的相邻版本才会合成一颗，并且只声明真正支持的版本，其他版本会在启动时直接拒绝加载。

- **Forge** 共 13 颗，没有 1.21.2。
- **NeoForge** 共 11 颗，覆盖 22 个版本，没有 1.20.2、1.20.3 与 1.20.5。

本次发布把 **54 个构建产物**整理为 **25 个可直接安装的 JAR**。每颗 JAR 对应的加载器版本列在[安装与使用指南](docs/Zh-cn/USER_GUIDE.md)。

</details>

## 安装

<table>
<tr>
<td width="33%" align="center" valign="top">

![箱子里放着写有「文」字的方块](docs/readme/step-1.webp)

**1. 放进 `mods` 文件夹**

先删掉所有旧的 `MCAutoTranslationTool-*`，再放新的。不用解压，也不用改名

</td>
<td width="33%" align="center" valign="top">

![写着 U 的大按键](docs/readme/step-2.webp)

**2. 进游戏按 <kbd>U</kbd>**

选好你要的语言，保存并应用。之后随时按 <kbd>F8</kbd> 开关翻译

</td>
<td width="33%" align="center" valign="top">

![快要填满的发光进度格](docs/readme/step-3.webp)

**3. 等模型下载完**

第一次会在后台下载约 502 MB。照常玩就好，下载完之前先显示原文

</td>
</tr>
</table>

| 按键 | 作用 |
| :---: | --- |
| <kbd>F8</kbd> | 开启或关闭翻译 |
| <kbd>U</kbd> | 打开翻译设置 |

两个按键都能在游戏的按键设置里更改（Fabric 1.13–1.13.2 要改 `config/universal-translator.properties` 里的 `settings-key` 与 `toggle-key`）。主界面右上角的「翻译设置」也能打开同一页；装了 Mod Menu 的话，从模组列表也能进去。

## 隐私

![一句欢迎消息被拆开：玩家名和服务器地址原样留下，只有其余文字拿去翻译，最后再拼回来](docs/readme/privacy-zh-cn.webp)

文字会先在你的电脑上拆开，玩家名和服务器地址留在原地，剩下的句子才会拿去翻译。要不要让这些句子离开电脑，由你选的翻译方式决定：

| 翻译方式 | 文字会离开电脑吗 | 要 API Key 吗 | 说明 |
| --- | :---: | :---: | --- |
| **离线模型 Lite** | 不会 | 不用 | 默认选项，模型约 491 MB |
| **离线模型 Quality** | 不会 | 不用 | 质量更好，模型约 1.1 GB，建议有 4 GB 可用内存 |
| **自己运行的服务** | 不会 | 看服务设置 | 本机的 LibreTranslate、llama.cpp、Ollama 等 |
| **在线机器翻译** | 会 | 通常要 | 百度、腾讯云、阿里云、有道、火山引擎、讯飞、华为云、DeepL 等 |
| **在线大模型** | 会 | 通常要 | DeepSeek、通义千问、火山方舟、智谱、Gemini、Claude、Azure OpenAI 等 |
| **自定义 HTTP JSON** | 看你填的地址 | 看服务设置 | 自己设定请求内容、请求头和响应路径 |

- 项目方不会收到你的游戏文字，也不会代管密钥。API Key 只存在当前游戏实例的配置文件里。
- 远程服务必须使用 HTTPS。
- 缓存文件的键是 SHA-256，不会写入原文。

各家服务的设置方法见[在线翻译 API 配置](docs/Zh-cn/ONLINE_APIS.md)。

## 常见问题

<details>
<summary><b>文字一直没有翻译</b></summary>

<br>

先按 <kbd>F8</kbd> 确认翻译已经开启，再按 <kbd>U</kbd> 打开「翻译诊断」看模型是否下载完成。下载中断也没关系，下次会接着下载。第一次出现的句子会先显示原文，翻好之后再换成译文。

</details>

<details>
<summary><b>更新之后游戏打不开</b></summary>

<br>

多半是 `mods` 里同时留着新旧两个文件。删掉所有 `MCAutoTranslationTool-*`，只放回一个和游戏版本、加载器都相符的 JAR。Fabric 还要检查 Loader 版本。

</details>

<details>
<summary><b>有些文字翻不了</b></summary>

<br>

做成图片的文字，以及绕过游戏原版字体自行绘制的模组界面，目前抓不到。遇到漏翻的界面，欢迎到 QQ 交流群 `1054795488` 告诉我们 Minecraft 版本、加载器版本和界面位置。附上日志前，请先确认里面没有 API Key 或私人聊天。

</details>

<details>
<summary><b>我的版本实际测试过吗</b></summary>

<br>

所有文件都通过了自动构建与发布检查，但**能构建不等于已经在游戏里逐项测过**。每个版本测到哪一步，都如实写在[兼容性矩阵](docs/Zh-cn/COMPATIBILITY.md)里。

</details>

## 文档

| 想做什么 | 看这里 |
| --- | --- |
| 安装、设置、离线模型与排错 | [安装与使用指南](docs/Zh-cn/USER_GUIDE.md) |
| 接上在线翻译服务 | [在线翻译 API 配置](docs/Zh-cn/ONLINE_APIS.md) |
| 查某个版本的测试进度 | [兼容性矩阵](docs/Zh-cn/COMPATIBILITY.md) |
| 了解离线引擎与模型的来源和许可证 | [离线翻译第三方组件](docs/Zh-cn/THIRD_PARTY_OFFLINE.md) |
| 了解内部怎么运作 | [架构说明](docs/Zh-cn/ARCHITECTURE.md) |
| 从源码构建 | [构建指南](docs/Zh-cn/BUILDING.md) |
| 看每一版改了什么 | [更新记录](CHANGELOG.md) |
| 回报安全问题 | [安全政策](SECURITY.md) |
| 换一种语言看文档 | [多语言文档目录](docs/README.md) |

## 作者与授权

- **原作者**：[我小张7272635](https://space.bilibili.com/3546631091783712)（B 站）
- **现维护者**：[瓜瓜](https://space.bilibili.com/3546554256328745)（B 站）
- **QQ 交流群**：`1054795488`
- **赞助原作者**：[爱发电](https://afdian.com/a/XiaoZhangGG)，完全自愿

模组权限已由小张转给瓜瓜，小张不再负责日常维护。

本项目以 [MIT License](LICENSE) 开源，会一直公益、免费。转载、再发布或改编时，请保留原作者署名与许可证声明。

<sub>本项目不隶属于 Mojang Studios 或 Microsoft。Minecraft 是 Mojang Studios 的商标。Fabric、Forge、NeoForge 标志归各自项目所有。</sub>
