export function FeatureVisual({ index }: { index: number }) {
  if (index === 0) {
    return (
      <div className="featureVisual interfaceVisual" aria-hidden="true">
        <div className="interfaceTabs">
          <span className="isActive">聊天</span>
          <span>记分板</span>
          <span>标题</span>
          <span>物品</span>
          <span>容器</span>
          <span>模组 UI</span>
        </div>
        <div className="interfacePreview">
          <div className="previewSource">
            <small>EN</small>
            <span>Quest complete! You received a reward.</span>
          </div>
          <div className="previewArrow">→</div>
          <div className="previewResult">
            <small>中</small>
            <span>任务完成！你获得了奖励。</span>
          </div>
        </div>
      </div>
    );
  }

  if (index === 1) {
    return (
      <div className="featureVisual offlineVisual" aria-hidden="true">
        <div className="offlineRings">
          <span className="ring ringOne" />
          <span className="ring ringTwo" />
          <div className="offlineCore">
            <svg viewBox="0 0 32 32" width="28" height="28" focusable="false">
              <rect x="8" y="8" width="16" height="16" rx="4" fill="none" stroke="currentColor" strokeWidth="2.4" />
              <rect x="12.5" y="12.5" width="7" height="7" rx="1.5" fill="currentColor" />
              <path d="M12 4V8M20 4V8M12 24V28M20 24V28M4 12H8M4 20H8M24 12H28M24 20H28" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" />
            </svg>
            <strong>LOCAL</strong>
            <small>本地推理</small>
          </div>
        </div>
        <div className="offlineTags">
          <span>模型在本机</span>
          <span>断网可用</span>
          <span>可选 API</span>
        </div>
      </div>
    );
  }

  if (index === 2) {
    return (
      <div className="featureVisual privacyMiniVisual" aria-hidden="true">
        <div className="miniShield">
          <svg viewBox="0 0 48 48" width="44" height="44" focusable="false">
            <path d="M24 5 39 11V23C39 33 32 40 24 43 16 40 9 33 9 23V11L24 5Z" fill="currentColor" opacity="0.16" />
            <path d="M24 5 39 11V23C39 33 32 40 24 43 16 40 9 33 9 23V11L24 5Z" fill="none" stroke="currentColor" strokeWidth="2.5" />
            <path d="M17 24.5 22 29.5 32 18.5" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
        </div>
        <div className="miniTokens">
          <span className="miniToken isSent">Welcome</span>
          <span className="miniToken isLocked">Steve_42 🔒</span>
          <span className="miniToken isSent">to</span>
          <span className="miniToken isLocked">play.example.cn:25565 🔒</span>
        </div>
        <span className="miniVisualCaption">只把必要的片段送入模型</span>
      </div>
    );
  }

  return (
    <div className="featureVisual asyncVisual" aria-hidden="true">
      <div className="asyncRow">
        <span>渲染线程</span>
        <div className="asyncTrack"><i className="asyncFill asyncFillShort" /></div>
        <b>0 阻塞</b>
      </div>
      <div className="asyncRow">
        <span>翻译队列</span>
        <div className="asyncTrack"><i className="asyncFill asyncFillMoving" /></div>
        <b>异步</b>
      </div>
      <div className="asyncRow">
        <span>本地缓存</span>
        <div className="asyncTrack"><i className="asyncFill asyncFillFull" /></div>
        <b>命中</b>
      </div>
      <div className="asyncBadges">
        <span>超时回退原文</span>
        <span>发送翻译可单独开启</span>
      </div>
    </div>
  );
}
