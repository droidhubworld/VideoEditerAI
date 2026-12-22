import React, { useEffect, useMemo, useState } from "react";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { useApp } from "../components/AppContext.jsx";
import {
  V30_TIMELINE,
  WIREFRAME_IMAGE_DIR,
  WIREFRAME_IMAGE_URL_BASE,
  WIREFRAMES_DATA,
} from "../i18n/wireframes.js";
import MobileWireframes from "../components/MobileWireframes.jsx";
import { MOBILE_TOTAL_VERIFIED_FILES } from "../i18n/mobileWireframes.js";

import opticsBackdropImg from "../assets/images/bg_optics_macro.webp";

function CopyPathButton({ text, copyLabel, copiedLabel }) {
  const [copied, setCopied] = useState(false);
  const onCopy = () => {
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).then(() => {
        setCopied(true);
        window.setTimeout(() => setCopied(false), 1600);
      }).catch(() => {});
    }
  };
  return (
    <button type="button" className="btn btn-subtle btn-sm wf-copy-btn" onClick={onCopy}>
      {copied ? copiedLabel : copyLabel}
    </button>
  );
}

/** Crisp Matte-Charcoal architectural blueprint schematic for all 18 tutorial screens (#01–#62). */
function BlueprintPreview({ item }) {
  const layout = item.layout;

  return (
    <div className="wf-blueprint" aria-label={`${item.title} wireframe schematic`}>
      <div className="wf-bp-top">
        <span className="mono">JugnuClip Desktop Pro · #{item.id}</span>
        <span className={"wf-bp-status " + item.status}>
          {item.status === "done" ? "SAVED" : "PENDING"}
        </span>
      </div>

      {layout === "blank" && (
        <div className="wf-bp-blank">
          <div className="wf-bp-blank-center">
            <span className="wf-bp-plus">+</span>
            <strong>New Project Canvas</strong>
            <span className="muted mono" style={{ fontSize: 11 }}>Drop raw footage · 9:16 / 16:9 / 1:1 / 4K</span>
            <div className="wf-bp-chips" style={{ justifyContent: "center" }}>
              <b>Create Sequence</b><span>Open Project</span>
            </div>
          </div>
          <div className="wf-bp-recent-row">
            <div className="wf-bp-bar" /><div className="wf-bp-bar" /><div className="wf-bp-bar short" />
          </div>
        </div>
      )}

      {layout === "hub" && (
        <div className="wf-bp-grid-3">
          <div className="wf-bp-box">
            <span className="wf-bp-label">Media Bins</span>
            <div className="wf-bp-chips"><b>Footage</b><span>Audio</span><span>LUTs</span></div>
            <div className="wf-bp-bar short" style={{ marginTop: 8 }} />
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">Assets · Search &amp; Filter</span>
            <div className="wf-bp-thumb-grid">
              <i /><i /><i /><i />
            </div>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">Clip Spec</span>
            <div className="wf-bp-text mono">3840×2160<br />60 fps · Rec.709<br />Proxy: Ready</div>
          </div>
        </div>
      )}

      {layout === "coretimeline" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-grid-2" style={{ minHeight: 92 }}>
            <div className="wf-bp-viewer"><span className="wf-bp-corner">Program Monitor</span></div>
            <div className="wf-bp-box">
              <span className="wf-bp-label">Transport · J / K / L</span>
              <div className="wf-bp-chips"><span>Prev</span><b>Play</b><span>Split</span><span>Next</span></div>
            </div>
          </div>
          <div className="wf-bp-lane"><span>V1</span><div className="wf-bp-timeline"><i style={{ width: "34%" }} /><i style={{ width: "42%" }} className="cyan" /><i style={{ width: "20%" }} /></div></div>
          <div className="wf-bp-lane"><span>A1</span><div className="wf-bp-wave vo" /></div>
        </div>
      )}

      {layout === "caption" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-viewer center-crop">
            <div className="wf-bp-crop-box">
              <span>9:16 Safe Zone<br /><strong style={{ color: "#fff", display: "block", marginTop: 6 }}>नमस्ते / Hello</strong></span>
            </div>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">AI Auto-Caption</span>
            <div className="wf-bp-chips"><b>Hindi</b><span>English</span><span>Hinglish</span></div>
            <div className="wf-bp-text" style={{ marginTop: 6 }}>
              <span>00:01</span> Welcome to JugnuClip studio.
            </div>
            <div className="wf-bp-btn">Generate Subtitles</div>
          </div>
        </div>
      )}

      {layout === "inspector" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-viewer"><span className="wf-bp-corner">Selected Clip Preview</span></div>
          <div className="wf-bp-box">
            <div className="wf-bp-chips"><b>Transform</b><span>Color</span><span>Effects</span><span>Speed</span></div>
            <span className="wf-bp-label" style={{ marginTop: 8 }}>Scale · 108%</span>
            <div className="wf-bp-meter"><i style={{ width: "62%" }} /></div>
            <span className="wf-bp-label">Opacity · 100%</span>
            <div className="wf-bp-meter"><i style={{ width: "100%" }} /></div>
          </div>
        </div>
      )}

      {layout === "keyframe" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-curve-box">
            <svg viewBox="0 0 320 92" preserveAspectRatio="none" className="wf-bp-svg" aria-hidden="true">
              <line x1="0" y1="46" x2="320" y2="46" stroke="#2c2c38" strokeDasharray="4 4" />
              <path d="M 14 78 C 90 78, 130 14, 306 14" fill="none" stroke="#00E5FF" strokeWidth="2.5" />
              <circle cx="14" cy="78" r="5" fill="#FFD60A" />
              <circle cx="306" cy="14" r="5" fill="#FFD60A" />
              <line x1="14" y1="78" x2="90" y2="78" stroke="#FFD60A" strokeWidth="1.2" />
              <line x1="306" y1="14" x2="130" y2="14" stroke="#FFD60A" strokeWidth="1.2" />
            </svg>
          </div>
          <div className="wf-bp-chips"><span>Linear</span><b>Ease In-Out</b><span>Bezier</span><span>Auto Reframe Link</span></div>
        </div>
      )}

      {layout === "mixer" && (
        <div className="wf-bp-box">
          <span className="wf-bp-label">Audio Mixer (-14 LUFS)</span>
          <div className="wf-bp-faders">
            <div><i style={{ height: "78%" }} /><span>VO</span></div>
            <div><i style={{ height: "54%" }} className="cyan" /><span>BGM</span></div>
            <div><i style={{ height: "42%" }} /><span>SFX</span></div>
            <div><i style={{ height: "86%" }} /><span>MST</span></div>
          </div>
        </div>
      )}

      {layout === "contextmenu" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-timeline-box">
            <div className="wf-bp-timeline">
              <i style={{ width: "36%" }} /><i style={{ width: "44%" }} className="cyan" /><i style={{ width: "18%" }} />
            </div>
            <span className="wf-bp-corner">Right-Click Selected Clip</span>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">Context Menu</span>
            <div className="wf-bp-qrow"><span>Cut / Split</span><span className="mono">⌘B</span></div>
            <div className="wf-bp-qrow"><span>Unlink Audio</span><span className="mono">⌘U</span></div>
            <div className="wf-bp-qrow"><b style={{ color: "var(--accent)" }}>Nest Sequence</b><span className="mono">⌥G</span></div>
            <div className="wf-bp-qrow"><span>Replace Media</span><span className="mono">⌘R</span></div>
          </div>
        </div>
      )}

      {layout === "errorpopup" && (
        <div className="wf-bp-blank-center" style={{ borderColor: "var(--accent)" }}>
          <span className="wf-bp-label" style={{ color: "var(--accent)" }}>Warning · Offline Media Detected</span>
          <div className="wf-bp-text">Clip <span className="mono">BROLL_04.mov</span> was moved or Sync-Lock drifted.</div>
          <div className="wf-bp-chips" style={{ justifyContent: "center" }}>
            <b>Relink Media</b><span>Undo Safely</span><span>Ignore</span>
          </div>
        </div>
      )}

      {layout === "proxyrender" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-qrow"><span>Proxy Generation · 4K → 720p</span><b className="mono">86%</b></div>
          <div className="wf-bp-meter"><i style={{ width: "86%" }} /></div>
          <div className="wf-bp-qrow"><span>GPU Timeline Cache</span><span className="mono" style={{ color: "var(--cyan)" }}>Healthy · Non-Blocking</span></div>
        </div>
      )}

      {layout === "panelpolish" && (
        <div className="wf-bp-grid-3">
          <div className="wf-bp-box"><span className="wf-bp-label">Dock (Resizable)</span><div className="wf-bp-bar" /><div className="wf-bp-bar short" /></div>
          <div className="wf-bp-viewer" style={{ borderColor: "var(--cyan)" }}><span className="wf-bp-corner">↔ Drag Split Rail</span></div>
          <div className="wf-bp-box" style={{ borderStyle: "dashed", borderColor: "var(--accent)" }}><span className="wf-bp-label">↗ Undock Panel</span><div className="wf-bp-bar short" /></div>
        </div>
      )}

      {layout === "scopes" && (
        <div className="wf-bp-grid-3">
          <div className="wf-bp-box">
            <span className="wf-bp-label">LUTs / Presets</span>
            <div className="wf-bp-bar" /><div className="wf-bp-bar short" /><div className="wf-bp-bar" /><div className="wf-bp-bar short" />
          </div>
          <div className="wf-bp-viewer split">
            <div className="wf-bp-wipe-line" />
            <span className="wf-bp-corner">Split Wipe</span>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">RGB Parade · 0–100 IRE</span>
            <div className="wf-bp-scopes">
              <i className="s-r" /><i className="s-g" /><i className="s-b" />
            </div>
            <div className="wf-bp-wheels"><em /><em /><em /></div>
          </div>
        </div>
      )}

      {layout === "reframe" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-viewer center-crop">
            <div className="wf-bp-crop-box"><span>9:16 Safe Zone</span></div>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">AI Subject Detect</span>
            <div className="wf-bp-chips"><b>9:16</b><span>1:1</span><span>4:5</span><span>21:9</span></div>
            <span className="wf-bp-label" style={{ marginTop: 10 }}>Smoothing</span>
            <div className="wf-bp-chips"><span>Slow</span><b>Medium</b><span>Fast</span><span>Lock</span></div>
          </div>
        </div>
      )}

      {layout === "tracking" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-viewer">
            <div className="wf-bp-track-node">
              <span className="wf-bp-tag">Tracker 1</span>
            </div>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">Attach Layer</span>
            <div className="wf-bp-bar" /><div className="wf-bp-bar short" />
            <span className="wf-bp-label" style={{ marginTop: 10 }}>Offset X/Y &amp; Smooth</span>
            <div className="wf-bp-meter"><i style={{ width: "68%" }} /></div>
          </div>
        </div>
      )}

      {layout === "transcript" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-box">
            <span className="wf-bp-label">Word-Level Transcript</span>
            <div className="wf-bp-text">
              <span>00:04</span> Welcome <del>um</del> to the temple <del>uh</del> walk <del>actually</del> today.
            </div>
            <div className="wf-bp-btn">Ripple Delete Fillers</div>
          </div>
          <div className="wf-bp-viewer">
            <span className="wf-bp-corner">Sync-Lock Active</span>
          </div>
        </div>
      )}

      {layout === "scenecut" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-row">
            <span className="wf-bp-label">Sensitivity: 68%</span>
            <div className="wf-bp-meter" style={{ flex: 1 }}><i style={{ width: "68%" }} /></div>
          </div>
          <div className="wf-bp-cuts">
            <span /><span className="cut" /><span /><span className="cut" /><span /><span className="ignore" /><span />
          </div>
          <div className="wf-bp-chips"><b>Split Timeline</b><span>Create Sub-clips</span><span>Add Markers</span></div>
        </div>
      )}

      {layout === "multicam" && (
        <div className="wf-bp-quad">
          <div className="active">CAM 1</div>
          <div>CAM 2</div>
          <div>CAM 3</div>
          <div>CAM 4</div>
        </div>
      )}

      {layout === "ducking" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-lane"><span>VO</span><div className="wf-bp-wave vo" /></div>
          <div className="wf-bp-lane"><span>BGM</span><div className="wf-bp-duck-line" /></div>
          <div className="wf-bp-lane"><span>SFX</span><div className="wf-bp-wave sfx" /></div>
          <div className="wf-bp-meta-row mono">
            <span>Duck -12 dB</span><span>Attack 150ms</span><span>Hold 800ms</span><span>Release 600ms</span>
          </div>
        </div>
      )}

      {layout === "nested" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-tabs">
            <span>Main_Sequence_Vlog</span>
            <b className="active">Food_Stall_Montage</b>
          </div>
          <div className="wf-bp-crumb mono">Main_Sequence_Vlog &gt; Food_Stall_Montage</div>
          <div className="wf-bp-timeline">
            <i style={{ width: "30%" }} /><i style={{ width: "42%" }} className="cyan" /><i style={{ width: "22%" }} />
          </div>
        </div>
      )}

      {layout === "markers" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-timeline-box">
            <div className="wf-bp-pins"><b /><em /><b /><span /></div>
            <div className="wf-bp-timeline">
              <i style={{ width: "48%" }} /><i style={{ width: "46%" }} className="cyan" />
            </div>
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">YouTube Chapters (.txt)</span>
            <div className="wf-bp-text mono">00:00 Intro<br />00:18 Temple View<br />00:42 Closing</div>
          </div>
        </div>
      )}

      {layout === "queue" && (
        <div className="wf-bp-stack">
          <div className="wf-bp-qrow"><span>YouTube 4K MP4</span><b className="mono">74% · 62 fps</b></div>
          <div className="wf-bp-meter"><i style={{ width: "74%" }} /></div>
          <div className="wf-bp-qrow"><span>9:16 Shorts</span><span className="mono">Queued</span></div>
          <div className="wf-bp-qrow"><span>Apple ProRes 422 HQ</span><span className="mono">Queued</span></div>
          <div className="wf-bp-qrow"><span>Audio Only MP3</span><span className="mono">Done</span></div>
        </div>
      )}

      {layout === "xml" && (
        <div className="wf-bp-grid-2">
          <div className="wf-bp-box">
            <span className="wf-bp-label">Package Bundle</span>
            <div className="wf-bp-bar" /><div className="wf-bp-bar short" /><div className="wf-bp-bar" />
          </div>
          <div className="wf-bp-box">
            <span className="wf-bp-label">XML / FCPXML</span>
            <div className="wf-bp-text mono">&lt;fcpxml&gt;<br />&nbsp; &lt;resources /&gt;<br />&nbsp; &lt;sequence /&gt;<br />&lt;/fcpxml&gt;</div>
          </div>
        </div>
      )}

      <div className="wf-bp-playhead" aria-hidden="true" />
    </div>
  );
}

/** Auto-loads real wireframe PNG from wireframe-assets/wireframe-images/ and falls back cleanly to BlueprintPreview. */
function WireframeVisual({ item, data, onZoom }) {
  const [imgState, setImgState] = useState("checking"); // checking | loaded | missing
  const [mode, setMode] = useState("auto"); // auto | blueprint
  const imgUrl = `${WIREFRAME_IMAGE_URL_BASE}/${item.imageFile}`;
  const filePath = `${WIREFRAME_IMAGE_DIR}/${item.imageFile}`;
  const showImage = imgState === "loaded" && mode !== "blueprint";

  return (
    <div className="wf-visual-wrap">
      {/* Hidden preloader img that promotes to visible once found in wireframe-assets/wireframe-images/ */}
      <img
        src={imgUrl}
        alt={item.title}
        className={showImage ? "wf-real-img" : "wf-preload-hidden"}
        onLoad={() => setImgState("loaded")}
        onError={() => setImgState("missing")}
        onClick={showImage ? () => onZoom({ src: imgUrl, title: item.title, path: filePath }) : undefined}
      />

      {!showImage && <BlueprintPreview item={item} />}

      {showImage && (
        <button
          type="button"
          className="wf-zoom-trigger mono"
          onClick={() => onZoom({ src: imgUrl, title: item.title, path: filePath })}
        >
          {data.zoomHint}
        </button>
      )}

      <div className="wf-path-bar">
        <div className="wf-path-info">
          <span className={"wf-dot " + (imgState === "loaded" ? "ok" : "wait")} aria-hidden="true" />
          <span className="muted" style={{ fontSize: 12 }}>
            {imgState === "loaded" ? data.loadedFile : data.awaitingFile}
          </span>
          <code className="mono wf-path-code">{filePath}</code>
        </div>
        <div className="wf-path-actions">
          {imgState === "loaded" && (
            <div className="seg seg-xs" role="tablist" aria-label="View mode">
              <button
                type="button"
                role="tab"
                aria-selected={mode !== "blueprint"}
                className={mode !== "blueprint" ? "active" : ""}
                onClick={() => setMode("auto")}
              >
                {data.viewImage}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={mode === "blueprint"}
                className={mode === "blueprint" ? "active" : ""}
                onClick={() => setMode("blueprint")}
              >
                {data.viewBlueprint}
              </button>
            </div>
          )}
          <CopyPathButton text={filePath} copyLabel={data.copyBtn} copiedLabel={data.copiedBtn} />
        </div>
      </div>
    </div>
  );
}

/** Admin: wireframe spec. Pehle admin login ki jaanch, uske baad hi page banta hai. */
export default function AdminWireframes() {
  const { t } = useApp();
  const { navigate } = useRouter();
  const [state, setState] = useState("checking"); // checking | ok | network
  useEffect(() => {
    adminApi.me().then(() => setState("ok")).catch((e) => { if (e.status === 401) navigate("/admin/login"); else setState("network"); });
  }, [navigate]);
  if (state === "ok") return <Wireframes />;
  return (
    <main className="auth-page">
      {state === "network" ? <div className="alert" role="alert">{t.errors.network}</div> : <p className="muted">{t.loading}</p>}
    </main>
  );
}

function Wireframes() {
  const { lang } = useApp();
  const data = WIREFRAMES_DATA[lang];
  const [platform, setPlatform] = useState(() => {
    const params = new URLSearchParams(window.location.search);
    return params.get("platform") === "mobile" ? "mobile" : "desktop";
  });
  const [filter, setFilter] = useState("all");
  const [selectedId, setSelectedId] = useState(() => {
    const params = new URLSearchParams(window.location.search);
    return params.get("step") || "01";
  });
  const [showGuideTable, setShowGuideTable] = useState(false);
  const [showTimeline, setShowTimeline] = useState(false);
  const [zoomed, setZoomed] = useState(null);

  const switchPlatform = (next) => {
    setPlatform(next);
    const url = next === "mobile" ? "/admin/wireframes?platform=mobile" : "/admin/wireframes";
    window.history.replaceState({}, "", url);
  };

  useEffect(() => {
    document.title =
      platform === "mobile"
        ? "Mobile Wireframes (Android) · JugnuClip"
        : "Wireframes Tutorial V30 · JugnuClip";
  }, [platform]);

  useEffect(() => {
    if (!zoomed) return;
    const onKey = (e) => {
      if (e.key === "Escape") setZoomed(null);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [zoomed]);

  const itemMap = useMemo(() => {
    const map = {};
    data.items.forEach((it) => { map[it.id] = it; });
    return map;
  }, [data.items]);

  const chapterMap = useMemo(() => {
    const map = {};
    data.chapters.forEach((c) => { map[c.id] = c; });
    return map;
  }, [data.chapters]);

  const filtered = useMemo(() => {
    if (filter === "all") return data.items;
    return data.items.filter((x) => x.level === filter);
  }, [data.items, filter]);

  const active = useMemo(() => {
    return itemMap[selectedId] || filtered[0] || data.items[0];
  }, [itemMap, selectedId, filtered, data.items]);

  const activeIndex = data.items.findIndex((it) => it.id === active.id);
  const prevItem = activeIndex > 0 ? data.items[activeIndex - 1] : null;
  const nextItem = activeIndex < data.items.length - 1 ? data.items[activeIndex + 1] : null;
  const progressPct = Math.round(((activeIndex + 1) / data.items.length) * 100);
  const activeChapter = chapterMap[active.chapter];

  const selectStep = (id, keepFilter = false) => {
    setSelectedId(id);
    if (!keepFilter && filter !== "all") {
      const target = itemMap[id];
      if (target && target.level !== filter) setFilter("all");
    }
    const nextUrl = `/admin/wireframes?step=${encodeURIComponent(id)}`;
    window.history.replaceState({}, "", nextUrl);
  };

  // Group filtered items by chapter for the curriculum sidebar
  const groupedChapters = useMemo(() => {
    return data.chapters
      .map((ch) => ({
        ...ch,
        lessons: filtered.filter((it) => it.chapter === ch.id),
      }))
      .filter((g) => g.lessons.length > 0);
  }, [data.chapters, filtered]);

  return (
    <main className="page-enter">
      {/* Full-Bleed Page Hero */}
      <section className="page-hero compact">
        <div className="cinema-bg" aria-hidden="true">
          <img src={opticsBackdropImg} alt="" className="cinema-bg-img drift-hero" />
          <div className="cinema-scrim optics-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">{data.kicker}</div>
          <h1>{data.title}</h1>
          <p className="lead cinema-lead">{data.sub}</p>
          <div className="mwf-platform-switch" role="tablist" aria-label="Wireframe platform">
            <button
              type="button"
              role="tab"
              aria-selected={platform === "desktop"}
              className={platform === "desktop" ? "active" : ""}
              onClick={() => switchPlatform("desktop")}
            >
              <span>Desktop Pro</span>
              <small className="mono">V30 · 23 Steps</small>
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={platform === "mobile"}
              className={platform === "mobile" ? "active" : ""}
              onClick={() => switchPlatform("mobile")}
            >
              <span>Mobile App (Android)</span>
              <small className="mono">8 Specs · {MOBILE_TOTAL_VERIFIED_FILES} PNGs</small>
            </button>
          </div>
          <p className="mono muted" style={{ fontSize: 12.5, marginTop: 14 }}>
            {platform === "mobile"
              ? (lang === "hi"
                  ? "9 मोबाइल स्पेसिफिकेशन PDFs · Overlay V3 (V2 से नया) · Sound PDF पेंडिंग"
                  : "9 Mobile Spec PDFs · Overlay V3 supersedes V2 · Sound menu PDF pending")
              : data.updated}
          </p>
        </div>
      </section>

      {/* Progress & Asset Stats Strip */}
      <section className="specs-band">
        <div className="container">
          <div className="specs-strip">
            {(platform === "mobile"
              ? [
                  { value: "9 PDFs", label: lang === "hi" ? "पढ़े गए मोबाइल डॉक्स" : "Mobile Specs Read" },
                  { value: `${MOBILE_TOTAL_VERIFIED_FILES}`, label: lang === "hi" ? "वेरिफ़ाइड PNG नाम" : "Verified PNG Filenames" },
                  { value: "42 + 43", label: lang === "hi" ? "Final UI + वायरफ़्रेम" : "Final UI + Wireframes" },
                  { value: "V3 / V2", label: lang === "hi" ? "Overlay V3 · Empty V2" : "Overlay V3 · Empty V2" },
                ]
              : data.stats
            ).map((st) => (
              <div className="spec-cell" key={st.label}>
                <div className="spec-val" style={{ color: "var(--accent)" }}>{st.value}</div>
                <div className="spec-label">{st.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {platform === "mobile" ? (
        <MobileWireframes lang={lang} onZoom={setZoomed} />
      ) : (
        <>
      {/* Dedicated Image Folder Setup Band */}
      <section className="wf-folder-band">
        <div className="container">
          <div className="wf-folder-card">
            <div className="wf-folder-copy">
              <div className="section-kicker" style={{ color: "var(--cyan)", marginBottom: 4 }}>{data.folderBadge}</div>
              <h2>{data.folderTitle}</h2>
              <p className="muted">{data.folderDesc}</p>
            </div>
            <div className="wf-folder-right">
              <div className="wf-folder-box">
                <code className="mono">{WIREFRAME_IMAGE_DIR}/</code>
                <CopyPathButton text={`${WIREFRAME_IMAGE_DIR}/`} copyLabel={data.copyBtn} copiedLabel={data.copiedBtn} />
              </div>
              <button
                type="button"
                className="link-quiet wf-table-toggle"
                onClick={() => setShowGuideTable((v) => !v)}
              >
                {showGuideTable ? data.guideToggleHide : data.guideToggleShow}
              </button>
            </div>
          </div>

          {showGuideTable && (
            <div className="wf-guide-table-wrap panel-in">
              <div className="wf-guide-head">
                <h3>{data.guideTitle}</h3>
                <p className="muted">{data.guideSub}</p>
              </div>
              <div className="table-wrap">
                <table className="users wf-dir-table">
                  <thead>
                    <tr>
                      <th>{data.guideCols.step}</th>
                      <th>{data.guideCols.chapter}</th>
                      <th>{data.guideCols.title}</th>
                      <th>{data.guideCols.file}</th>
                      <th>{data.guideCols.status}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.items.map((it) => (
                      <tr key={it.id} className={active.id === it.id ? "elog-row sel" : ""}>
                        <td data-label={data.guideCols.step}>
                          <button type="button" className="wf-link-btn mono" onClick={() => selectStep(it.id)}>
                            #{it.id}
                          </button>
                        </td>
                        <td data-label={data.guideCols.chapter} className="muted">
                          {chapterMap[it.chapter]?.num}. {chapterMap[it.chapter]?.title}
                        </td>
                        <td data-label={data.guideCols.title}>
                          <button type="button" className="wf-link-btn" onClick={() => selectStep(it.id)}>
                            {it.title}
                          </button>
                        </td>
                        <td data-label={data.guideCols.file}>
                          <code className="mono wf-dir-file">{it.imageFile}</code>
                        </td>
                        <td data-label={data.guideCols.status}>
                          <span className={"wf-item-status " + it.status}>
                            {it.status === "done" ? data.statusDone : data.statusPending}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      </section>

      {/* Modern Software Tutorial Workspace (Curriculum Sidebar + Lesson Stage) */}
      <section className="section">
        <div className="container">
          <div className="wf-toolbar">
            <div className="wf-progress-wrap">
              <div className="mono wf-progress-label">
                {data.progressLabel} {activeIndex + 1} {data.ofLabel} {data.items.length} · {progressPct}%
              </div>
              <div className="wf-progress-track" aria-hidden="true">
                <i style={{ width: `${progressPct}%` }} />
              </div>
            </div>

            <div className="seg seg-wrap" role="tablist" aria-label="Filter tutorial chapters">
              {data.filters.map((f) => (
                <button
                  key={f.id}
                  type="button"
                  role="tab"
                  aria-selected={filter === f.id}
                  className={filter === f.id ? "active" : ""}
                  onClick={() => setFilter(f.id)}
                >
                  {f.label}
                </button>
              ))}
            </div>
          </div>

          <div className="wf-tutorial-grid">
            {/* Left Sticky Curriculum Sidebar */}
            <aside className="wf-sidebar" aria-label={data.curriculumLabel}>
              {groupedChapters.map((group) => (
                <div className="wf-chapter-group" key={group.id}>
                  <div className="wf-chapter-head">
                    <span className="mono">{group.num}</span>
                    <div>
                      <strong>{group.title}</strong>
                      <small>{group.meta}</small>
                    </div>
                  </div>
                  <div className="wf-chapter-list" role="listbox" aria-label={group.title}>
                    {group.lessons.map((item) => (
                      <button
                        key={item.id}
                        type="button"
                        role="option"
                        aria-selected={active.id === item.id}
                        className={"wf-nav-item" + (active.id === item.id ? " active" : "")}
                        onClick={() => selectStep(item.id, true)}
                      >
                        <span className="wf-nav-num mono">#{item.id}</span>
                        <span className="wf-nav-title">{item.title}</span>
                        <span className={"wf-nav-dot " + item.status} aria-hidden="true" />
                      </button>
                    ))}
                  </div>
                </div>
              ))}
            </aside>

            {/* Right Active Tutorial Lesson Stage */}
            <article key={active.id} className="wf-lesson panel-in">
              <header className="wf-lesson-head">
                <div className="wf-breadcrumb mono">
                  <span>{activeChapter?.num}. {activeChapter?.title}</span>
                  <span aria-hidden="true">/</span>
                  <span className="wf-bc-cur">#{active.id} {active.asset}</span>
                </div>
                <div className="wf-lesson-title-row">
                  <h2>{active.title}</h2>
                  <span className={"wf-item-status " + active.status}>
                    {active.status === "done" ? data.statusDone : data.statusPending}
                  </span>
                </div>
                <p className="wf-lesson-sub">{active.subtitle}</p>
                <p className="wf-lesson-summary">{active.summary}</p>
              </header>

              {/* Smart Image Loader (loads /wireframe-images/<file> or renders Dark Pro Blueprint) */}
              <WireframeVisual
                key={active.id}
                item={active}
                data={data}
                onZoom={setZoomed}
              />

              {/* Numbered Working Flow */}
              <div className="wf-flow">
                <h4>{data.flowHeading}</h4>
                <ol>
                  {active.steps.map((st, idx) => (
                    <li key={idx}>
                      <span className="mono">{`0${idx + 1}`}</span>
                      <p>{st}</p>
                    </li>
                  ))}
                </ol>
              </div>

              {/* Linked Related UI Screens */}
              {active.linkedIds?.length > 0 && (
                <div className="wf-linked">
                  <h4>{data.linkedHeading}</h4>
                  <div className="wf-linked-grid">
                    {active.linkedIds.map((lid) => {
                      const target = itemMap[lid];
                      if (!target) return null;
                      return (
                        <button
                          key={lid}
                          type="button"
                          className="wf-linked-card"
                          onClick={() => selectStep(target.id)}
                        >
                          <span className="mono wf-linked-num">#{target.id}</span>
                          <span className="wf-linked-text">
                            <strong>{target.title}</strong>
                            <small>{target.subtitle}</small>
                          </span>
                          <span className="wf-linked-arrow" aria-hidden="true">→</span>
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* Sequential Previous / Next Step Tutorial Footer */}
              <nav className="wf-step-pager" aria-label="Lesson navigation">
                {prevItem ? (
                  <button
                    type="button"
                    className="wf-pager-btn prev"
                    onClick={() => selectStep(prevItem.id)}
                  >
                    <small className="mono">← {data.prevStep}</small>
                    <strong>#{prevItem.id} · {prevItem.title}</strong>
                  </button>
                ) : <div />}

                {nextItem ? (
                  <button
                    type="button"
                    className="wf-pager-btn next"
                    onClick={() => selectStep(nextItem.id)}
                  >
                    <small className="mono">{data.nextStep} →</small>
                    <strong>#{nextItem.id} · {nextItem.title}</strong>
                  </button>
                ) : <div />}
              </nav>
            </article>
          </div>
        </div>
      </section>

      {/* Source Specification Summary (Phase 1 & 2) */}
      <section className="section section-alt">
        <div className="container">
          <div className="section-head">
            <div>
              <div className="section-kicker">{data.kicker}</div>
              <h2 className="section-title">{data.phaseSummaryTitle}</h2>
            </div>
          </div>
          <div className="platform-grid">
            <article className="bento-card">
              <div>
                <div className="bento-num" style={{ marginBottom: 12 }}>Phase 1 · 100% Complete</div>
                <h3>{data.phase1Title}</h3>
                <p>{data.phase1Body}</p>
              </div>
              <div className="bento-foot">41 wireframes (Count Verified · No Individual Filenames in V27)</div>
            </article>
            <article className="bento-card">
              <div>
                <div className="bento-num" style={{ marginBottom: 12 }}>Phase 2 · 100% Complete</div>
                <h3>{data.phase2Title}</h3>
                <ul className="wf-p2-grid">
                  {data.phase2Items.map((it) => <li key={it}>{it}</li>)}
                </ul>
              </div>
              <div className="bento-foot">10 verified filenames · V30 Audit</div>
            </article>
          </div>

          <div style={{ marginTop: 28 }}>
            <button
              type="button"
              className="btn btn-subtle btn-sm"
              onClick={() => setShowTimeline((v) => !v)}
            >
              {showTimeline
                ? (lang === "hi" ? "V30 वर्ज़न टाइमलाइन छुपाएँ" : "Hide V30 Version Timeline")
                : (lang === "hi" ? "V30 वर्ज़न टाइमलाइन देखें (Locked v1.0 – V29)" : "Show V30 Version Timeline (Locked v1.0 – V29)")}
            </button>
          </div>

          {showTimeline && (
            <div className="wf-guide-table-wrap panel-in">
              <div className="wf-guide-head">
                <h3>{lang === "hi" ? "V30 क्रोनोलॉजिकल वर्ज़न टाइमलाइन (29 डॉक्स)" : "V30 Chronological Version Timeline (29 Docs)"}</h3>
                <p className="muted">
                  {lang === "hi"
                    ? "यह मैपिंग समय-आधारित (chronological) है। V8 (6:32 PM बैच) की 10 में से 8 बीच की IDs V30 PDF में संक्षिप्त (...) हैं।"
                    : "Mapping is time-based (chronological). Note: 8 middle IDs of the 10-file V8 (6:32 PM) batch are truncated (...) in the V30 PDF."}
                </p>
              </div>
              <div className="table-wrap">
                <table className="users wf-dir-table">
                  <thead>
                    <tr>
                      <th>Version</th>
                      <th>Time</th>
                      <th>{lang === "hi" ? "मैचिंग इमेज IDs / स्थिति" : "Matching Image IDs / Milestone"}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {V30_TIMELINE.map((row) => (
                      <tr key={row.ver}>
                        <td data-label="Version" className="mono" style={{ color: "var(--accent)", whiteSpace: "nowrap" }}>{row.ver}</td>
                        <td data-label="Time" className="mono muted" style={{ whiteSpace: "nowrap" }}>{row.time}</td>
                        <td data-label="Matching" className="mono wf-dir-file">{row.window}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      </section>
        </>
      )}

      {/* Lightbox Modal for Real Uploaded Wireframe PNGs */}
      {zoomed && (
        <div className="wf-lightbox" role="dialog" aria-modal="true" aria-label={zoomed.title} onClick={() => setZoomed(null)}>
          <div className="wf-lightbox-in" onClick={(e) => e.stopPropagation()}>
            <div className="wf-lightbox-top">
              <div>
                <strong>{zoomed.title}</strong>
                <div className="mono muted" style={{ fontSize: 12 }}>{zoomed.path}</div>
              </div>
              <button type="button" className="btn btn-subtle btn-sm" onClick={() => setZoomed(null)}>
                {data.closeZoom}
              </button>
            </div>
            <img src={zoomed.src} alt={zoomed.title} className="wf-lightbox-img" />
          </div>
        </div>
      )}
    </main>
  );
}
