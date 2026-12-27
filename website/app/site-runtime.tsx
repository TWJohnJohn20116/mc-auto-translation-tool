"use client";

import { useEffect } from "react";
import { startSite } from "./site/runtime.js";

// 頁面本體是靜態 HTML；這個元件只負責在載入後接上互動，本身不畫任何東西。
export function SiteRuntime() {
  useEffect(() => startSite(), []);
  return null;
}
