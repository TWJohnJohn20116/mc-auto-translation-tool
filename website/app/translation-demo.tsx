"use client";

import { useState } from "react";

type SceneId = "chat" | "hud" | "mod";

const scenes: { id: SceneId; label: string }[] = [
  { id: "chat", label: "聊天" },
  { id: "hud", label: "计分板" },
  { id: "mod", label: "模组界面" },
];

const chatMessages = [
  {
    user: "Alex",
    initials: "AX",
    time: "12:04",
    source: "Welcome to SkyBlock!",
    translated: "欢迎来到空岛生存！",
  },
  {
    user: "Mika",
    initials: "MK",
    time: "12:05",
    source: "Anyone need a hand with the boss?",
    translated: "有人需要帮忙打 Boss 吗？",
  },
];

const hudRows = [
  { label: "玩家等级", value: "16", sourceLabel: "Player Level", sourceValue: "16" },
  { label: "在线人数", value: "2,347", sourceLabel: "Players Online", sourceValue: "2,347" },
  { label: "赛季进度", value: "72%", sourceLabel: "Season Progress", sourceValue: "72%" },
  { label: "下一场活动", value: "08:30", sourceLabel: "Next Event", sourceValue: "08:30" },
];

function LockIcon() {
  return (
    <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true" focusable="false">
      <rect x="3.2" y="7" width="9.6" height="7" rx="2" fill="currentColor" />
      <path d="M5.2 7V5.2a2.8 2.8 0 0 1 5.6 0V7" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" />
    </svg>
  );
}

function PixelCube() {
  return (
    <svg className="pixelCube" viewBox="0 0 32 32" width="32" height="32" aria-hidden="true" focusable="false">
      <path d="M16 2 29 9 16 16 3 9Z" fill="#FFD166" />
      <path d="M3 9 16 16 16 30 3 23Z" fill="#3151F5" />
      <path d="M29 9 16 16 16 30 29 23Z" fill="#FF6B3D" />
    </svg>
  );
}

function DemoLandscape() {
  return (
    <svg
      className="demoLandscape"
      viewBox="0 0 760 480"
      preserveAspectRatio="xMidYMid slice"
      aria-hidden="true"
      focusable="false"
    >
      <defs>
        <linearGradient id="demo-sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#0B1550" />
          <stop offset="48%" stopColor="#2B45D8" />
          <stop offset="100%" stopColor="#FF8A63" />
        </linearGradient>
        <linearGradient id="demo-ground" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#167D75" />
          <stop offset="100%" stopColor="#0B2E3A" />
        </linearGradient>
      </defs>
      <rect width="760" height="480" fill="url(#demo-sky)" />
      <g fill="#FFE9B0">
        <rect x="72" y="48" width="4" height="4" opacity="0.9" />
        <rect x="132" y="88" width="3" height="3" opacity="0.65" />
        <rect x="214" y="42" width="4" height="4" opacity="0.8" />
        <rect x="304" y="76" width="3" height="3" opacity="0.55" />
        <rect x="380" y="38" width="4" height="4" opacity="0.8" />
        <rect x="454" y="94" width="3" height="3" opacity="0.65" />
        <rect x="702" y="52" width="4" height="4" opacity="0.8" />
        <rect x="650" y="106" width="3" height="3" opacity="0.55" />
      </g>
      <g fill="#FF7A45">
        <rect x="552" y="54" width="96" height="128" />
        <rect x="536" y="70" width="128" height="96" />
        <rect x="568" y="42" width="64" height="152" />
        <rect x="520" y="86" width="160" height="64" />
      </g>
      <g fill="#FFB36B">
        <rect x="560" y="62" width="80" height="112" />
        <rect x="544" y="78" width="112" height="80" />
      </g>
      <g fill="#DCE5FF" opacity="0.55">
        <rect x="52" y="122" width="120" height="14" />
        <rect x="76" y="108" width="72" height="14" />
        <rect x="96" y="94" width="32" height="14" />
        <rect x="396" y="144" width="94" height="12" />
        <rect x="420" y="132" width="46" height="12" />
      </g>
      <polygon
        points="0,356 0,300 64,300 64,274 146,274 146,246 226,246 226,262 300,262 300,220 376,220 376,252 450,252 450,280 538,280 538,260 620,260 620,290 700,290 700,318 760,318 760,356"
        fill="#2535A0"
      />
      <polygon
        points="0,390 0,336 78,336 78,310 154,310 154,330 238,330 238,296 302,296 302,328 388,328 388,308 470,308 470,342 558,342 558,316 650,316 650,340 760,340 760,390"
        fill="#172472"
      />
      <rect y="380" width="760" height="100" fill="url(#demo-ground)" />
      <rect y="380" width="760" height="10" fill="#22B8A3" />
      <g fill="#5DE2C5" opacity="0.2">
        <rect x="28" y="404" width="46" height="6" />
        <rect x="112" y="424" width="66" height="6" />
        <rect x="226" y="402" width="34" height="6" />
        <rect x="330" y="432" width="56" height="6" />
        <rect x="452" y="406" width="42" height="6" />
        <rect x="566" y="428" width="70" height="6" />
        <rect x="678" y="404" width="38" height="6" />
      </g>
      <g fill="#0D3550">
        <rect x="62" y="332" width="18" height="58" />
        <rect x="32" y="314" width="78" height="30" />
        <rect x="44" y="298" width="54" height="20" />
        <rect x="684" y="344" width="16" height="48" />
        <rect x="660" y="324" width="66" height="28" />
        <rect x="674" y="308" width="38" height="20" />
      </g>
    </svg>
  );
}

function ChatScene({ showOriginal }: { showOriginal: boolean }) {
  return (
    <div className="sceneLayer chatScene">
      <div className="sceneTopRow">
        <span className="sceneTag">服务器聊天 · CHAT</span>
        <span className="sceneTag sceneTagAccent">自动翻译 ON</span>
      </div>
      <div className="chatBox">
        <div className="chatBoxHeader">
          <span><strong>服务器大厅</strong> · GLOBAL CHAT</span>
          <span>EN → 中文</span>
        </div>
        <div className="chatList">
          {chatMessages.map((message) => (
            <div className="chatMessage" key={message.user}>
              <span className="chatAvatar" aria-hidden="true">{message.initials}</span>
              <div className="chatBody">
                <div className="chatMeta">
                  <strong>{message.user}</strong>
                  <span>{message.time}</span>
                  <span className={`chatSourceTag${showOriginal ? "" : " isTranslated"}`}>
                    {showOriginal ? "原文 + 译文" : "已翻译"}
                  </span>
                </div>
                {showOriginal ? (
                  <p className="chatOriginal" lang="en">{message.source}</p>
                ) : null}
                <p className="chatTranslated">{message.translated}</p>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

function HudScene({ showOriginal }: { showOriginal: boolean }) {
  return (
    <div className="sceneLayer hudScene">
      <div className="sceneTopRow">
        <span className="sceneTag">计分板 · SCOREBOARD</span>
        <span className="sceneTag sceneTagAccent">{showOriginal ? "原文" : "实时译文"}</span>
      </div>
      <div className="scorePanel">
        <div className="scoreTitle">
          <PixelCube />
          <div>
            <strong>{showOriginal ? "SKYBLOCK" : "空岛生存"}</strong>
            <small>{showOriginal ? "SEASON 12" : "第 12 赛季"}</small>
          </div>
        </div>
        <dl className="scoreList">
          {hudRows.map((row) => (
            <div className="scoreRow" key={row.label}>
              <dt>{showOriginal ? row.sourceLabel : row.label}</dt>
              <dd>{showOriginal ? row.sourceValue : row.value}</dd>
            </div>
          ))}
        </dl>
        <div className="scoreFooter">
          <span>play.example.cn:25565</span>
          <span>12:05</span>
        </div>
      </div>
      <div className="hudFeatureChips" aria-hidden="true">
        <span>玩家列表</span>
        <span>Boss 血条</span>
        <span>动作栏</span>
      </div>
    </div>
  );
}

function ModScene({ showOriginal }: { showOriginal: boolean }) {
  return (
    <div className="sceneLayer modScene">
      <div className="sceneTopRow">
        <span className="sceneTag">模组界面 · MOD UI</span>
        <span className="sceneTag sceneTagAccent">{showOriginal ? "原文" : "全界面覆盖"}</span>
      </div>
      <div className="questPanel">
        <div className="questHeader">
          <div>
            <span>{showOriginal ? "QUEST LOG" : "任务日志"}</span>
            <strong>{showOriginal ? "DRAGON SLAYER" : "屠龙者"}</strong>
          </div>
          <span className="questLevel">LV. 42</span>
        </div>
        <div className="questBody">
          <span className="questIcon" aria-hidden="true">
            <svg viewBox="0 0 24 24" width="26" height="26" focusable="false">
              <path d="M19 3l2 2-9 9-2-2 9-9zM6 16l2 2-3 3-2-2 3-3z" fill="currentColor" />
            </svg>
          </span>
          <div>
            <small>{showOriginal ? "MAIN QUEST" : "主线任务"}</small>
            <h4>{showOriginal ? "Defeat the Ender Dragon" : "击败末影龙"}</h4>
            <p>
              {showOriginal
                ? "Find the stronghold and prepare for the final battle."
                : "找到要塞，准备迎接最终决战。"}
            </p>
          </div>
        </div>
        <div className="lootRow">
          <span>{showOriginal ? "Enchanted Diamond Sword" : "附魔钻石剑"}</span>
          <span>{showOriginal ? "Ender Pearl × 12" : "末影珍珠 × 12"}</span>
        </div>
      </div>
    </div>
  );
}

export function TranslationDemo({ privacyNote }: { privacyNote: string }) {
  const [scene, setScene] = useState<SceneId>("chat");
  const [showOriginal, setShowOriginal] = useState(false);

  return (
    <div className="demoStage" role="group" aria-label="翻译效果互动演示">
      <div className="demoWindow">
        <div className="demoChrome">
          <span className="demoDots" aria-hidden="true">
            <span />
            <span />
            <span />
          </span>
          <span className="demoWindowTitle">MINECRAFT · 服务器大厅</span>
          <span className="demoStatus">离线翻译</span>
        </div>

        <div className="demoViewport">
          <DemoLandscape />
          {scene === "chat" ? <ChatScene showOriginal={showOriginal} /> : null}
          {scene === "hud" ? <HudScene showOriginal={showOriginal} /> : null}
          {scene === "mod" ? <ModScene showOriginal={showOriginal} /> : null}
        </div>

        <div className="demoControls">
          <div className="sceneSwitch" role="group" aria-label="切换演示场景">
            {scenes.map((item) => (
              <button
                key={item.id}
                type="button"
                className="sceneButton"
                aria-pressed={scene === item.id}
                onClick={() => setScene(item.id)}
              >
                {item.label}
              </button>
            ))}
          </div>
          <button
            type="button"
            className="compareButton"
            aria-pressed={showOriginal}
            onClick={() => setShowOriginal((value) => !value)}
          >
            <span className="compareDot" aria-hidden="true" />
            {showOriginal ? "隐藏原文" : "对照原文"}
          </button>
        </div>

        <div className="demoPrivacy">
          <LockIcon />
          <span>{privacyNote}</span>
        </div>
      </div>
    </div>
  );
}
