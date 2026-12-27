import type { Metadata } from "next";
import { Fragment, type ElementType } from "react";
import { COPY, DEFAULT_LANG, SCENE } from "./site/copy.js";
import { FIRST_LANG_SCRIPT } from "./site/first-lang.js";
import { iconMarkup } from "./site/icons.js";
import { DEFAULT_CHOICE, LOADERS, requirements } from "./site/releases.js";
import { SiteRuntime } from "./site-runtime";

// Single source of truth for the released version. Every mention on the page
// (title, description, buttons) derives from it, so a bump cannot leave one of
// them behind; the CI version check reads this exact declaration.
const releaseVersion = "1.4.1-beta4";

// 權威是 settings.gradle 宣告的 Fabric 版本專案數；測試會拿它與這個常數、
// 下方 fabric-all 的版本清單，以及四份 README 的同一句互比。
const fabricImplementations = 53;

export const metadata: Metadata = {
  title: `MC 自动翻译工具｜${releaseVersion} 测试版`,
  description:
    `MC 自动翻译工具 ${releaseVersion} 测试版，共 25 个可直接安装的 JAR，按 Fabric／Forge／NeoForge 分组；Fabric 单一 JAR 内含 ${fabricImplementations} 个精确版本实现（1.13–1.13.2、1.14–1.15.2、1.16–1.16.5、1.17–1.18.2、1.19–1.19.4、1.20–1.20.6、1.21–1.21.11、26.1–26.4.1），要求 Fabric Loader 0.19.3 或更新；Forge 覆盖 1.8.9、1.12.2、1.16.5、1.18.2、1.19.2、1.20.1、1.21／1.21.1／1.21.3–1.21.5、1.21.6–1.21.8、1.21.9–1.21.11、26.1–26.1.2、26.2、26.3、26.4–26.4.1；NeoForge 共 11 颗兼容族群 JAR，覆盖 22 个版本（1.20.1、1.20.4、1.20.6、26.2、26.3 各自独立，其余版本在 payload 逐 entry 相同时合并为 1.21–1.21.1、1.21.2–1.21.5、1.21.6–1.21.8、1.21.9–1.21.11、26.1–26.1.2、26.4–26.4.1），没有 1.20.2、1.20.3 与 1.20.5。1.3.1–1.12.2 的 Fabric／Ornithe 目标未随本版发布：1.3.1–1.8.8 共 26 个版本、1.8.9–1.12.2 共 15 个版本可自源码构建。`,
};

const repository = "https://github.com/TWJohnJohn20116/mc-auto-translation-tool";
const githubDownloadBase = `${repository}/releases/download/v${releaseVersion}`;

const releaseJar = (name: string) =>
  `MCAutoTranslationTool-${releaseVersion}-${name}.jar`;
// Forge and NeoForge artefacts carry an `mc` prefix; the Fabric single JAR does not.
const releaseFile = (target: string) => releaseJar(`mc${target}`);

// 每個檔案逐一列出真正支援的版本，不寫區間：版本查找器直接讀這份清單，
// 沒列到的版本（例如 Forge 1.21.2、NeoForge 1.20.2）就會顯示沒有檔案。
const downloads = [
  {
    loader: "Fabric",
    file: releaseJar("fabric-all"),
    versions:
      "1.13 1.13.1 1.13.2 1.14 1.14.1 1.14.2 1.14.3 1.14.4 1.15 1.15.1 1.15.2 1.16 1.16.1 1.16.2 1.16.3 1.16.4 1.16.5 1.17 1.17.1 1.18 1.18.1 1.18.2 1.19 1.19.1 1.19.2 1.19.3 1.19.4 1.20 1.20.1 1.20.2 1.20.3 1.20.4 1.20.5 1.20.6 1.21 1.21.1 1.21.2 1.21.3 1.21.4 1.21.5 1.21.6 1.21.7 1.21.8 1.21.9 1.21.10 1.21.11 26.1 26.1.1 26.1.2 26.2 26.3 26.4 26.4.1",
  },
  { loader: "Forge", file: releaseFile("1.8.9-forge"), versions: "1.8.9" },
  { loader: "Forge", file: releaseFile("1.12.2-forge"), versions: "1.12.2" },
  { loader: "Forge", file: releaseFile("1.16.5-forge"), versions: "1.16.5" },
  { loader: "Forge", file: releaseFile("1.18.2-forge"), versions: "1.18.2" },
  { loader: "Forge", file: releaseFile("1.19.2-forge"), versions: "1.19.2" },
  { loader: "Forge", file: releaseFile("1.20.1-forge"), versions: "1.20.1" },
  { loader: "Forge", file: releaseFile("1.21-1.21.5-forge"), versions: "1.21 1.21.1 1.21.3 1.21.4 1.21.5" },
  { loader: "Forge", file: releaseFile("1.21.6-1.21.8-forge"), versions: "1.21.6 1.21.7 1.21.8" },
  { loader: "Forge", file: releaseFile("1.21.9-1.21.11-forge"), versions: "1.21.9 1.21.10 1.21.11" },
  { loader: "Forge", file: releaseFile("26.1-26.1.2-forge"), versions: "26.1 26.1.1 26.1.2" },
  { loader: "Forge", file: releaseFile("26.2-forge"), versions: "26.2" },
  { loader: "Forge", file: releaseFile("26.3-forge"), versions: "26.3" },
  { loader: "Forge", file: releaseFile("26.4-26.4.1-forge"), versions: "26.4 26.4.1" },
  { loader: "NeoForge", file: releaseFile("1.20.1-neoforge"), versions: "1.20.1" },
  { loader: "NeoForge", file: releaseFile("1.20.4-neoforge"), versions: "1.20.4" },
  { loader: "NeoForge", file: releaseFile("1.20.6-neoforge"), versions: "1.20.6" },
  { loader: "NeoForge", file: releaseFile("1.21-1.21.1-neoforge"), versions: "1.21 1.21.1" },
  { loader: "NeoForge", file: releaseFile("1.21.2-1.21.5-neoforge"), versions: "1.21.2 1.21.3 1.21.4 1.21.5" },
  { loader: "NeoForge", file: releaseFile("1.21.6-1.21.8-neoforge"), versions: "1.21.6 1.21.7 1.21.8" },
  { loader: "NeoForge", file: releaseFile("1.21.9-1.21.11-neoforge"), versions: "1.21.9 1.21.10 1.21.11" },
  { loader: "NeoForge", file: releaseFile("26.1-26.1.2-neoforge"), versions: "26.1 26.1.1 26.1.2" },
  { loader: "NeoForge", file: releaseFile("26.2-neoforge"), versions: "26.2" },
  { loader: "NeoForge", file: releaseFile("26.3-neoforge"), versions: "26.3" },
  { loader: "NeoForge", file: releaseFile("26.4-26.4.1-neoforge"), versions: "26.4 26.4.1" },
];

// 靜態匯出不會替 public/ 的路徑補上 basePath，所以在這裡明寫（與 layout.tsx 相同）。
const BASE_PATH = "/mc-auto-translation-tool";
const scene = (name: string) => `${BASE_PATH}/scene/${name}.webp`;

// 頁面以簡體中文輸出；其他語言由 site/runtime.js 在載入後替換。
const copy = COPY[DEFAULT_LANG];
const inGame = SCENE[DEFAULT_LANG];
const chosen = downloads.find(
  ({ loader, versions }) =>
    loader === DEFAULT_CHOICE.loader && versions.split(" ").includes(DEFAULT_CHOICE.version),
)!;

type CopyKey = {
  [Key in keyof typeof copy]: (typeof copy)[Key] extends string ? Key : never;
}[keyof typeof copy];

type TextProps = {
  k: CopyKey;
  as?: ElementType;
  id?: string;
  className?: string;
  href?: string;
};

/** 可切換語言的文字；反引號之間顯示成 <code>。 */
function Text({ k, as: Tag = "span", ...rest }: TextProps) {
  return (
    <Tag data-i={k} {...rest}>
      {copy[k].split("`").map((part, index) => (
        <Fragment key={index}>{index % 2 ? <code>{part}</code> : part}</Fragment>
      ))}
    </Tag>
  );
}

/** 遊戲畫面裡的文字；輸出時是還沒翻譯的原文。 */
function GameText({ k, as: Tag = "span", className }: {
  k: keyof typeof inGame.from;
  as?: ElementType;
  className?: string;
}) {
  return (
    <Tag className={className} data-t={k} lang={inGame.fromLang}>
      {inGame.from[k]}
    </Tag>
  );
}

function Icon({ name, size = 32, id }: { name: string; size?: number; id?: string }) {
  return (
    <svg
      className="ico"
      id={id}
      width={size}
      height={size}
      viewBox="0 0 16 16"
      shapeRendering="crispEdges"
      aria-hidden="true"
      dangerouslySetInnerHTML={{ __html: iconMarkup(name) }}
    />
  );
}

const PORTRAIT = "(max-width:760px),(max-aspect-ratio:4/5)";

function Harbour({ light }: { light: "off" | "on" }) {
  return (
    <picture>
      <source media={PORTRAIT} srcSet={scene(`harbour-m-${light}`)} />
      <img
        src={scene(`harbour-${light}`)}
        srcSet={`${scene(`harbour-${light}-1600`)} 1600w, ${scene(`harbour-${light}`)} 2560w`}
        sizes="max(100vw,178vh)"
        alt=""
      />
    </picture>
  );
}

const hotbar = ["boots", "sword", "map", "bread", "lamp", null, null, null, null];

const steps = [
  { title: "st1", body: "st1p", image: "hall-1", width: 494, height: 864 },
  { title: "st2", body: "st2p", image: "hall-2", width: 614, height: 587 },
  { title: "st3", body: "st3p", image: "hall-3", width: 614, height: 587 },
] as const;

const languages = [
  { code: "zh-CN", name: "简体中文" },
  { code: "zh-TW", name: "繁體中文" },
  { code: "en", name: "English" },
];

export default function Home() {
  return (
    <>
      <script dangerouslySetInnerHTML={{ __html: FIRST_LANG_SCRIPT }} />
      <Text as="a" className="skip" href="#download" k="skip" />

      <header className="hero" id="top">
        <div className="stage">
          <Harbour light="off" />
          <div className="lit">
            <Harbour light="on" />
          </div>
          <div className="beam" />
          <div className="sign">
            <GameText as="strong" k="q0" />
            <GameText as="div" k="q1" />
            <GameText as="div" k="q2" />
            <GameText as="div" k="q3" />
          </div>
          <div className="holo mc">
            <GameText className="n" k="h0" />
            <GameText k="h1" />
          </div>
        </div>
        <div className="shade" />
        <canvas id="flies" aria-hidden="true" />

        <nav className="nav">
          <a className="brand" href="#top">
            <span className="dot" aria-hidden="true" />
            <Text k="brand" />
          </a>
          <Text as="a" href="#download" k="navDl" />
          <Text as="a" href="#install" k="navIn" />
          <a href={repository}>GitHub</a>
          <div className="tongue" id="tongue">
            <button
              type="button"
              id="lang"
              aria-haspopup="listbox"
              aria-expanded="false"
              aria-controls="langs"
            >
              <span className="sr">Language: </span>
              <span id="langt">{languages[0].name}</span>
            </button>
            <div className="menu" id="langs" role="listbox" aria-label="Language" hidden>
              {languages.map(({ code, name }) => (
                <button
                  type="button"
                  className="v"
                  role="option"
                  aria-selected={code === DEFAULT_LANG}
                  tabIndex={-1}
                  data-l={code}
                  lang={code}
                  key={code}
                >
                  {name}
                </button>
              ))}
            </div>
          </div>
        </nav>

        <div className="pitch">
          <Text as="h1" k="h1" />
          <Text as="p" k="lead" />
          <div className="acts">
            <Text as="a" className="gold" href="#download" k="cta" />
            <button className="f8" id="f8" type="button" aria-pressed="false">
              <span className="key">F8</span>
              <span id="f8t">{copy.on}</span>
            </button>
          </div>
        </div>

        <div className="score mc">
          <GameText as="div" className="t" k="s0" />
          <dl>
            <div><GameText as="dt" k="s1" /><GameText as="dd" k="s1v" /></div>
            <div><GameText as="dt" k="s2" /><dd>1,204</dd></div>
            <div><GameText as="dt" k="s3" /><dd>7 / 20</dd></div>
          </dl>
          <div className="ip">play.example.net</div>
        </div>
        <div className="chat mc">
          <GameText as="div" className="sys" k="c0" />
          <div><span className="who">&lt;Alex&gt;</span> <GameText k="c1" /></div>
          <div><span className="who">&lt;Mika_07&gt;</span> <GameText k="c2" /></div>
        </div>
        <div className="bar">
          <GameText as="div" className="name mc" k="i0" />
          <div className="xp" aria-hidden="true"><i /></div>
          <ul className="slots" aria-hidden="true">
            {hotbar.map((name, index) => (
              <li className={index ? undefined : "sel"} key={index}>
                {name ? <Icon name={name} /> : null}
              </li>
            ))}
          </ul>
        </div>
        <Text as="div" className="note" k="note" />
        <p className="sr" id="live" aria-live="polite" />
      </header>

      <main>
        <section className="store" id="download" aria-labelledby="find">
          <div className="room">
            <picture>
              <source media="(max-width:900px)" srcSet={scene("store-m")} />
              <img src={scene("store-on")} loading="lazy" alt="" />
            </picture>
            <div className="say" id="say" aria-hidden="true">
              {copy.sayOk(DEFAULT_CHOICE.loader, DEFAULT_CHOICE.version)}
            </div>
          </div>
          <div className="panel">
            <Text as="h2" id="find" k="findT" />
            <div className="pick" id="pick">
              <Text className="lab" id="vl" k="vLab" />
              <button
                type="button"
                className="cur slot"
                id="ver"
                aria-haspopup="listbox"
                aria-expanded="false"
                aria-controls="menu"
                aria-labelledby="vl ver"
              >
                {DEFAULT_CHOICE.version}
              </button>
              <div className="menu" id="menu" hidden>
                <div className="vers" id="vers" role="listbox" aria-labelledby="vl" />
                <p className="dim" id="dim" />
              </div>
            </div>
            <Text className="lab" id="ll" k="lLab" />
            <div className="loaders" id="loaders" role="radiogroup" aria-labelledby="ll">
              {LOADERS.map((name) => (
                <label key={name}>
                  <input
                    type="radio"
                    name="loader"
                    value={name}
                    defaultChecked={name === DEFAULT_CHOICE.loader}
                  />
                  <span className="slot">
                    <img
                      className={`ico logo${name}`}
                      src={`${BASE_PATH}/logos/${name.toLowerCase()}.png`}
                      alt=""
                    />
                    {name}
                  </span>
                </label>
              ))}
            </div>
            <div id="out" aria-live="polite">
              <div className="slot got">
                <Icon id="got" name="jar" size={48} />
                <div>
                  <div className="file" id="file">{chosen.file}</div>
                  <ul className="need" id="need">
                    {requirements(copy, DEFAULT_CHOICE.loader, DEFAULT_CHOICE.version).map(
                      (need) => <li key={need.text}>{need.text}</li>,
                    )}
                  </ul>
                </div>
              </div>
              <a
                className="gold get primaryButton"
                id="get"
                data-release={releaseVersion}
                data-i="dl"
                href={`${githubDownloadBase}/${chosen.file}`}
              >
                {copy.dl}
              </a>
              <p className="beta sectionKicker" id="beta">{copy.beta(releaseVersion)}</p>
              <div className="swap" id="swap" hidden />
            </div>
          </div>
        </section>

        <section className="hall" id="install" aria-labelledby="install-title">
          <div className="hstage">
            <img src={scene("cellar")} width={2400} height={1350} loading="lazy" alt="" />
          </div>
          <Text as="h2" id="install-title" k="inT" />
          <ol className="steps">
            {steps.map(({ title, body, image, width, height }) => (
              <li key={title}>
                <img src={scene(image)} width={width} height={height} loading="lazy" alt="" />
                <div>
                  <Text as="h3" k={title} />
                  <Text as="p" k={body} />
                </div>
              </li>
            ))}
          </ol>
        </section>

        <section className="desk" id="privacy" aria-labelledby="privacy-title">
          <picture>
            <source media="(max-width:760px)" srcSet={scene("desk-m")} />
            <img src={scene("desk")} loading="lazy" alt="" />
          </picture>
          <div className="priv">
            <div className="sheet">
              <Text as="h2" id="privacy-title" k="prT" />
              <Text as="p" k="pr1" />
              <Text as="p" k="pr2" />
            </div>
            <div className="sort" id="sort">
              <div className="wide"><Text className="lab" k="cut1" /><div className="row" id="cutA" /></div>
              <div className="stay"><Text className="lab" k="cutK" /><div className="row" id="cutS" /></div>
              <div className="sent"><Text className="lab" k="cut2" /><div className="row" id="cutB" /></div>
              <div className="wide"><Text className="lab" k="cut3" /><div className="row" id="cutC" /></div>
            </div>
          </div>
        </section>

        <section className="cellar">
          <div className="wrap">
            <details className="all">
              <summary id="all">{copy.all(downloads.length)}</summary>
              <ul id="files">
                {downloads.map(({ loader, file, versions }) => (
                  <li key={file}>
                    <a
                      href={`${githubDownloadBase}/${file}`}
                      data-loader={loader}
                      data-versions={versions}
                    >
                      {file}
                    </a>
                  </li>
                ))}
              </ul>
            </details>
            <footer>
              <Text as="a" href={`${repository}/releases/tag/v${releaseVersion}`} k="notes" />
              <Text as="a" href={`${githubDownloadBase}/SHA256SUMS.txt`} k="sha" />
              <Text k="mit" />
              <Text k="legal" />
            </footer>
          </div>
        </section>
      </main>
      <SiteRuntime />
    </>
  );
}
