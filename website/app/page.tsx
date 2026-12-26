import type { Metadata } from "next";

// Single source of truth for the released version. Every mention on the page
// (title, description, buttons) derives from it, so a bump cannot leave one of
// them behind; the CI version check reads this exact declaration.
const releaseVersion = "1.4.1-beta3";

// 這個數字在頁面上出現三次（metadata description、Fabric 卡片說明、卡片版本欄），
// 但它真正的權威是 `platforms/fabric/*/versions` 的實作目錄總數；測試會拿目錄數與
// 這個常數、以及四份 README 的同一句互比，所以新增一個 Fabric 版本時三處都不會漏。
const fabricImplementations = 53;

export const metadata: Metadata = {
  title: `MC 自动翻译工具｜${releaseVersion} 正式版`,
  description:
    `MC 自动翻译工具 ${releaseVersion} 正式版，下载按 Fabric／Forge／NeoForge 分组；Fabric 单一 JAR 内含 ${fabricImplementations} 个精确版本实现（1.13–1.13.2、1.14–1.15.2、1.16–1.16.5、1.17–1.18.2、1.19–1.19.4、1.20–1.20.6、1.21–1.21.11、26.1–26.4.1），要求 Fabric Loader 0.19.3 或更新；Forge 覆盖 1.8.9、1.12.2、1.16.5、1.18.2、1.19.2、1.20.1、1.21／1.21.1／1.21.3–1.21.5、1.21.6–1.21.8、1.21.9–1.21.11、26.1–26.1.2、26.2、26.3、26.4、26.4.1；NeoForge 为 22 个版本各一颗独立 JAR（1.20.1、1.20.4、1.20.6、1.21–1.21.11、26.1–26.1.2、26.2、26.3、26.4、26.4.1），没有 1.20.2、1.20.3 与 1.20.5。1.3.1–1.12.2 的 Fabric／Ornithe 目标未随本版发布：1.3.1–1.8.8 共 26 个版本、1.8.9–1.12.2 共 15 个版本可自源码构建。`,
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
  ["1.20.1、1.20.4、1.20.6、1.21–1.21.11、26.1–26.1.2、26.2、26.3", "NeoForge 每版本独立 JAR（无 1.20.2／1.20.3／1.20.5）", "正式版已发布", "ready"],
  ["26.1–26.1.2、26.2、26.3", "Fabric 单一 JAR / Forge（26.1–26.1.2 为族群，26.2、26.3 各自独立）", "正式版已发布", "ready"],
  ["26.4", "Fabric 单一 JAR / Forge 67.0.0 / NeoForge 26.4.0.2-beta", "正式版已发布", "ready"],
  ["26.4.1", "Fabric 单一 JAR / Forge 68.0.2 / NeoForge 26.4.1.5-beta", "正式版已发布", "ready"],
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
    note: "只在已验证兼容的相邻版本间共用 JAR。族群 JAR 的 mods.toml 用逗号分隔的精确 restriction 联集宣告（例如 [1.21,1.21],[1.21.1,1.21.1],[1.21.3,1.21.3]），只列真正有实现的版本：1.21.2 不在其中，Forge 会直接以依赖错误拒绝加载，而不是放行后缺失实现。",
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
      { version: "26.4", loader: "Forge 67.0.0", java: "Java 25", file: releaseFile("26.4-forge") },
      { version: "26.4.1", loader: "Forge 68.0.2", java: "Java 25", file: releaseFile("26.4.1-forge") },
    ],
  },
  {
    title: "NeoForge",
    note: "无法像 Fabric 那样合成单档：FML 不允许同一 JAR 内嵌多套同 modId 实现，且 1.20.1 与 1.21.1 / 1.21.3 / 1.21.11 的 API 互不兼容。只提供下列 22 个版本各一颗：1.20.2 的坐标无法解析、1.20.3 与 1.20.5 没有对应目标，三者都没有下载。26.4 与 26.4.1 已纳入本版，并由本次 release 的 CI 构建与发布流程验证。",
    featured: false,
    items: [
      { version: "1.20.1", loader: "NeoForge 47.1.106", java: "Java 17", file: releaseFile("1.20.1-neoforge") },
      { version: "1.20.4", loader: "NeoForge 20.4.251", java: "Java 17", file: releaseFile("1.20.4-neoforge") },
      { version: "1.20.6", loader: "NeoForge 20.6.139", java: "Java 21", file: releaseFile("1.20.6-neoforge") },
      { version: "1.21", loader: "NeoForge 21.0.167", java: "Java 21", file: releaseFile("1.21-neoforge") },
      { version: "1.21.1", loader: "NeoForge 21.1.248", java: "Java 21", file: releaseFile("1.21.1-neoforge") },
      { version: "1.21.2", loader: "NeoForge 21.2.1-beta", java: "Java 21", file: releaseFile("1.21.2-neoforge") },
      { version: "1.21.3", loader: "NeoForge 21.3.97", java: "Java 21", file: releaseFile("1.21.3-neoforge") },
      { version: "1.21.4", loader: "NeoForge 21.4.157", java: "Java 21", file: releaseFile("1.21.4-neoforge") },
      { version: "1.21.5", loader: "NeoForge 21.5.98", java: "Java 21", file: releaseFile("1.21.5-neoforge") },
      { version: "1.21.6", loader: "NeoForge 21.6.20-beta", java: "Java 21", file: releaseFile("1.21.6-neoforge") },
      { version: "1.21.7", loader: "NeoForge 21.7.25-beta", java: "Java 21", file: releaseFile("1.21.7-neoforge") },
      { version: "1.21.8", loader: "NeoForge 21.8.54", java: "Java 21", file: releaseFile("1.21.8-neoforge") },
      { version: "1.21.9", loader: "NeoForge 21.9.16-beta", java: "Java 21", file: releaseFile("1.21.9-neoforge") },
      { version: "1.21.10", loader: "NeoForge 21.10.64", java: "Java 21", file: releaseFile("1.21.10-neoforge") },
      { version: "1.21.11", loader: "NeoForge 21.11.45", java: "Java 21", file: releaseFile("1.21.11-neoforge") },
      { version: "26.1", loader: "NeoForge 26.1.0.19-beta", java: "Java 25", file: releaseFile("26.1-neoforge") },
      { version: "26.1.1", loader: "NeoForge 26.1.1.15-beta", java: "Java 25", file: releaseFile("26.1.1-neoforge") },
      { version: "26.1.2", loader: "NeoForge 26.1.2.95", java: "Java 25", file: releaseFile("26.1.2-neoforge") },
      { version: "26.2", loader: "NeoForge 26.2.0.59", java: "Java 25", file: releaseFile("26.2-neoforge") },
      { version: "26.3", loader: "NeoForge 26.3.0.115", java: "Java 25", file: releaseFile("26.3-neoforge") },
      { version: "26.4", loader: "NeoForge 26.4.0.2-beta", java: "Java 25", file: releaseFile("26.4-neoforge") },
      { version: "26.4.1", loader: "NeoForge 26.4.1.5-beta", java: "Java 25", file: releaseFile("26.4.1-neoforge") },
    ],
  },
];

export default function Home() {
  return (
    <main>
      <nav className="nav shell" aria-label="主导航">
        <a className="brand" href="#top" aria-label="MC 自动翻译工具首页">
          <span className="brandIcon" aria-hidden="true">
            文
          </span>
          <span>
            <strong>MC 自动翻译工具</strong>
            <small>MC Auto Translation Tool</small>
          </span>
        </a>
        <div className="navLinks">
          <a href="#features">功能</a>
          <a href="#privacy">隐私</a>
          <a href="#versions">兼容</a>
          <a className="navCta" href="#download">获取模组</a>
        </div>
      </nav>

      <section className="hero shell" id="top">
        <div className="heroCopy">
          <div className="eyebrow"><span /> 完全公益 · 免费开源 · 无广告</div>
          <h1>
            让服务器的每一句话，
            <em>都能被看懂。</em>
          </h1>
          <p className="heroLead">
            为 Minecraft Java 版打造的全界面自动翻译模组。保留原有游戏体验，
            自动处理聊天、记分板、箱子，以及模组和整合包界面里的英文内容。
          </p>
          <div className="heroActions">
            <a className="primaryButton" href="#download">下载 {releaseVersion} 正式版 <span>→</span></a>
            <a className="textButton" href="#how">查看安装方法</a>
          </div>
          <div className="trustLine">
            <span>✓ 无需账号</span>
            <span>✓ 可完全离线</span>
            <span>✓ 不收集玩家数据</span>
          </div>
        </div>

        <div className="demoWrap" aria-label="翻译效果示意">
          <div className="pixelCloud one" />
          <div className="pixelCloud two" />
          <div className="gameCard">
            <div className="gameBar">
              <span className="lamp red" /><span className="lamp amber" /><span className="lamp green" />
              <span className="gameTitle">服务器大厅</span>
              <span className="status">● 离线翻译</span>
            </div>
            <div className="gameScene">
              <div className="scoreboard">
                <b>空岛生存</b>
                <p>玩家等级 <strong>16</strong></p>
                <p>在线人数 <strong>2,347</strong></p>
                <p>赛季进度 <strong>72%</strong></p>
              </div>
              <div className="chatStack">
                <div className="sourceText"><span>原文</span> Welcome to SkyBlock!</div>
                <div className="arrowDown">↓</div>
                <div className="translatedText"><span>译文</span> 欢迎来到空岛生存！</div>
              </div>
              <div className="privacyChip">玩家名默认保护 · 可在设置中开启翻译</div>
            </div>
          </div>
        </div>
      </section>

      <section className="missionBand">
        <div className="shell missionInner">
          <p>这个项目不靠翻译收费，也不把玩家数据变成商品。</p>
          <strong>它存在的唯一目的，是让语言不再成为一起游戏的门槛。</strong>
        </div>
      </section>

      <section className="section shell" id="features">
        <div className="sectionHead">
          <div><span className="sectionKicker">核心能力</span><h2>翻译得更多，也克制得更多</h2></div>
          <p>模组只改显示层，不修改服务器数据，不代表玩家发送消息，也不会阻塞主线程。</p>
        </div>
        <div className="featureGrid">
          {features.map((item) => (
            <article className="featureCard" key={item.title}>
              <span className="featureMark">{item.mark}</span>
              <h3>{item.title}</h3>
              <p>{item.body}</p>
            </article>
          ))}
        </div>
      </section>

      <section className="privacySection" id="privacy">
        <div className="shell privacyGrid">
          <div className="privacyCopy">
            <span className="sectionKicker light">隐私设计</span>
            <h2>该保护的保持原样，也把选择权交给你。</h2>
            <p>文本先在本地被拆分。只有需要翻译的自然语言片段会进入离线模型或你自行配置的 API。</p>
            <ul>
              <li><span>01</span> 玩家名称默认保护，可主动开启翻译</li>
              <li><span>02</span> 服务器域名、IP 地址与端口</li>
              <li><span>03</span> URL、数字、格式代码与已有中文</li>
            </ul>
          </div>
          <div className="privacyDiagram" aria-label="隐私处理流程示意">
            <div className="inputLine">Welcome <mark>Steve_42</mark> to <mark>play.example.cn:25565</mark></div>
            <div className="splitLabel">本地拆分</div>
            <div className="tokens">
              <span className="translateToken">Welcome</span>
              <span className="lockToken">Steve_42 🔒</span>
              <span className="translateToken">to</span>
              <span className="lockToken">play.example.cn:25565 🔒</span>
            </div>
            <div className="resultLine"><b>欢迎</b> Steve_42 <b>来到</b> play.example.cn:25565</div>
            <small>默认锁定字段不会进入翻译模型</small>
          </div>
        </div>
      </section>

      <section className="section shell" id="versions">
        <div className="sectionHead compact">
          <div><span className="sectionKicker">兼容状态</span><h2>先把常用版本做稳</h2></div>
          <p>每个版本都需要独立适配和实机验证。不会用“理论兼容”冒充已经支持。</p>
        </div>
        <div className="versionTable">
          <div className="versionHeader"><span>Minecraft</span><span>加载器</span><span>状态</span></div>
          {versions.map(([version, loader, state, kind]) => (
            <div className="versionRow" key={`${version}-${loader}`}>
              <strong>{version}</strong><span>{loader}</span>
              <span className={`versionState ${kind}`}><i />{state}</span>
            </div>
          ))}
        </div>
      </section>

      <section className="howSection" id="how">
        <div className="shell">
          <div className="sectionHead compact">
            <div><span className="sectionKicker">开始使用</span><h2>三步开始翻译</h2></div>
          </div>
          <div className="steps">
            <article><b>1</b><h3>选择对应版本</h3><p>下载与你的 Minecraft 版本及 Forge、Fabric 或 NeoForge 加载器匹配的 JAR。</p></article>
            <article><b>2</b><h3>放入 mods 文件夹</h3><p>不要改名或解压。Fabric、现代 Forge 与 NeoForge 均可按 U 打开设置。</p></article>
            <article><b>3</b><h3>等待离线模型就绪</h3><p>默认优先国内镜像下载并校验文件；完成后即可在服务器中自动翻译。</p></article>
          </div>
        </div>
      </section>

      <section className="downloadSection shell" id="download">
        <div className="downloadIntro">
          <span className="sectionKicker light">{releaseVersion} 正式版</span>
          <h2>免费使用，也欢迎一起把它做得更好。</h2>
          <p>先选加载器，再选 Minecraft 版本。本次提供 37 个可直接安装的 JAR。更新前请删除 mods 文件夹里所有旧版本的 MCAutoTranslationTool-* 文件（不分版本号），只保留与你的 Minecraft 版本及加载器完全对应的 {releaseVersion} 文件。</p>
        </div>
        <div className="downloadGroups">
          {downloadGroups.map((group) => (
            <section className="downloadGroup" key={group.title} aria-labelledby={`download-${group.title}`}>
              <h3 id={`download-${group.title}`}>{group.title}</h3>
              <p>{group.note}</p>
              <div className="downloadGrid">
                {group.items.map((item) => (
                  <article
                    className={group.featured ? "downloadCard featured" : "downloadCard"}
                    key={`${item.version}-${item.loader}`}
                  >
                    <div>
                      <strong>Minecraft {item.version}</strong>
                      <span>{item.loader} · {item.java}</span>
                    </div>
                    <a
                      className="lightButton"
                      href={`${githubDownloadBase}/${item.file}`}
                      aria-label={`从 GitHub 下载 Minecraft ${item.version} ${item.loader} 版本`}
                    >
                      从 GitHub 下载 <span aria-hidden="true">↓</span>
                    </a>
                  </article>
                ))}
              </div>
            </section>
          ))}
        </div>
        <div className="downloadMeta">
          <a href={`${githubDownloadBase}/SHA256SUMS.txt`}>SHA-256 校验文件（Release 版，涵盖 37 个可直接安装的 JAR）</a>
          <a href={`https://github.com/TWJohnJohn20116/mc-auto-translation-tool/releases/tag/v${releaseVersion}`}>查看正式版说明</a>
          <a href="https://github.com/TWJohnJohn20116/mc-auto-translation-tool">查看 GitHub 源代码</a>
          <a href="https://space.bilibili.com/3546631091783712">原作者：B站「我小张7272635」</a>
          <span>转载或改编请保留原作者署名 · MIT License</span>
        </div>
      </section>

      <footer className="footer shell">
        <div className="brand footerBrand"><span className="brandIcon">文</span><span><strong>MC 自动翻译工具</strong><small>完全公益的 Minecraft 翻译项目</small></span></div>
        <p>不隶属于 Mojang Studios 或 Microsoft。Minecraft 是 Mojang Studios 的商标。</p>
        <a href="https://space.bilibili.com/3546631091783712">© 2026 原作者：我小张7272635</a>
      </footer>
    </main>
  );
}
