// 下載規則：哪個 Minecraft 版本要用哪個 Java、哪個 Fabric Loader。檔案清單本身在 page.tsx。
export const LOADERS = ["Fabric", "Forge", "NeoForge"];
export const DEFAULT_CHOICE = { loader: "Fabric", version: "1.21.1" };

export function compareVersions(left, right) {
  const a = left.split(".").map(Number);
  const b = right.split(".").map(Number);
  for (let i = 0; i < 3; i += 1) {
    const difference = (a[i] || 0) - (b[i] || 0);
    if (difference) return difference;
  }
  return 0;
}

export function javaFor(version) {
  if (compareVersions(version, "26") >= 0) return 25;
  if (compareVersions(version, "1.20.5") >= 0) return 21;
  if (compareVersions(version, "1.17") >= 0) return 17;
  return 8;
}

// 外層 bundle 的下限是 0.19.3，但 26.4 與 26.4.1 的內嵌成員要求 0.20.1
export function fabricLoaderFor(version) {
  return compareVersions(version, "26.4") >= 0 ? "0.20.1" : "0.19.3";
}

// 1.15.2 以前的 Fabric 版本自行處理按鍵與事件，不需要 Fabric API
export function needsFabricApi(version) {
  return compareVersions(version, "1.16") >= 0;
}

/** 檔名下方的需求清單。 */
export function requirements(text, loader, version) {
  const list = [{ text: text.java(javaFor(version)) }];
  if (loader !== "Fabric") return [...list, { text: text.noext }];
  list.push({ text: text.ldr(fabricLoaderFor(version)) });
  list.push({ text: needsFabricApi(version) ? text.api(version) : text.noext });
  return list;
}
