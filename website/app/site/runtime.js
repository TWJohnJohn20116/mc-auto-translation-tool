// 首頁的互動：語言、F8 示範、版本查找器、隱私示範與螢火蟲。
// 版本資料直接讀頁面上的檔案清單（#files），所以頁面和查找器不會各寫一份。
import { COPY, DEFAULT_LANG, SCENE } from "./copy.js";
import { LANG_STORAGE_KEY } from "./first-lang.js";
import { startHarbour } from "./harbour.js";
import { iconMarkup } from "./icons.js";
import { compareVersions, DEFAULT_CHOICE, LOADERS, requirements } from "./releases.js";

const $ = (selector) => document.querySelector(selector);
const $$ = (selector) => [...document.querySelectorAll(selector)];

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

/** 反引號之間的字變成 <code>。 */
function writeText(node, text) {
  node.replaceChildren(
    ...text.split("`").map((part, i) => (i % 2 ? element("code", "", part) : part)),
  );
}

export function startSite() {
  const abort = new AbortController();
  const { signal } = abort;
  const listen = (target, type, handler) => target.addEventListener(type, handler, { signal });
  const timers = new Set();
  const later = (callback, delay) => {
    const id = setTimeout(() => {
      timers.delete(id);
      callback();
    }, delay);
    timers.add(id);
  };
  const clearTimers = () => {
    timers.forEach(clearTimeout);
    timers.clear();
  };

  const hero = $("#top");
  const calm = matchMedia("(prefers-reduced-motion: reduce)").matches;
  const release = $("#get").dataset.release;
  const lang = { now: DEFAULT_LANG };
  const text = () => COPY[lang.now];

  /* ── F8 示範 ── */
  let on = false;
  let touched = false;
  const f8 = $("#f8");
  const sceneTexts = $$("[data-t]");

  function paintScene(node, translated) {
    const scene = SCENE[lang.now];
    node.textContent = (translated ? scene.to : scene.from)[node.dataset.t];
    node.lang = translated ? lang.now : scene.fromLang;
  }
  const setF8Label = (key) => {
    $("#f8t").textContent = text()[key];
  };

  // 每盞燈亮起時，才輪到它旁邊的字（毫秒，與 globals.css 的 --l0…--l5 對齊）
  const LIT_AT = {
    c0: 120, c1: 220, c2: 320, h0: 560, h1: 660, q0: 920, q1: 1040, q2: 1160,
    q3: 1280, s0: 1440, s1: 1520, s1v: 1560, s2: 1620, s3: 1700, i0: 1900,
  };

  function toggleTranslation() {
    clearTimers();
    on = !on;
    f8.setAttribute("aria-pressed", String(on));
    hero.classList.toggle("on", on);
    hero.classList.toggle("busy", on);
    hero.classList.remove("still");
    if (!on) {
      sceneTexts.forEach((node) => {
        node.classList.remove("new");
        paintScene(node, false);
      });
      setF8Label("on");
      $("#live").textContent = text().undone;
      return;
    }
    setF8Label("busy");
    const finish = () => {
      hero.classList.remove("busy");
      setF8Label("off");
      if (touched) $("#live").textContent = text().done;
    };
    if (calm) {
      sceneTexts.forEach((node) => paintScene(node, true));
      hero.classList.add("still");
      finish();
      return;
    }
    sceneTexts.forEach((node) => {
      later(() => {
        paintScene(node, true);
        node.classList.add("new");
      }, LIT_AT[node.dataset.t]);
    });
    later(finish, 2700);
    later(() => hero.classList.add("still"), 4000);
  }

  function pressF8() {
    touched = true;
    toggleTranslation();
  }
  listen(f8, "click", pressF8);
  listen(window, "keydown", (event) => {
    if (event.key !== "F8" || event.repeat) return;
    event.preventDefault();
    f8.classList.add("down");
    pressF8();
  });
  listen(window, "keyup", (event) => {
    if (event.key === "F8") f8.classList.remove("down");
  });

  /* ── 版本查找器 ── */
  const files = $$("#files a").map((link) => ({
    loader: link.dataset.loader,
    versions: link.dataset.versions.split(" "),
    name: link.textContent,
    href: link.href,
  }));
  const findFile = (loader, version) =>
    files.find((file) => file.loader === loader && file.versions.includes(version));
  const allVersions = [...new Set(files.flatMap((file) => file.versions))].sort((a, b) =>
    compareVersions(b, a),
  );
  let { loader, version } = DEFAULT_CHOICE;

  function buildVersionList() {
    const groups = new Map();
    for (const name of allVersions) {
      const [major, minor] = name.split(".");
      const key = major !== "1" ? `${major}.x` : Number(minor) < 13 ? "old" : `1.${minor}`;
      if (!groups.has(key)) groups.set(key, []);
      groups.get(key).push(name);
    }
    $("#vers").replaceChildren(
      ...[...groups].map(([key, names], index) => {
        const group = element("div", "vg");
        const heading = element("b", "", key);
        const options = element("div");
        heading.id = `vg${index}`;
        if (key === "old") heading.dataset.i = "old";
        group.setAttribute("role", "group");
        group.setAttribute("aria-labelledby", heading.id);
        for (const name of names) {
          const option = element("button", "v", name);
          option.type = "button";
          option.tabIndex = -1;
          option.dataset.v = name;
          option.setAttribute("role", "option");
          options.append(option);
        }
        group.append(heading, options);
        return group;
      }),
    );
  }
  buildVersionList();
  const versionOptions = $$("#vers .v");

  function showChoice() {
    const t = text();
    const file = findFile(loader, version);
    $$("#loaders label").forEach((label, index) => {
      label.classList.toggle("no", !findFile(LOADERS[index], version));
    });
    $("#ver").textContent = version;
    $("#dim").textContent = t.dim(loader);
    $("#dim").hidden = allVersions.every((name) => findFile(loader, name));
    versionOptions.forEach((option) => {
      option.setAttribute("aria-selected", String(option.dataset.v === version));
      option.classList.toggle("no", !findFile(loader, option.dataset.v));
    });
    $("#say").textContent = (file ? t.sayOk : t.sayNo)(loader, version);

    $("#got").innerHTML = iconMarkup(file ? "jar" : "chest");
    $("#file").textContent = file ? file.name : t.none(loader, version);
    $("#need").replaceChildren(
      ...(file ? requirements(t, loader, version) : []).map((need) =>
        element("li", need.warn ? "w" : "", need.text),
      ),
    );
    $("#get").hidden = !file;
    $("#beta").hidden = !file;
    $("#swap").hidden = Boolean(file);
    if (file) {
      $("#get").href = file.href;
      return;
    }
    $("#swap").replaceChildren(
      ...LOADERS.filter((name) => findFile(name, version)).map((name) => {
        const button = element("button", "gold", t.use(name));
        button.type = "button";
        button.dataset.l = name;
        return button;
      }),
    );
  }

  const radioFor = (name) => $(`#loaders input[value=${name}]`);
  // 有些瀏覽器重新整理後會還原上次勾選的項目，先對齊預設值
  radioFor(loader).checked = true;

  function chooseLoader(name) {
    loader = name;
    const radio = radioFor(name);
    radio.checked = true;
    showChoice();
    return radio;
  }
  listen($("#loaders"), "change", (event) => chooseLoader(event.target.value));
  listen($("#swap"), "click", (event) => {
    const name = event.target.dataset.l;
    if (name) chooseLoader(name).focus();
  });

  /** 兩個自製選單共用的開關行為。 */
  function dropdown({ box, button, menu, onOpen }) {
    const close = (refocus) => {
      if (menu.hidden) return;
      menu.hidden = true;
      box.classList.remove("open");
      button.setAttribute("aria-expanded", "false");
      if (refocus) button.focus();
    };
    const open = () => {
      menu.hidden = false;
      box.classList.add("open");
      button.setAttribute("aria-expanded", "true");
      onOpen();
    };
    listen(button, "click", () => (menu.hidden ? open() : close(true)));
    listen(button, "keydown", (event) => {
      if (event.key !== "ArrowDown" && event.key !== "ArrowUp") return;
      event.preventDefault();
      open();
    });
    listen(menu, "keydown", (event) => {
      if (event.key === "Escape") event.preventDefault();
      if (event.key === "Escape" || event.key === "Tab") close(true);
    });
    listen(window, "pointerdown", (event) => {
      if (!box.contains(event.target)) close(false);
    });
    return close;
  }

  const versionButton = $("#ver");
  const versionMenu = $("#menu");
  const closeVersions = dropdown({
    box: $("#pick"),
    button: versionButton,
    menu: versionMenu,
    onOpen() {
      const room =
        $("#download").getBoundingClientRect().bottom -
        versionButton.getBoundingClientRect().bottom - 90;
      const height = Math.max(220, Math.min(430, room, innerHeight * 0.62));
      versionMenu.style.setProperty("--mh", `${height}px`);
      versionMenu.scrollIntoView({ block: "nearest" });
      const list = $("#vers");
      const current = versionOptions.find((option) => option.dataset.v === version);
      current.focus({ preventScroll: true });
      list.scrollTop +=
        current.getBoundingClientRect().top - list.getBoundingClientRect().top -
        list.clientHeight / 2 + 20;
    },
  });
  listen(versionMenu, "click", (event) => {
    const option = event.target.closest(".v");
    if (!option) return;
    version = option.dataset.v;
    showChoice();
    closeVersions(true);
  });

  /** 上下鍵：移到上一列或下一列，水平位置最接近的那一格。 */
  function optionInNextRow(from, direction) {
    const start = from.getBoundingClientRect();
    const candidates = versionOptions
      .map((option) => ({ option, box: option.getBoundingClientRect() }))
      .filter(({ box }) => (direction > 0 ? box.top > start.top + 9 : box.top < start.top - 9));
    if (!candidates.length) return undefined;
    const tops = candidates.map(({ box }) => box.top);
    const row = direction > 0 ? Math.min(...tops) : Math.max(...tops);
    return candidates
      .filter(({ box }) => Math.abs(box.top - row) < 9)
      .sort((a, b) => Math.abs(a.box.left - start.left) - Math.abs(b.box.left - start.left))[0]
      .option;
  }
  let typed = "";
  let typedTimer;
  listen(versionMenu, "keydown", (event) => {
    const current = document.activeElement;
    const index = versionOptions.indexOf(current);
    const moves = {
      ArrowRight: () => versionOptions[index + 1],
      ArrowLeft: () => versionOptions[index - 1],
      ArrowDown: () => optionInNextRow(current, 1),
      ArrowUp: () => optionInNextRow(current, -1),
      Home: () => versionOptions[0],
      End: () => versionOptions.at(-1),
    };
    let target;
    if (moves[event.key]) {
      event.preventDefault();
      target = moves[event.key]();
    } else if (/^[\d.]$/.test(event.key)) {
      // 直接打版本號也能跳過去
      clearTimeout(typedTimer);
      typed += event.key;
      typedTimer = setTimeout(() => {
        typed = "";
      }, 900);
      target =
        versionOptions.find((option) => option.dataset.v === typed) ??
        versionOptions.find((option) => option.dataset.v.startsWith(typed));
    }
    if (!target) return;
    target.focus({ preventScroll: true });
    target.scrollIntoView({ block: "nearest", behavior: "instant" });
  });

  /* ── 語言 ── */
  const langOptions = $$("#langs .v");

  function fillTokens(selector, words, className) {
    $(selector).replaceChildren(
      ...words.map((word) =>
        element("span", `tok ${word.startsWith("*") ? "keep" : className}`, word.replace("*", "")),
      ),
    );
  }

  function setLang(next) {
    lang.now = next;
    const root = document.documentElement;
    const t = text();
    root.lang = next;
    document.title = t.title(release);
    langOptions.forEach((option) => {
      const selected = option.dataset.l === next;
      option.setAttribute("aria-selected", String(selected));
      if (selected) $("#langt").textContent = option.textContent;
    });
    $$("[data-i]").forEach((node) => writeText(node, t[node.dataset.i]));
    $("#beta").textContent = t.beta(release);
    $("#all").textContent = t.all(files.length);
    fillTokens("#cutA", t.cA, "");
    fillTokens("#cutB", t.cB, "go");
    fillTokens("#cutC", t.cC, "");
    fillTokens("#cutS", t.cA.filter((word) => word.startsWith("*")), "");

    clearTimers();
    hero.classList.remove("busy");
    if (on) hero.classList.add("still");
    sceneTexts.forEach((node) => {
      node.classList.remove("new");
      paintScene(node, on);
    });
    setF8Label(on ? "off" : "on");
    showChoice();
    root.removeAttribute("data-swap");
  }

  const langMenu = $("#langs");
  const closeLangs = dropdown({
    box: $("#tongue"),
    button: $("#lang"),
    menu: langMenu,
    onOpen: () => langOptions.find((option) => option.dataset.l === lang.now).focus(),
  });
  listen(langMenu, "click", (event) => {
    const option = event.target.closest(".v");
    if (!option) return;
    setLang(option.dataset.l);
    try {
      localStorage.setItem(LANG_STORAGE_KEY, lang.now);
    } catch {
      // 瀏覽器不允許儲存時，這次照樣切換，只是下次不會記得
    }
    closeLangs(true);
  });
  listen(langMenu, "keydown", (event) => {
    const index = langOptions.indexOf(document.activeElement);
    const count = langOptions.length;
    const target = {
      ArrowDown: (index + 1) % count,
      ArrowUp: (index + count - 1) % count,
      Home: 0,
      End: count - 1,
    }[event.key];
    if (target === undefined) return;
    event.preventDefault();
    langOptions[target].focus();
  });

  const initial = document.documentElement.lang;
  setLang(COPY[initial] ? initial : DEFAULT_LANG);

  /* ── 進場自動示範一次；使用者先動手就不搶 ── */
  // 計時器獨立一個：在示範開始前切換語言，不該把示範一起取消
  let demoTimer;
  function autoDemo() {
    demoTimer = setTimeout(() => {
      if (touched || on) return;
      f8.classList.add("down");
      demoTimer = setTimeout(() => {
        f8.classList.remove("down");
        if (!touched && !on) toggleTranslation();
      }, 170);
    }, 1500);
  }
  if (calm) toggleTranslation();
  else if (document.readyState === "complete") autoDemo();
  else listen(window, "load", autoDemo);

  const cleanups = [];
  if (!calm) {
    cleanups.push(
      startSorting(),
      startFireflies(hero, () => on, listen),
      startHarbour(hero, () => on),
    );
  }

  return () => {
    abort.abort();
    clearTimers();
    clearTimeout(typedTimer);
    clearTimeout(demoTimer);
    cleanups.forEach((cleanup) => cleanup());
  };
}

/** 分揀桌：第一次捲到時，字卡從訊息分到兩格，再合回一句。 */
function startSorting() {
  const cards = (selector, keep) =>
    [...$(selector).children].filter(
      (card) => keep === undefined || card.classList.contains("keep") === keep,
    );
  const fly = (to, from, delay) =>
    to.forEach((card, index) => {
      const start = from[index].getBoundingClientRect();
      const end = card.getBoundingClientRect();
      const transform = `translate(${start.left - end.left}px,${start.top - end.top}px)`;
      card.animate(
        [
          { transform, opacity: 0 },
          { transform, opacity: 1, offset: 0.12 },
          { transform: "none", opacity: 1 },
        ],
        {
          duration: 760,
          delay: delay + index * 140,
          easing: "cubic-bezier(.3,.7,.2,1)",
          fill: "backwards",
        },
      );
    });
  const observer = new IntersectionObserver(
    ([entry]) => {
      if (!entry.isIntersecting) return;
      observer.disconnect();
      fly(cards("#cutS"), cards("#cutA", true), 500);
      fly(cards("#cutB"), cards("#cutA", false), 900);
      fly(cards("#cutC", true), cards("#cutS"), 2300);
      fly(cards("#cutC", false), cards("#cutB"), 2600);
    },
    { threshold: 0.55 },
  );
  observer.observe($("#sort"));
  return () => observer.disconnect();
}

/** 螢火蟲：只在亮燈且首屏可見時運作。 */
function startFireflies(hero, isOn, listen) {
  const canvas = $("#flies");
  const context = canvas.getContext("2d");
  const flies = Array.from({ length: 34 }, () => ({
    x: Math.random(),
    y: 0.45 + Math.random() * 0.5,
    phase: Math.random() * 6.3,
    speed: 0.3 + Math.random() * 0.7,
    size: Math.random() < 0.3 ? 4 : 3,
  }));
  let width;
  let height;
  let visible = true;
  let glow = 0;
  let frame = 0;

  const resize = () => {
    width = canvas.width = hero.clientWidth;
    height = canvas.height = hero.clientHeight;
  };
  resize();
  listen(window, "resize", resize);
  const observer = new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
  });
  observer.observe(hero);

  function draw(now) {
    frame = requestAnimationFrame(draw);
    if (!visible) return;
    glow += ((isOn() ? 1 : 0) - glow) * 0.03;
    context.clearRect(0, 0, width, height);
    if (glow < 0.02) return;
    for (const { x, y, phase, speed, size } of flies) {
      const a = (now / 1000) * speed + phase;
      const left = ((x + Math.sin(a * 0.6) * 0.025 + a * 0.004) % 1) * width;
      const top = (y + Math.sin(a * 0.9 + phase) * 0.03) * height;
      const alpha = Math.max(0, Math.sin(a * 1.7)) * glow;
      context.fillStyle = `rgba(255,196,92,${alpha * 0.16})`;
      context.fillRect(Math.trunc(left - size * 2), Math.trunc(top - size * 2), size * 5, size * 5);
      context.fillStyle = `rgba(255,226,150,${alpha})`;
      context.fillRect(Math.trunc(left), Math.trunc(top), size, size);
    }
  }
  frame = requestAnimationFrame(draw);
  return () => {
    cancelAnimationFrame(frame);
    observer.disconnect();
  };
}
