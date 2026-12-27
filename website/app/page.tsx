import type { Metadata } from "next";
import { BrandMark } from "./brand-mark";
import { DownloadExplorer } from "./download-explorer";
import { FeatureVisual } from "./feature-visual";
import { PrivacyPipeline } from "./privacy-pipeline";
import { SiteHeader } from "./site-header";
import { TranslationDemo } from "./translation-demo";

// Single source of truth for the released version. Every mention on the page
// (title, description, buttons) derives from it, so a bump cannot leave one of
// them behind; the CI version check reads this exact declaration.
const releaseVersion = "1.4.1-beta4";

// 這個數字在頁面上出現三次（metadata description、Fabric 卡片說明、卡片版本欄），
// 但它真正的權威是 `platforms/fabric/*/versions` 的實作目錄總數；測試會拿目錄數與
// 這個常數、以及四份 README 的同一句互比，所以新增一個 Fabric 版本時三處都不會漏。
const fabricImplementations = 53;

export const metadata: Metadata = {
  title: `MC 自动翻译工具｜${releaseVersion} 正式版`,
  description:
    `MC 自动翻译工具 ${releaseVersion} 正式版，下载按 Fabric／Forge／NeoForge 分组；Fabric 单一 JAR 内含 ${fabricImplementations} 个精确版本实现（1.13–1.13.2、1.14–1.15.2、1.16–1.16.5、1.17–1.18.2、1.19–1.19.4、1.20–1.20.6、1.21–1.21.11、26.1–26.4.1），要求 Fabric Loader 0.19.3 或更新；Forge 覆盖 1.8.9、1.12.2、1.16.5、1.18.2、1.19.2、1.20.1、1.21／1.21.1／1.21.3–1.21.5、1.21.6–1.21.8、1.21.9–1.21.11、26.1–26.1.2、26.2、26.3、26.4–26.4.1；NeoForge 共 11 颗兼容族群 JAR，覆盖 22 个版本（1.20.1、1.20.4、1.20.6、26.2、26.3 各自独立，其余版本在 payload 逐 entry 相同时合并为 1.21–1.21.1、1.21.2–1.21.5、1.21.6–1.21.8、1.21.9–1.21.11、26.1–26.1.2、26.4–26.4.1），没有 1.20.2、1.20.3 与 1.20.5。1.3.1–1.12.2 的 Fabric／Ornithe 目标未随本版发布：1.3.1–1.8.8 共 26 个版本、1.8.9–1.12.2 共 15 个版本可自源码构建。`,
};

const features = [
  {
    mark: "全",
    title: "不只翻译聊天",
    body: "覆盖聊天、记分板、标题、物品与容器界面等服务器、模组和整合包文本，并可选择直接替换，减少文字溢出。",
  },
  {
    mark: "离",
    title: "优先离线运行",
    body: "模型在你的电脑上推理。无需自建 API 服务器，网络不稳定时也能继续使用；仍保留 API 模式供高级用户选择。",
  },
  {
    mark: "隐",
    title: "隐私范围可控制",
    body: "玩家名默认在本地拆分，也可主动开启玩家名翻译；服务器域名、IP、端口、URL 与数字仍会原样保护。",
  },
  {
    mark: "稳",
    title: "异步、缓存、发送翻译",
    body: "翻译不阻塞渲染线程；可单独开启发送内容翻译，超时或异常会安全回退原文，本地缓存减少重复推理。",
  },
];

const versions = [
  ["1.3.1–1.8.8 中的 26 个版本、1.8.9–1.12.2", "Fabric（Legacy／Ornithe bundle）", `源码可构建，未随 ${releaseVersion} 发布`, "planned"],
  ["1.8.9、1.12.2", "Forge", "正式版已发布", "ready"],
  ["1.13–1.13.2、1.14–1.15.2", "Fabric 单一 JAR（Loader ≥ 0.19.3）", "正式版已发布", "ready"],
  ["1.16–1.20.6", "Fabric 单一 JAR（按已实现版本）", "正式版已发布", "ready"],
  ["1.20.1", "Fabric / Forge / NeoForge", "正式版已发布", "ready"],
  ["1.21–1.21.11", "Fabric 单一 JAR", "正式版已发布", "ready"],
  ["1.21、1.21.1、1.21.3–1.21.5 / 1.21.6–1.21.8 / 1.21.9–1.21.11", "Forge 兼容族群 JAR（1.21.2 无实现）", "正式版已发布", "ready"],
  ["1.20.1、1.20.4、1.20.6、1.21–1.21.11、26.1–26.1.2、26.2、26.3", "NeoForge 兼容族群／独立 JAR（无 1.20.2／1.20.3／1.20.5）", "正式版已发布", "ready"],
  ["26.1–26.1.2、26.2、26.3", "Fabric 单一 JAR / Forge（26.1–26.1.2 为族群，26.2、26.3 各自独立）", "正式版已发布", "ready"],
  ["26.4", "Fabric 单一 JAR / Forge 兼容族群 26.4–26.4.1（Forge 67.0.0）/ NeoForge 兼容族群 26.4–26.4.1（26.4.0.2-beta）", "正式版已发布", "ready"],
  ["26.4.1", "Fabric 单一 JAR / Forge 兼容族群 26.4–26.4.1（Forge 68.0.2）/ NeoForge 兼容族群 26.4–26.4.1（26.4.1.5-beta）", "正式版已发布", "ready"],
];

const githubDownloadBase =
  `https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/download/v${releaseVersion}`;

const releaseJar = (name: string) =>
  `MCAutoTranslationTool-${releaseVersion}-${name}.jar`;
// Forge and NeoForge artefacts carry an `mc` prefix; the Fabric single JAR does not.
const releaseFile = (target: string) => releaseJar(`mc${target}`);

const downloadGroups = [
  {
    title: "Fabric",
    note: `一个 JAR 内含 ${fabricImplementations} 个精确版本实现：1.13–1.13.2、1.14–1.15.2、1.16–1.16.5、1.17–1.18.2、1.19–1.19.4、1.20–1.20.6、1.21–1.21.11、26.1–26.4.1。前提是 Fabric Loader ≥ 0.19.3（bundle 的 fabric.mod.json 就是这么声明的）；低于此版本会在加载阶段报依赖错误，整个模组不加载。1.14–1.14.2 为引导实现。其中 Minecraft 26.4 与 26.4.1 的内嵌成员均要求 Fabric Loader ≥ 0.20.1；bundle 外层的 0.19.3 下限只覆盖较旧成员。26.4 与 26.4.1 已纳入本版，并由本次 release 的 CI 构建与发布流程验证。`,
    featured: true,
    items: [
      {
        version: `1.13–1.21.11、26.1–26.4.1（${fabricImplementations} 个精确版本）`,
        loader: "Fabric 全版本单一 JAR",
        java: "Java 随游戏为 8 / 17 / 21 / 25；Fabric Loader ≥ 0.19.3",
        file: releaseJar("fabric-all"),
      },
    ],
  },
  {
    title: "Forge",
    note: "只在已验证兼容、payload 逐 entry 相同的相邻版本间共用 JAR。族群 JAR 的 mods.toml 用逗号分隔的精确 restriction 联集宣告（例如 [1.21,1.21],[1.21.1,1.21.1],[1.21.3,1.21.3]），只列真正有实现的版本：1.21.2 不在其中，Forge 会直接以依赖错误拒绝加载，而不是放行后缺失实现。26.4 与 26.4.1 的 payload 相同，同样共用一颗。",
    featured: false,
    items: [
      { version: "1.8.9", loader: "Forge", java: "Java 8", file: releaseFile("1.8.9-forge") },
      { version: "1.12.2", loader: "Forge", java: "Java 8", file: releaseFile("1.12.2-forge") },
      { version: "1.16.5", loader: "Forge", java: "Java 8", file: releaseFile("1.16.5-forge") },
      { version: "1.18.2", loader: "Forge 40.2.21", java: "Java 17", file: releaseFile("1.18.2-forge") },
      { version: "1.19.2", loader: "Forge", java: "Java 17", file: releaseFile("1.19.2-forge") },
      { version: "1.20.1", loader: "Forge", java: "Java 17", file: releaseFile("1.20.1-forge") },
      ...[
        { version: "1.21、1.21.1、1.21.3–1.21.5", key: "1.21-1.21.5" },
        { version: "1.21.6–1.21.8", key: "1.21.6-1.21.8" },
        { version: "1.21.9–1.21.11", key: "1.21.9-1.21.11" },
      ].map(({ version, key }) => ({
        version,
        loader: "Forge 兼容族群",
        java: "Java 21",
        file: releaseFile(`${key}-forge`),
      })),
      { version: "26.1–26.1.2", loader: "Forge 兼容族群", java: "Java 25", file: releaseFile("26.1-26.1.2-forge") },
      { version: "26.2", loader: "Forge 65.1.1", java: "Java 25", file: releaseFile("26.2-forge") },
      { version: "26.3", loader: "Forge 66.1.0", java: "Java 25", file: releaseFile("26.3-forge") },
      { version: "26.4–26.4.1", loader: "Forge 兼容族群（26.4＝67.0.0、26.4.1＝68.0.2）", java: "Java 25", file: releaseFile("26.4-26.4.1-forge") },
    ],
  },
  {
    title: "NeoForge",
    note: "FML 不允许同一 JAR 内嵌多套同 modId 实现，但 payload 逐 entry 相同的版本可以共用一颗：neoforge.mods.toml 用逗号分隔的精确 restriction 联集只宣告真正有实现的成员版本，neoforge 依赖范围取各成员原始范围的联集。1.20.1、1.20.4、1.20.6、26.2、26.3 各自独立，其余版本合并为六个族群；NeoForge 共 11 颗兼容族群 JAR，覆盖 22 个版本。1.20.2 的坐标无法解析、1.20.3 与 1.20.5 没有对应目标，三者都没有下载。",
    featured: false,
    items: [
      { version: "1.20.1", loader: "NeoForge 47.1.106", java: "Java 17", file: releaseFile("1.20.1-neoforge") },
      { version: "1.20.4", loader: "NeoForge 20.4.251", java: "Java 17", file: releaseFile("1.20.4-neoforge") },
      { version: "1.20.6", loader: "NeoForge 20.6.139", java: "Java 21", file: releaseFile("1.20.6-neoforge") },
      { version: "1.21–1.21.1", loader: "NeoForge 兼容族群（21.0.167／21.1.248）", java: "Java 21", file: releaseFile("1.21-1.21.1-neoforge") },
      { version: "1.21.2–1.21.5", loader: "NeoForge 兼容族群（21.2.1-beta／21.3.97／21.4.157／21.5.98）", java: "Java 21", file: releaseFile("1.21.2-1.21.5-neoforge") },
      { version: "1.21.6–1.21.8", loader: "NeoForge 兼容族群（21.6.20-beta／21.7.25-beta／21.8.54）", java: "Java 21", file: releaseFile("1.21.6-1.21.8-neoforge") },
      { version: "1.21.9–1.21.11", loader: "NeoForge 兼容族群（21.9.16-beta／21.10.64／21.11.45）", java: "Java 21", file: releaseFile("1.21.9-1.21.11-neoforge") },
      { version: "26.1–26.1.2", loader: "NeoForge 兼容族群（26.1.0.19-beta／26.1.1.15-beta／26.1.2.95）", java: "Java 25", file: releaseFile("26.1-26.1.2-neoforge") },
      { version: "26.2", loader: "NeoForge 26.2.0.59", java: "Java 25", file: releaseFile("26.2-neoforge") },
      { version: "26.3", loader: "NeoForge 26.3.0.115", java: "Java 25", file: releaseFile("26.3-neoforge") },
      { version: "26.4–26.4.1", loader: "NeoForge 兼容族群（26.4.0.2-beta／26.4.1.5-beta）", java: "Java 25", file: releaseFile("26.4-26.4.1-neoforge") },
    ],
  },
];

const privacyNote = "玩家名默认保护 · 可在设置中开启翻译";

const tickerItems = [
  "全界面翻译",
  "离线优先",
  "隐私可控",
  "完全公益",
  "免费开源",
  "无广告",
];

export default function Home() {
  return (
    <>
      <a className="skipLink" href="#main-content">跳到主要内容</a>
      <SiteHeader releaseVersion={releaseVersion} />

      <main id="main-content">
        <section className="hero" id="top" aria-labelledby="hero-title">
          <div className="heroBackdrop" aria-hidden="true">
            <span className="heroGlow heroGlowCobalt" />
            <span className="heroGlow heroGlowOrange" />
            <span className="heroGridPattern" />
          </div>

          <div className="shell heroGrid">
            <div className="heroCopy">
              <div className="heroBadge">
                <span className="badgeDot" aria-hidden="true" />
                <span>{releaseVersion} 正式版</span>
                <span className="badgeSep" aria-hidden="true">/</span>
                <span>完全公益 · 免费开源 · 无广告</span>
              </div>
              <h1 className="heroTitle" id="hero-title">
                <span>让服务器的</span>
                <span>每一句话，</span>
                <span className="heroAccent">都能被看懂。</span>
              </h1>
              <p className="heroLead">
                为 Minecraft Java 版打造的全界面自动翻译模组。保留原有游戏体验，
                自动处理聊天、记分板、箱子，以及模组和整合包界面里的英文内容。
              </p>
              <div className="heroActions">
                <a className="primaryButton" href="#download">
                  <span>下载 {releaseVersion} 正式版</span>
                  <span className="buttonIcon" aria-hidden="true">↓</span>
                </a>
                <a className="secondaryButton" href="#how">
                  <span className="playIcon" aria-hidden="true">▶</span>
                  <span>查看安装方法</span>
                </a>
              </div>
              <ul className="heroTrust" aria-label="项目承诺">
                <li>无需账号</li>
                <li>可完全离线</li>
                <li>不收集玩家数据</li>
              </ul>
            </div>

            <TranslationDemo privacyNote={privacyNote} />
          </div>

          <div className="shell heroFoot">
            <span className="heroFootLabel">MINECRAFT JAVA EDITION · 1.8.9 — 26.4.1</span>
            <span className="heroFootMeta"><i aria-hidden="true" />FABRIC · FORGE · NEOFORGE</span>
          </div>
        </section>

        <div className="ticker" aria-hidden="true">
          <div className="tickerTrack">
            <div className="tickerGroup">
              {tickerItems.map((item) => (
                <span className="tickerItem" key={item}>{item}<i>✦</i></span>
              ))}
            </div>
            <div className="tickerGroup tickerClone">
              {tickerItems.map((item) => (
                <span className="tickerItem" key={`clone-${item}`}>{item}<i>✦</i></span>
              ))}
            </div>
          </div>
        </div>

        <section className="manifesto" id="mission" aria-labelledby="mission-title">
          <div className="shell manifestoGrid">
            <div className="manifestoAside">
              <span className="sectionLabel sectionLabelDark">00 — 为什么开源</span>
              <div className="manifestoSeal" aria-hidden="true">
                <strong>100%</strong>
                <span>公益 · 开源</span>
                <small>NO ADS · NO TRACKERS</small>
              </div>
            </div>
            <div className="manifestoBody">
              <p className="manifestoLead">这个项目不靠翻译收费，也不把玩家数据变成商品。</p>
              <h2 id="mission-title">
                它存在的唯一目的，是让语言不再成为<span>一起游戏</span>的门槛。
              </h2>
              <div className="manifestoPills">
                <span>无广告</span>
                <span>无账号</span>
                <span>不收集玩家数据</span>
                <span>MIT License</span>
              </div>
            </div>
          </div>
        </section>

        <section className="features section" id="features" aria-labelledby="features-title">
          <div className="shell">
            <header className="sectionHead">
              <div>
                <span className="sectionLabel">01 — 核心能力</span>
                <h2 id="features-title">翻译得更多，<br /><em>也克制得更多。</em></h2>
              </div>
              <p>模组只改显示层，不修改服务器数据，不代表玩家发送消息，也不会阻塞主线程。</p>
            </header>

            <div className="featureGrid">
              {features.map((item, index) => (
                <article className={`featureCard featureCard${index + 1}`} key={item.title}>
                  <div className="featureHead">
                    <span className="featureNo">0{index + 1}</span>
                    <span className="featureMark" aria-hidden="true">{item.mark}</span>
                  </div>
                  <h3>{item.title}</h3>
                  <p>{item.body}</p>
                  <FeatureVisual index={index} />
                </article>
              ))}
            </div>
          </div>
        </section>

        <section className="privacy sectionDark" id="privacy" aria-labelledby="privacy-title">
          <div className="shell privacyGrid">
            <div className="privacyCopy">
              <span className="sectionLabel sectionLabelLight">02 — 隐私设计</span>
              <h2 id="privacy-title">该保护的保持原样，<br />也把选择权交给你。</h2>
              <p className="privacyLead">
                文本先在本地被拆分。只有需要翻译的自然语言片段会进入离线模型或你自行配置的 API。
              </p>
              <ul className="privacyList">
                <li><span>01</span><p>玩家名称默认保护，可主动开启翻译</p></li>
                <li><span>02</span><p>服务器域名、IP 地址与端口</p></li>
                <li><span>03</span><p>URL、数字、格式代码与已有中文</p></li>
              </ul>
              <p className="privacyFootnote">
                默认锁定字段不会进入翻译模型。这里只演示处理流程，实际行为以模组设置为准。
              </p>
            </div>
            <PrivacyPipeline privacyNote={privacyNote} />
          </div>
        </section>

        <section className="compatibility section" id="versions" aria-labelledby="versions-title">
          <div className="shell">
            <header className="sectionHead">
              <div>
                <span className="sectionLabel">03 — 兼容状态</span>
                <h2 id="versions-title">先把常用版本做稳。</h2>
              </div>
              <p>每个版本都需要独立适配和实机验证。不会用“理论兼容”冒充已经支持。</p>
            </header>

            <div className="compatStats">
              <article className="compatStat compatStatPrimary">
                <span className="statEyebrow">FABRIC · SINGLE JAR</span>
                <strong>{fabricImplementations}<small>个精确版本实现</small></strong>
                <p>1.13–1.21.11 · 26.1–26.4.1，一颗 JAR 全部包含。</p>
              </article>
              <article className="compatStat">
                <span className="statEyebrow">READY TO INSTALL</span>
                <strong>25<small>个可直接安装的 JAR</small></strong>
                <p>Fabric 1 颗 · Forge 13 颗 · NeoForge 11 颗</p>
              </article>
              <article className="compatStat">
                <span className="statEyebrow">LOADERS</span>
                <strong>3<small>大加载器</small></strong>
                <p>Fabric · Forge · NeoForge，按版本精确匹配。</p>
              </article>
            </div>

            <div className="versionTable">
              <div className="versionHeader">
                <span aria-hidden="true">#</span>
                <span>Minecraft</span>
                <span>加载器与说明</span>
                <span>状态</span>
              </div>
              {versions.map(([version, loader, state, kind], index) => (
                <div className="versionRow" key={`${version}-${loader}`}>
                  <span className="versionIndex" aria-hidden="true">{String(index + 1).padStart(2, "0")}</span>
                  <strong className="versionMc">{version}</strong>
                  <span className="versionLoader">{loader}</span>
                  <span className={`versionState versionState--${kind}`} data-state={kind}>
                    <i aria-hidden="true" />{state}
                  </span>
                </div>
              ))}
            </div>
            <p className="compatNote">
              源码可构建与已发布 JAR 分开标示；请按加载器与 Minecraft 版本精确选择。
            </p>
          </div>
        </section>

        <section className="how sectionCobalt" id="how" aria-labelledby="how-title">
          <div className="shell">
            <header className="howHead">
              <div>
                <span className="sectionLabel sectionLabelOnBlue">04 — 开始使用</span>
                <h2 id="how-title">三步开始翻译。</h2>
              </div>
              <p>选对版本，放进 mods，剩下的交给本地模型。</p>
            </header>

            <div className="steps">
              <article className="stepCard">
                <span className="stepNo">01</span>
                <div className="stepBody">
                  <h3>选择对应版本</h3>
                  <p>下载与你的 Minecraft 版本及 Forge、Fabric 或 NeoForge 加载器匹配的 JAR。</p>
                </div>
                <div className="stepMeta" aria-hidden="true">
                  <span>Fabric</span><span>Forge</span><span>NeoForge</span>
                </div>
              </article>
              <article className="stepCard">
                <span className="stepNo">02</span>
                <div className="stepBody">
                  <h3>放入 mods 文件夹</h3>
                  <p>不要改名或解压。Fabric、现代 Forge 与 NeoForge 均可按 U 打开设置。</p>
                </div>
                <div className="stepMeta stepMetaMono" aria-hidden="true">
                  <span>mods/</span><span>不要解压</span>
                </div>
              </article>
              <article className="stepCard">
                <span className="stepNo">03</span>
                <div className="stepBody">
                  <h3>等待离线模型就绪</h3>
                  <p>默认优先国内镜像下载并校验文件；完成后即可在服务器中自动翻译。</p>
                </div>
                <div className="stepMeta stepMetaStatus" aria-hidden="true">
                  <span><i />离线模型</span><span>就绪</span>
                </div>
              </article>
            </div>

            <div className="howFoot">
              <a className="howCta" href="#download">去选我的版本 <span aria-hidden="true">↓</span></a>
              <span className="howHint">免费开源 · 无需账号 · 可完全离线</span>
            </div>
          </div>
        </section>

        <section className="download sectionDark" id="download" aria-labelledby="download-title">
          <div className="shell">
            <header className="downloadHead">
              <div>
                <span className="sectionLabel sectionLabelLight">05 — 获取模组 · {releaseVersion} 正式版</span>
                <h2 id="download-title">免费使用，<br />也欢迎一起把它做得更好。</h2>
              </div>
              <p>
                先选加载器，再选 Minecraft 版本。本次提供 25 个可直接安装的 JAR。更新前请删除 mods
                文件夹里所有旧版本的 MCAutoTranslationTool-* 文件（不分版本号），只保留与你的
                Minecraft 版本及加载器完全对应的 {releaseVersion} 文件。
              </p>
            </header>

            <DownloadExplorer
              groups={downloadGroups}
              downloadBase={githubDownloadBase}
              releaseVersion={releaseVersion}
            />

            <div className="downloadMeta">
              <a href={`${githubDownloadBase}/SHA256SUMS.txt`} target="_blank" rel="noreferrer">
                SHA-256 校验文件（Release 版，涵盖 25 个可直接安装的 JAR）
              </a>
              <a href={`https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v${releaseVersion}`} target="_blank" rel="noreferrer">
                查看正式版说明
              </a>
              <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool" target="_blank" rel="noreferrer">
                查看 GitHub 源代码
              </a>
              <a href="https://space.bilibili.com/3546631091783712" target="_blank" rel="noreferrer">
                原作者：B站「我小张7272635」
              </a>
              <span>转载或改编请保留原作者署名 · MIT License</span>
            </div>
          </div>
        </section>

        <footer className="siteFooter">
          <div className="shell footerGrid">
            <div className="footerBrandWrap">
              <a className="brand footerBrand" href="#top" aria-label="回到页面顶部">
                <BrandMark className="brandIcon" />
                <span className="brandText">
                  <strong>MC 自动翻译工具</strong>
                  <small>完全公益的 Minecraft 翻译项目</small>
                </span>
              </a>
              <p>不隶属于 Mojang Studios 或 Microsoft。Minecraft 是 Mojang Studios 的商标。</p>
            </div>

            <nav className="footerLinks" aria-label="页脚导航">
              <a href="#features">功能</a>
              <a href="#privacy">隐私</a>
              <a href="#versions">兼容</a>
              <a href="#how">安装</a>
              <a href="#download">下载</a>
            </nav>

            <div className="footerBottom">
              <span>
                © 2026 原作者：
                <a href="https://space.bilibili.com/3546631091783712" target="_blank" rel="noreferrer">我小张7272635</a>
              </span>
              <span>MIT License · 无广告 · 不收集玩家数据</span>
            </div>
          </div>
        </footer>
      </main>
    </>
  );
}
