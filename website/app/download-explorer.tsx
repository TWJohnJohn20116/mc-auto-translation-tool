"use client";

import { useState } from "react";

export interface DownloadItem {
  version: string;
  loader: string;
  java: string;
  file: string;
}

export interface DownloadGroup {
  title: string;
  note: string;
  featured: boolean;
  items: DownloadItem[];
}

interface DownloadExplorerProps {
  groups: DownloadGroup[];
  downloadBase: string;
  releaseVersion: string;
}

const quickVersions = ["1.20.1", "1.21.11", "26.4.1", "1.12.2"];
const versionQueryPattern = /^\d+(?:\.\d+){1,2}$/;
const loaderMarks: Record<string, string> = {
  Fabric: "Fa",
  Forge: "Fo",
  NeoForge: "Ne",
};

function parseVersion(value: string): number[] {
  return value.split(".").map((part) => Number(part));
}

function compareVersion(left: string, right: string): number {
  const leftParts = parseVersion(left);
  const rightParts = parseVersion(right);
  const length = Math.max(leftParts.length, rightParts.length);
  for (let index = 0; index < length; index += 1) {
    const leftValue = leftParts[index] ?? 0;
    const rightValue = rightParts[index] ?? 0;
    if (leftValue !== rightValue) return leftValue - rightValue;
  }
  return 0;
}

function matchesVersionSpec(spec: string, target: string): boolean {
  const base = spec.split("（")[0];
  return base.split(/[、，,;；]/).some((segment) => {
    const trimmed = segment.trim();
    if (!trimmed) return false;
    const range = trimmed.split(/[–—-]/).map((part) => part.trim());
    if (range.length === 2) {
      return compareVersion(range[0], target) <= 0 && compareVersion(target, range[1]) <= 0;
    }
    return compareVersion(trimmed, target) === 0;
  });
}

function itemMatchesQuery(groupTitle: string, item: DownloadItem, rawQuery: string): boolean {
  const query = rawQuery.trim().toLowerCase();
  if (!query) return true;
  const versionQuery = query.replace(/^mc\s*/, "").replace(/^v(?=\d)/, "");
  if (versionQueryPattern.test(versionQuery)) {
    return matchesVersionSpec(item.version, versionQuery);
  }
  return [groupTitle, item.version, item.loader, item.java, item.file].some((value) =>
    value.toLowerCase().includes(query),
  );
}

export function DownloadExplorer({ groups, downloadBase, releaseVersion }: DownloadExplorerProps) {
  const [loader, setLoader] = useState("all");
  const [query, setQuery] = useState("");
  const totalJars = groups.reduce((sum, group) => sum + group.items.length, 0);
  const availableLoaders = [
    { id: "all", label: "全部", count: totalJars },
    ...groups.map((group) => ({ id: group.title, label: group.title, count: group.items.length })),
  ];
  const filteredGroups = groups
    .filter((group) => loader === "all" || group.title === loader)
    .map((group) => ({
      ...group,
      items: group.items.filter((item) => itemMatchesQuery(group.title, item, query)),
    }))
    .filter((group) => group.items.length > 0);
  const visibleJars = filteredGroups.reduce((sum, group) => sum + group.items.length, 0);
  const hasFilters = loader !== "all" || query.trim().length > 0;

  const resetFilters = () => {
    setLoader("all");
    setQuery("");
  };

  const selectQuickVersion = (version: string) => {
    setLoader("all");
    setQuery(version);
  };

  return (
    <div className="explorer">
      <div className="explorerToolbar">
        <div className="toolbarRow">
          <div className="loaderTabs" role="group" aria-label="按加载器筛选">
            {availableLoaders.map((option) => (
              <button
                key={option.id}
                type="button"
                className="loaderTab"
                aria-pressed={loader === option.id}
                onClick={() => setLoader(option.id)}
              >
                <span>{option.label}</span>
                <small>{option.count}</small>
              </button>
            ))}
          </div>

          <div className="searchField">
            <svg viewBox="0 0 20 20" width="18" height="18" aria-hidden="true" focusable="false">
              <circle cx="8.5" cy="8.5" r="5.2" fill="none" stroke="currentColor" strokeWidth="1.8" />
              <path d="M12.5 12.5 17 17" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" />
            </svg>
            <label className="srOnly" htmlFor="download-search">搜索 Minecraft 版本、加载器或 Java</label>
            <input
              id="download-search"
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="输入完整版本，如 1.20.1，或加载器 / Java"
              autoComplete="off"
              spellCheck={false}
            />
            {query ? (
              <button
                type="button"
                className="searchClear"
                aria-label="清空搜索"
                onClick={() => setQuery("")}
              >
                ×
              </button>
            ) : null}
          </div>
        </div>

        <div className="quickRow">
          <span className="quickLabel">快速查找</span>
          {quickVersions.map((version) => (
            <button
              key={version}
              type="button"
              className="quickButton"
              aria-pressed={query === version}
              onClick={() => selectQuickVersion(version)}
            >
              {version}
            </button>
          ))}
          <span className="quickHint">输入版本后，会同时列出三个加载器的匹配 JAR。</span>
        </div>

        <div className="explorerStatus" aria-live="polite">
          <span className="releaseTag">v{releaseVersion}</span>
          <span><strong>{visibleJars}</strong> / {totalJars} 个 JAR</span>
          <span className="statusDetail">
            {query.trim()
              ? `版本或关键词：${query.trim()}`
              : loader === "all"
                ? "显示全部加载器"
                : `仅显示 ${loader}`}
          </span>
          {hasFilters ? (
            <button type="button" className="resetButton" onClick={resetFilters}>
              清除筛选
            </button>
          ) : null}
        </div>
      </div>

      {filteredGroups.length === 0 ? (
        <div className="downloadEmpty">
          <span className="emptyGlyph" aria-hidden="true">?</span>
          <h3>没有找到匹配的版本</h3>
          <p>请检查版本号是否完整（例如 1.20.1），或清除筛选查看全部 {totalJars} 个 JAR。</p>
          <button type="button" className="resetButton resetButtonLarge" onClick={resetFilters}>
            清除筛选
          </button>
        </div>
      ) : (
        <div className="downloadGroups">
          {filteredGroups.map((group) => (
            <section
              className={`downloadGroup${group.featured ? " isFeatured" : ""}`}
              key={group.title}
              aria-labelledby={`download-${group.title}`}
            >
              <div className="groupHeader">
                <div className="groupTitleRow">
                  <span className="groupBadge" data-loader={group.title} aria-hidden="true">
                    {loaderMarks[group.title] ?? group.title.slice(0, 2)}
                  </span>
                  <h3 id={`download-${group.title}`}>{group.title}</h3>
                  <span className="groupCount">{group.items.length} 个 JAR</span>
                </div>
                <p className="groupNote">{group.note}</p>
              </div>

              <div className="downloadGrid">
                {group.items.map((item) => (
                  <article className="downloadCard" key={`${group.title}-${item.version}-${item.loader}`}>
                    <div className="downloadCardInfo">
                      <span className="mcEyebrow">MINECRAFT</span>
                      <strong className="mcVersion">Minecraft {item.version}</strong>
                      <span className="loaderSpec">{item.loader} · {item.java}</span>
                      <code className="releaseFileName" title={item.file}>{item.file}</code>
                    </div>
                    <a
                      className="downloadButton"
                      href={`${downloadBase}/${item.file}`}
                      aria-label={`从 GitHub 下载 Minecraft ${item.version} ${item.loader} 版本`}
                    >
                      <span>从 GitHub 下载</span>
                      <svg viewBox="0 0 16 16" width="15" height="15" aria-hidden="true" focusable="false">
                        <path d="M8 2v10M4 8l4 4 4-4" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
                      </svg>
                    </a>
                  </article>
                ))}
              </div>
            </section>
          ))}
        </div>
      )}
    </div>
  );
}
