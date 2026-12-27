"use client";

import { useState } from "react";

const tokens = [
  { text: "Welcome", type: "translate" },
  { text: "Steve_42", type: "player" },
  { text: "to", type: "translate" },
  { text: "play.example.cn:25565", type: "locked" },
] as const;

function LockIcon() {
  return (
    <svg viewBox="0 0 16 16" width="14" height="14" aria-hidden="true" focusable="false">
      <rect x="3.2" y="7" width="9.6" height="7" rx="2" fill="currentColor" />
      <path d="M5.2 7V5.2a2.8 2.8 0 0 1 5.6 0V7" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" />
    </svg>
  );
}

function ArrowIcon() {
  return (
    <svg viewBox="0 0 20 20" width="16" height="16" aria-hidden="true" focusable="false">
      <path d="M10 3v13M5 11l5 5 5-5" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export function PrivacyPipeline({ privacyNote }: { privacyNote: string }) {
  const [allowPlayerName, setAllowPlayerName] = useState(false);
  const modelTokens = tokens.filter(
    (token) => token.type === "translate" || (token.type === "player" && allowPlayerName),
  );

  return (
    <div className="privacyCard" role="group" aria-label="本地隐私处理流程演示">
      <div className="privacyCardTop">
        <span className="windowLabel">LOCAL TOKENIZER · 本地拆分</span>
        <span className="privacyState"><i aria-hidden="true" />不上传原文</span>
      </div>

      <div className="privacyInput">
        <span className="fieldLabel">输入 · 服务器聊天</span>
        <p className="privacySentence">
          {tokens.map((token) => {
            const isProtected =
              token.type === "locked" || (token.type === "player" && !allowPlayerName);
            return (
              <span
                className={`inlineToken ${isProtected ? "isProtected" : "isTranslatable"}`}
                key={token.text}
              >
                {isProtected ? <LockIcon /> : null}
                {token.text}
              </span>
            );
          })}
          <span className="inlinePunctuation">!</span>
        </p>
      </div>

      <div className="privacyFlow">
        <div className="privacyArrow">
          <span>本地拆分与识别</span>
          <ArrowIcon />
        </div>
        <div className="tokenBoard" aria-label="拆分后的片段">
          {tokens.map((token) => {
            const isProtected =
              token.type === "locked" || (token.type === "player" && !allowPlayerName);
            return (
              <span
                className={`tokenChip ${isProtected ? "isProtected" : "isTranslatable"}`}
                key={token.text}
              >
                {isProtected ? <LockIcon /> : <span className="tokenDot" aria-hidden="true" />}
                {token.text}
              </span>
            );
          })}
        </div>
      </div>

      <div className="modelInput">
        <div className="modelInputHeader">
          <span>仅这些片段进入模型</span>
          <b aria-live="polite">{modelTokens.length} / {tokens.length}</b>
        </div>
        <div className="modelChips">
          {modelTokens.map((token) => (
            <span className="modelChip" key={token.text}>{token.text}</span>
          ))}
        </div>
        <p className="modelNote">
          {allowPlayerName
            ? "已开启玩家名翻译：玩家名会进入离线模型或你自行配置的 API。"
            : "玩家名默认留在本地；服务器域名、IP 与端口始终原样保护。"}
        </p>
      </div>

      <div className="privacyArrow privacyArrowOutput">
        <span>只返回翻译后的自然语言片段</span>
        <ArrowIcon />
      </div>

      <div className="privacyOutput">
        <span className="fieldLabel">输出 · 游戏内显示</span>
        <p className="privacyOutputText">
          欢迎{" "}
          <span className={allowPlayerName ? "outputName isUnlocked" : "outputName"}>
            Steve_42
          </span>{" "}
          来到 play.example.cn:25565！
        </p>
      </div>

      <div className="privacyFooter">
        <button
          type="button"
          role="switch"
          aria-checked={allowPlayerName}
          className={`privacySwitch${allowPlayerName ? " isOn" : ""}`}
          onClick={() => setAllowPlayerName((value) => !value)}
        >
          <span className="switchTrack" aria-hidden="true">
            <span className="switchThumb" />
          </span>
          <span className="switchText">
            <strong>允许翻译玩家名</strong>
            <small>{allowPlayerName ? "已开启 · 玩家名会进入模型" : "默认关闭 · 玩家名留在本地"}</small>
          </span>
        </button>
        <span className="privacyChip"><LockIcon />{privacyNote}</span>
      </div>
    </div>
  );
}
