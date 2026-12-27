"use client";

import { useState } from "react";
import { BrandMark } from "./brand-mark";

const navigation = [
  { href: "#features", label: "功能" },
  { href: "#privacy", label: "隐私" },
  { href: "#versions", label: "兼容" },
  { href: "#how", label: "安装" },
];

const githubUrl = "https://github.com/TWJohnJohn20116/mc-auto-translation-tool";

export function SiteHeader({ releaseVersion }: { releaseVersion: string }) {
  const [open, setOpen] = useState(false);
  const closeMenu = () => setOpen(false);

  return (
    <header className="siteHeader">
      <div className="shell navShell">
        <div className="nav">
          <a className="brand" href="#top" aria-label="MC 自动翻译工具首页" onClick={closeMenu}>
            <BrandMark className="brandIcon" />
            <span className="brandText">
              <strong>MC 自动翻译工具</strong>
              <small>MC AUTO TRANSLATION TOOL</small>
            </span>
          </a>

          <nav className="navLinks" aria-label="主导航">
            {navigation.map((item) => (
              <a href={item.href} key={item.href}>
                {item.label}
              </a>
            ))}
          </nav>

          <div className="navActions">
            <a className="navGithub" href={githubUrl} target="_blank" rel="noreferrer">
              GitHub <span aria-hidden="true">↗</span>
            </a>
            <a
              className="navCta"
              href="#download"
              aria-label="获取模组"
              onClick={closeMenu}
            >
              <span className="navCtaText">获取模组</span>
              <span aria-hidden="true">↓</span>
            </a>
            <button
              type="button"
              className="menuButton"
              aria-expanded={open}
              aria-controls="mobile-menu"
              aria-label={open ? "关闭导航菜单" : "打开导航菜单"}
              onClick={() => setOpen((value) => !value)}
            >
              <span aria-hidden="true" />
              <span aria-hidden="true" />
            </button>
          </div>
        </div>

        <nav id="mobile-menu" className="mobileMenu" aria-label="移动端导航" hidden={!open}>
          {navigation.map((item) => (
            <a href={item.href} key={item.href} onClick={closeMenu}>
              <span>{item.label}</span>
              <span aria-hidden="true">↘</span>
            </a>
          ))}
          <a href={githubUrl} target="_blank" rel="noreferrer" onClick={closeMenu}>
            <span>GitHub 源代码</span>
            <span aria-hidden="true">↗</span>
          </a>
          <div className="mobileMenuFoot">
            <span>v{releaseVersion}</span>
            <span>完全公益 · 免费开源</span>
          </div>
        </nav>
      </div>
    </header>
  );
}
