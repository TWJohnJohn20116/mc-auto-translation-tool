import type { NextConfig } from "next";

// GitHub Pages 專案頁網址是 https://twjohnjohn20116.github.io/mc-auto-translation-tool/，
// 所有頁面與靜態資產都必須掛在這個子路徑下；改綁自訂網域（根路徑）時把 basePath 與
// assetPrefix 設為空字串、NEXT_PUBLIC_SITE_URL 改為新網域即可。
const basePath = "/mc-auto-translation-tool";

const nextConfig: NextConfig = {
  output: "export",
  basePath,
  assetPrefix: basePath,
  images: { unoptimized: true },
};

export default nextConfig;
