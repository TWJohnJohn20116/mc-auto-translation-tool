import type { Metadata, Viewport } from "next";
import "./globals.css";

// GitHub Pages 以專案頁子路徑提供網站。NEXT_PUBLIC_SITE_URL 帶完整 origin + 子路徑，
// 刻意不設備用 origin：以 `/` 開頭的資產 URL 會在解析時丟掉 base path，任何備用
// 網域都會產生指向不存在圖檔的連結（見 website/README.md）。
function resolveMetadataBase(value: string | undefined): URL | undefined {
  if (!value) return undefined;
  try {
    const url = new URL(value);
    if (url.pathname !== "/" && !url.pathname.endsWith("/")) url.pathname += "/";
    return url;
  } catch {
    return undefined;
  }
}

const metadataBase = resolveMetadataBase(process.env.NEXT_PUBLIC_SITE_URL);

// 兩張社群卡片共用同一張預覽圖；路徑與尺寸集中在這裡，避免 og:image 與
// twitter:image 漂移（測試會同時斷言兩者）。metadata URL 是對 metadataBase
// 解析的，所以子路徑必須寫在路徑本身，不能以 `/` 開頭。
const BASE_PATH = "/mc-auto-translation-tool";
const OG_CARD_PATH = "/og-card.png";
const TITLE_FONT_PATH = `${BASE_PATH}/fonts/lantern-24.woff2`;
const FAVICON_PATH = `${BASE_PATH}/favicon.svg`;
const OG_CARD_WIDTH = 1200;
const OG_CARD_HEIGHT = 628;

export const metadata: Metadata = {
  metadataBase,
  title: "MC 自动翻译工具",
  description: "完全公益、免费开源的 Minecraft Java 版全界面自动翻译模组。",
  icons: { icon: FAVICON_PATH, shortcut: FAVICON_PATH },
  openGraph: {
    title: "MC 自动翻译工具",
    description: "让语言不再成为一起游戏的门槛。",
    type: "website",
    images: [
      {
        url: OG_CARD_PATH,
        width: OG_CARD_WIDTH,
        height: OG_CARD_HEIGHT,
        alt: "MC 自动翻译工具：夜晚的方块港口，告示牌已翻译成中文",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "MC 自动翻译工具",
    description: "让语言不再成为一起游戏的门槛。",
    images: [OG_CARD_PATH],
  },
};

export const viewport: Viewport = { themeColor: "#1c1f3a" };

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    // 頁首的語言判斷會在 React 接手前改寫 <html> 的屬性，所以這一層不比對差異
    <html lang="zh-CN" suppressHydrationWarning>
      <head>
        <link
          rel="preload"
          href={TITLE_FONT_PATH}
          as="font"
          type="font/woff2"
          crossOrigin="anonymous"
        />
      </head>
      <body>{children}</body>
    </html>
  );
}
