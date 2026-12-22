import React, { useEffect, useRef, useState } from "react";
import { useApp } from "./AppContext.jsx";

/** App ka chhota, bina aawaz ka video. Harkat kam pasand karne walon ke liye apne-aap nahi chalta; button se roko / chalao. */
export default function AppVideo({ src, poster, label, width, height, className = "" }) {
  const { t } = useApp();
  const ref = useRef(null);
  const [playing, setPlaying] = useState(false);

  useEffect(() => {
    const v = ref.current;
    if (!v || window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    v.muted = true;   // React `muted` attribute nahi likhta; iske bina kuch browser apne-aap nahi chalate
    v.play().catch(() => { /* browser ne roka: poster dikhta rahe */ });
  }, [src]);

  function toggle() {
    const v = ref.current;
    if (v.paused) v.play().catch(() => {}); else v.pause();
  }

  return (
    <div className={"app-video " + className}>
      <video ref={ref} src={src} poster={poster} width={width} height={height} aria-label={label} muted loop playsInline preload="metadata"
        onPlay={() => setPlaying(true)} onPause={() => setPlaying(false)} />
      <button type="button" className="app-video-btn" onClick={toggle} aria-label={playing ? t.pauseVideo : t.playVideo}>
        <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
          {playing ? <path d="M7 5h4v14H7zM13 5h4v14h-4z" /> : <path d="M8 5l11 7-11 7z" />}
        </svg>
      </button>
    </div>
  );
}
