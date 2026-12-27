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

const FABRIC_BOOTSTRAP_ONLY = ["1.14", "1.14.1", "1.14.2"];

/** 檔名下方的需求清單；warn 代表要用警告色。 */
export function requirements(text, loader, version) {
  const list = [{ text: text.java(javaFor(version)) }];
  if (loader !== "Fabric") return [...list, { text: text.noext }];
  list.push({ text: text.ldr(fabricLoaderFor(version)) }, { text: text.api(version) });
  if (FABRIC_BOOTSTRAP_ONLY.includes(version)) list.push({ text: text.boot, warn: true });
  return list;
}
