# MC 自动翻译工具官网

## 界面与交互

首页是一座夜晚的方块港口：按 F8 时灯逐盏亮起，旁边的游戏文字跟着换成中文；往下依序是版本查找器、
三步安装、隐私分拣桌与全部文件清单。页面由 `app/page.tsx` 输出为完整的静态 HTML（简体中文），
互动在载入后才接上：

- `app/page.tsx`：版本号、下载文件与每个文件支持的 Minecraft 版本（查找器直接读页面上的这份清单）；
- `app/site/copy.js`：简中、繁中、英文三份文案，键必须完全一致；
- `app/site/first-lang.js`：首屏出现前判断访客语言。自己选过的优先（只存在浏览器的 `mcat-lang`），
  其次按浏览器语言顺序：台湾、香港、澳门为繁中，其他中文为简中，其余为英文；
- `app/site/runtime.js`：F8 示范、版本查找器、语言选单与动画，由 `app/site-runtime.tsx` 启动；
- `app/site/harbour.js`：云、水面与帆船的 WebGL2 动态，只重画会动的像素；离开首屏即暂停，
  不支持 WebGL2 时保持静态图；
- `app/site/releases.js`、`app/site/icons.js`：Java／Fabric Loader 需求规则与像素图标。

动效遵循 `prefers-reduced-motion`；760px 以下或直式视窗使用另一组构图。场景图、遮罩与字型在
`public/scene/`、`public/fonts/`，加载器标志在 `public/logos/`（归各自项目所有）。
标题用的像素字型是 Sarasa Gothic 的子集衍生版（SIL OFL 1.1，见 `public/fonts/OFL.txt`），只收录
现有文案用到的字：改文案若用到新字，会先退回系统字型，需要重新产生子集。不引入新依赖、外部字体
服务或追踪脚本。

完全公益、免费开源的 Minecraft Java 版全界面自动翻译模组官网。

## 本地开发

需要 Node.js 22.19+ 与 pnpm 11（`package.json` 的 `engines` 与 `packageManager` 是唯一来源）。

```bash
pnpm install
pnpm run dev
```

## 验证

脚本与 eslint 参数都写在 `website/package.json`，这里不再抄第二份：

```bash
pnpm run lint
pnpm test
```

`pnpm test` 会先跑一次 `vinext build`，再执行 `tests/rendered-html.test.mjs` 与
`tests/chatgpt-auth.test.mjs`。后者直接 import `.ts` 模块，依赖 Node 22.18 起才默认开启的
类型剥离；低于该版本会在 import 阶段直接失败，而不是把全部测试 skip 掉后回传成功。

`rendered-html.test.mjs` 还会把页面渲染出的下载档名与根 `README.md`、三份 `docs/*/README.md`
逐一比对（同一批 25 个档名被手抄了五份，原本没有任何关卡），权威则是
`downloads/<releaseVersion>/release-assets.txt`：那份清单由 `scripts/prepare_release_assets.py`
从 `prepare-release.yml` 建好的同一批原始 JAR 推得（清单写进 `downloads/<版本>/` 并随 PR 提交；
JAR 本身只放 Actions artifact 与 GitHub Releases，#229），测试在它存在时以它为准再比一次。
只有 `downloads/<releaseVersion>` 这个目录本身还不存在（版本号 bump 后、`prepare-release` 还没跑）
时才略过；目录在、清单不在一律算失败——清单是「文件 ↔ 真实资产」比对的唯一凭据，真实资产
由 `publish-release.yml` 上架前再与它逐字节比对。

同一支测试还会把两个头条数字绑回产生端：「54 个发布目标」比对 `prepare-release.yml` 的
`TARGETS_JSON` 笔数，「53 个精确版本实现」比对 `platforms/fabric/*/versions` 的实作目录数
（`26.x` 的版本目录直接挂在 bundle 根）。改发布目标、家族档名或新增 Fabric 版本时，
这五份文件与 `page.tsx` 必须一起改，否则网站检查会红。

同一支测试还有七条关卡，都用来接住「照著文件做会失败」的漂移：把「25 个可直接安装的 JAR」
绑回页面渲染出的 `.jar` 连结数（13 份文件用四种措辞手抄，先前只守 `page.tsx` 的一种）；把文件里
反引号内的仓库路径逐一比对实际目录（`legacy/` → `platforms/forge/legacy/`、版本专案 → `versions/`
这类目录重构之后最容易漏）；把产物档名、`downloads/<版本>` 与 `--version` 的版本号绑回
`gradle.properties` 的 `mod_version`；把四份 README、`page.tsx` 与三份 `USER_GUIDE.md` 的 Fabric
版本区间清单展开后比对 `platforms/fabric/*/versions` 的目录集合（数字有守、清单没守，新增版本时
就会变成「内含 54 个实作」但只列出 53 个版本名）。另外三条守的是「贴上去就会被照抄」的形式：
资产档名 `MCAutoTranslationTool-<版本>-<目标>.jar` 的版本段必须是 `mod_version`，或用
`<mod_version>` 占位符（写少了版本段，读者会去找一个不存在的档案）；三份 `USER_GUIDE.md` 的
Forge 家族列要逐版本对上 `platforms/forge/{1.21,26.x}/versions/<版本>/build.gradle` 的
`ext.forgeVersion`；`page.tsx` 的「NeoForge 共 N 顆兼容族群 JAR」绑回
`downloads/<releaseVersion>/release-assets.txt` 的 NeoForge 可安装 JAR 数（同时保留 22 个
NeoForge 建置目标与版本目录的交叉比对），`CHANGELOG.md` 的第一段标题必须是 `## <mod_version> - `
（发布派送拿它当 release notes，漏写会在合并之后才失败）。

这些关卡只在 website job 里跑，而它由 `git diff` 决定是否启动：只有 `website/`、`README.md`、
`docs/` 有变动才跑（`build.yml`），push `main` 时一律跑。所以**反方向没有守**——
`platforms/**`、`prepare-release.yml` 的 `TARGETS_JSON`、`gradle.properties`、`downloads/**`
这些「产生端」自己变动、文件没动的 PR 不会启动这个 job，数字会在 13 份文件上静默漂移，直到下一个
动到 `website/`／`README.md`／`docs/` 的 PR（可能只是无关的 npm 更新）或发布派送才红。要补这一半，
得在 `scripts/ci/` 加一条 `check` job 的权威比对（`test_ci_docs.py` 已有同型先例），或把 `build.yml`
的 `git diff` 正则扩到那些路径——两条都属 CI／脚本分区的改动。

## 部署

官网是纯静态页面，部署到 GitHub Pages，网址为
`https://twjohnjohn20116.github.io/mc-auto-translation-tool/`。

1. **首次启用**：仓库管理员在 Settings → Pages → Build and deployment → Source 选择
   GitHub Actions（只需人工操作一次）。
2. **静态导出**：`next.config.ts` 设定 `output: "export"`、`basePath: "/mc-auto-translation-tool"`
   与 `assetPrefix: basePath`，`vinext build` 把首页与 `public/` 输出到 `website/dist/client/`，
   首页文件为 `dist/client/mc-auto-translation-tool.html`，`public/` 与 `_next/static` 也落在
   `dist/client/mc-auto-translation-tool/`；部署 workflow 会补一份
   `dist/client/index.html`（Pages 只认 `index.html` 作为目录首页），并把子目录内容再铺一份
   到 `dist/client/` 根，让 HTML 与 JS 执行期动态 import 的 `/mc-auto-translation-tool/...`
   路径都能在 Pages 上命中。
3. **自动部署**：`.github/workflows/deploy-pages.yml` 在 push `main` 且 `website/` 或该 workflow
   有变动时（也可手动 `workflow_dispatch`）用官方 `actions/configure-pages`、
   `actions/upload-pages-artifact`、`actions/deploy-pages` 部署 `website/dist/client`；
   permissions 仅 `pages: write` + `id-token: write`，`concurrency.group: pages` 防止并行覆盖。
4. **与 CI 的关系**：`.github/workflows/build.yml` 的 `website` job 负责 PR 门禁
   （PR 动到 `website/`、`README.md` 或 `docs/` 才跑，其余事件一律跑），执行同样的
   `pnpm run lint` 与 `pnpm test`；两个 workflow 都设
   `NEXT_PUBLIC_SITE_URL=https://twjohnjohn20116.github.io/mc-auto-translation-tool/`，
   确保测试验的是与部署一致的绝对 URL 分支，不会出现「测试过但部署旧版」。
5. **改绑自订网域**：把 `next.config.ts` 的 `basePath`/`assetPrefix`、
   `app/layout.tsx` 的 `BASE_PATH`、两份 workflow 的 `NEXT_PUBLIC_SITE_URL` 与
   `tests/rendered-html.test.mjs` 的 `BASE_PATH` 一起改为新根路径即可。

`app/layout.tsx` 的 `metadataBase` 只从 `NEXT_PUBLIC_SITE_URL` 取，没有备用网域；
`og:image` 与 `favicon.svg` 都带 `BASE_PATH` 前缀（不以 `/` 开头，否则 URL 解析会丢掉子路径）。
这样社群预览图会是同来源绝对 URL `https://twjohnjohn20116.github.io/mc-auto-translation-tool/og-card.png`；
Discord／Twitter／QQ／LINE 都不接受相对 URL，缺图与「指向不存在的网域」对使用者是一样的结果。
`tests/rendered-html.test.mjs` 对这条约定做双向断言，并且会检查静态导出目录里的
`mc-auto-translation-tool.html`、`favicon.svg`、`og-card.png` 与 `_next/static` 是否齐全。

网站不使用追踪器、广告或数据收集服务。
