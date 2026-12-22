import React, { useEffect, useMemo, useState } from "react";
import {
  MOBILE_COLOR_TOKENS,
  MOBILE_EMPTY_ZONES,
  MOBILE_GLOBAL_RULES,
  MOBILE_MODULES,
  MOBILE_SCREEN_BUCKETS,
  MOBILE_TOTAL_VERIFIED_FILES,
  MOBILE_UI_COPY,
  MOBILE_WIREFRAME_DIR,
  MOBILE_WIREFRAME_URL_BASE,
} from "../i18n/mobileWireframes.js";

function CopyBtn({ text, copyLabel, copiedLabel }) {
  const [copied, setCopied] = useState(false);
  const handleCopy = () => {
    if (navigator.clipboard?.writeText) {
      navigator.clipboard
        .writeText(text)
        .then(() => {
          setCopied(true);
          window.setTimeout(() => setCopied(false), 1600);
        })
        .catch(() => {});
    }
  };
  return (
    <button type="button" className="btn btn-subtle btn-sm wf-copy-btn" onClick={handleCopy}>
      {copied ? copiedLabel : copyLabel}
    </button>
  );
}

/** Sleek 9:16 mobile mockup or 16:9 side-by-side wireframe schematic shown until PNGs are placed. */
function MobileSchematic({ module, screen, assetTab, lang }) {
  const isWireframe = assetTab === "wireframe" && module.kind !== "empty";

  const phoneBody = (
    <div className={"mwf-phone " + (isWireframe ? "in-sheet" : "")} aria-label={`${module.name[lang]} ${screen.label} phone preview`}>
      {/* Floating Edge-to-Edge Pills (Rule #2 — no Android status bar) */}
      <div className="mwf-phone-preview">
        <div className="mwf-pills">
          <span className="mwf-pill">JugnuClip</span>
          <div className="mwf-pills-right">
            <span className={"mwf-pill " + (module.kind === "empty" ? "dim" : "")}>Export</span>
            <span className="mwf-pill dot">⋮</span>
          </div>
        </div>

        {module.kind === "empty" ? (
          <div className="mwf-empty-card">
            <span className="mwf-empty-plus">+</span>
            <strong>{lang === "hi" ? "यहाँ वीडियो या फ़ोटो जोड़ें" : "Add video or photo"}</strong>
            <small>{lang === "hi" ? "शुरू करने के लिए नीचे + दबाएँ" : "Tap + below to begin"}</small>
          </div>
        ) : (
          <div className="mwf-canvas-box">
            <span className="mwf-canvas-tag mono">
              {screen.id === "ratio-169" ? "16:9 FIT" : screen.label}
            </span>
          </div>
        )}
        <span className="mwf-aspect mono">{screen.id === "ratio-169" ? "16:9" : "9:16"}</span>
      </div>

      {/* Playback & Quick Bar (44dp) */}
      <div className="mwf-quick-bar mono">
        <span>{module.kind === "empty" ? "▷" : "▶"}</span>
        <span>↩ ↪</span>
        <span className="mwf-time">{module.kind === "empty" ? "0:00 / 0:00" : "0:04 / 1:09"}</span>
        <span>◆ ⛶</span>
      </div>

      {module.kind === "empty" ? (
        <div className="mwf-timeline">
          <div className="mwf-playhead" aria-hidden="true"><i /></div>
          <div className="mwf-track ovl"><span>OVL</span></div>
          <div className="mwf-track aud"><span>AUD</span></div>
          <div className="mwf-track vid">
            <span>VID</span>
            <b className="mwf-vid-plus">+</b>
          </div>
        </div>
      ) : (
        <div className="mwf-sheet">
          <div className="mwf-sheet-handle" />
          <div className="mwf-sheet-head">
            <span>✕</span>
            <strong>{module.name.en.replace(" Menu", "")}</strong>
            <span className="mwf-done">✓</span>
          </div>
          <div className="mwf-sheet-body">
            <div className="mwf-sheet-chip active">{screen.label}</div>
            <div className="mwf-sheet-bar"><i /></div>
            <div className="mwf-sheet-row">
              <span /><span className="hi" /><span />
            </div>
          </div>
        </div>
      )}

      {/* Single Bottom Tool Strip (Rule #1 — Zero Duplication) */}
      <div className="mwf-bottom-strip mono">
        {(module.kind === "empty"
          ? ["Text", "Sound", "OVL", "Stkr", "Cap", "VO", "BG", "Ratio"]
          : module.screens.slice(0, 5).map((s) => s.label.split(" ")[0])
        ).map((lbl, idx) => (
          <span
            key={`${lbl}-${idx}`}
            className={
              module.kind !== "empty" && screen.label.toLowerCase().startsWith(lbl.toLowerCase())
                ? "active"
                : ""
            }
          >
            {lbl}
          </span>
        ))}
      </div>
    </div>
  );

  if (isWireframe) {
    return (
      <div className="mwf-sheet-spec" aria-label={`${module.name[lang]} side-by-side wireframe schematic`}>
        <div className="mwf-sheet-left">{phoneBody}</div>
        <div className="mwf-sheet-right">
          <div className="mwf-guide-badge mono">
            {screen.wireframeRatio} · {lang === "hi" ? "हिंदी वर्किंग गाइड" : "Option & Working Guide"}
          </div>
          <h4>{screen.label}</h4>
          <p className="mwf-guide-purpose">{screen.purpose[lang]}</p>
          <div className="mwf-guide-block">
            <span className="mono">{lang === "hi" ? "मुख्य कंट्रोल्स" : "Key Controls"}</span>
            <p>{screen.controls}</p>
          </div>
          <div className="mwf-guide-block">
            <span className="mono">{lang === "hi" ? "एक्शन रिस्पॉन्स" : "System Response"}</span>
            <p>{screen.response[lang]}</p>
          </div>
        </div>
      </div>
    );
  }

  return <div className="mwf-phone-stage">{phoneBody}</div>;
}

/** Auto-loads real PNG from wireframe-assets/mobile-wireframe-images/ and falls back cleanly to MobileSchematic. */
function MobileAssetViewer({ module, screen, assetTab, wireLang, copy, lang, onZoom }) {
  const [imgState, setImgState] = useState("checking"); // checking | loaded | missing
  const [viewMode, setViewMode] = useState("auto"); // auto | schematic

  const targetFile =
    assetTab === "wireframe"
      ? wireLang === "en" && screen.wireframeFileEn
        ? screen.wireframeFileEn
        : screen.wireframeFile
      : screen.finalFile;

  const imgUrl = `${MOBILE_WIREFRAME_URL_BASE}/${targetFile}`;
  const fullPath = `${MOBILE_WIREFRAME_DIR}/${targetFile}`;
  const showImage = imgState === "loaded" && viewMode !== "schematic";

  return (
    <div className="wf-visual-wrap">
      <img
        src={imgUrl}
        alt={`${module.name[lang]} — ${screen.label} (${assetTab})`}
        className={showImage ? "mwf-real-img " + (assetTab === "final" ? "portrait" : "wide") : "wf-preload-hidden"}
        onLoad={() => setImgState("loaded")}
        onError={() => setImgState("missing")}
        onClick={showImage ? () => onZoom({ src: imgUrl, title: `${module.name[lang]} · ${screen.label}`, path: fullPath }) : undefined}
      />

      {!showImage && <MobileSchematic module={module} screen={screen} assetTab={assetTab} lang={lang} />}

      {showImage && (
        <button
          type="button"
          className="wf-zoom-trigger mono"
          onClick={() => onZoom({ src: imgUrl, title: `${module.name[lang]} · ${screen.label}`, path: fullPath })}
        >
          {copy.zoomHint}
        </button>
      )}

      <div className="wf-path-bar">
        <div className="wf-path-info">
          <span className={"wf-dot " + (imgState === "loaded" ? "ok" : "wait")} aria-hidden="true" />
          <span className="muted" style={{ fontSize: 12 }}>
            {imgState === "loaded" ? copy.loadedLabel : copy.awaitingLabel}
          </span>
          <code className="mono wf-path-code">{fullPath}</code>
        </div>
        <div className="wf-path-actions">
          {imgState === "loaded" && (
            <div className="seg seg-xs" role="tablist" aria-label="Asset display mode">
              <button
                type="button"
                role="tab"
                aria-selected={viewMode !== "schematic"}
                className={viewMode !== "schematic" ? "active" : ""}
                onClick={() => setViewMode("auto")}
              >
                {copy.viewImg}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={viewMode === "schematic"}
                className={viewMode === "schematic" ? "active" : ""}
                onClick={() => setViewMode("schematic")}
              >
                {copy.viewSchematic}
              </button>
            </div>
          )}
          <CopyBtn text={fullPath} copyLabel={copy.copyBtn} copiedLabel={copy.copiedBtn} />
        </div>
      </div>
    </div>
  );
}

export default function MobileWireframes({ lang, onZoom }) {
  const copy = MOBILE_UI_COPY[lang];
  const [selectedModId, setSelectedModId] = useState(() => {
    const params = new URLSearchParams(window.location.search);
    return params.get("m") || "01";
  });
  const [selectedScreenIdx, setSelectedScreenIdx] = useState(0);
  const [assetTab, setAssetTab] = useState("final"); // final | wireframe
  const [wireLang, setWireLang] = useState("hi"); // hi | en (only Overlay Main has both)
  const [showDir, setShowDir] = useState(false);

  const activeMod = useMemo(() => {
    return MOBILE_MODULES.find((m) => m.id === selectedModId) || MOBILE_MODULES[0];
  }, [selectedModId]);

  const activeIndex = MOBILE_MODULES.findIndex((m) => m.id === activeMod.id);
  const prevMod = activeIndex > 0 ? MOBILE_MODULES[activeIndex - 1] : null;
  const nextMod = activeIndex < MOBILE_MODULES.length - 1 ? MOBILE_MODULES[activeIndex + 1] : null;
  const activeScreen = activeMod.screens[selectedScreenIdx] || activeMod.screens[0];
  const progressPct = Math.round(((activeIndex + 1) / MOBILE_MODULES.length) * 100);

  useEffect(() => {
    setSelectedScreenIdx(0);
    setWireLang("hi");
  }, [selectedModId]);

  const selectModule = (id, screenIndex = 0) => {
    setSelectedModId(id);
    setSelectedScreenIdx(screenIndex);
    const nextUrl = `/admin/wireframes?platform=mobile&m=${encodeURIComponent(id)}`;
    window.history.replaceState({}, "", nextUrl);
  };

  // Flattened 85-file registry rows for directory drawer
  const registryRows = useMemo(() => {
    const rows = [];
    MOBILE_MODULES.forEach((mod) => {
      if (mod.kind === "empty") return;
      mod.screens.forEach((sc) => {
        rows.push({
          key: `${mod.id}-${sc.id}`,
          modId: mod.id,
          modName: mod.name[lang],
          version: mod.version,
          screenLabel: sc.label,
          finalFile: sc.finalFile,
          wireFile: sc.wireframeFile,
          wireFileEn: sc.wireframeFileEn || null,
          screenIndex: mod.screens.indexOf(sc),
        });
      });
    });
    return rows;
  }, [lang]);

  return (
    <>
      {/* Dedicated Mobile Folder Setup Band */}
      <section className="wf-folder-band">
        <div className="container">
          <div className="wf-folder-card">
            <div className="wf-folder-copy">
              <div className="section-kicker" style={{ color: "var(--cyan)", marginBottom: 4 }}>
                {copy.folderBadge} · {MOBILE_TOTAL_VERIFIED_FILES} PNGs
              </div>
              <h2>{copy.folderTitle}</h2>
              <p className="muted">{copy.folderDesc}</p>
            </div>
            <div className="wf-folder-right">
              <div className="wf-folder-box">
                <code className="mono">{MOBILE_WIREFRAME_DIR}/</code>
                <CopyBtn text={`${MOBILE_WIREFRAME_DIR}/`} copyLabel={copy.copyBtn} copiedLabel={copy.copiedBtn} />
              </div>
              <button
                type="button"
                className="link-quiet wf-table-toggle"
                onClick={() => setShowDir((v) => !v)}
              >
                {showDir ? copy.hideAllBtn : copy.showAllBtn}
              </button>
            </div>
          </div>

          {showDir && (
            <div className="wf-guide-table-wrap panel-in">
              <div className="wf-guide-head">
                <h3>{copy.dirTitle}</h3>
                <p className="muted">{copy.dirSub}</p>
              </div>
              <div className="table-wrap">
                <table className="users wf-dir-table">
                  <thead>
                    <tr>
                      <th>{copy.cols.module}</th>
                      <th>{copy.cols.screen}</th>
                      <th>{copy.cols.final}</th>
                      <th>{copy.cols.wire}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {registryRows.map((row) => (
                      <tr key={row.key} className={row.modId === activeMod.id && row.screenIndex === selectedScreenIdx ? "elog-row sel" : ""}>
                        <td data-label={copy.cols.module}>
                          <button type="button" className="wf-link-btn" onClick={() => selectModule(row.modId, row.screenIndex)}>
                            <span className="mono" style={{ color: "var(--cyan)", marginRight: 6 }}>#{row.modId}</span>
                            {row.modName}
                          </button>
                        </td>
                        <td data-label={copy.cols.screen} className="muted">{row.screenLabel}</td>
                        <td data-label={copy.cols.final}>
                          <code className="mono wf-dir-file">{row.finalFile}</code>
                        </td>
                        <td data-label={copy.cols.wire}>
                          <code className="mono wf-dir-file">{row.wireFile}</code>
                          {row.wireFileEn && (
                            <div className="mono wf-dir-file" style={{ color: "var(--accent)", marginTop: 4 }}>
                              EN: {row.wireFileEn}
                            </div>
                          )}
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

      {/* Main Mobile Workspace */}
      <section className="section">
        <div className="container">
          <div className="wf-toolbar">
            <div className="wf-progress-wrap">
              <div className="mono wf-progress-label">
                {copy.progress} {activeIndex + 1} {copy.of} {MOBILE_MODULES.length} · {progressPct}%
              </div>
              <div className="wf-progress-track" aria-hidden="true">
                <i style={{ width: `${progressPct}%` }} />
              </div>
            </div>
            <p className="muted mono mwf-sound-note">{copy.pendingSoundNote}</p>
          </div>

          <div className="wf-tutorial-grid">
            {/* Left Sticky Mobile Modules Sidebar */}
            <aside className="wf-sidebar" aria-label="Mobile UI modules">
              <div className="wf-chapter-group">
                <div className="wf-chapter-head">
                  <span className="mono">UI</span>
                  <div>
                    <strong>{lang === "hi" ? "मोबाइल ऐप (Android)" : "Mobile App (Android)"}</strong>
                    <small>{MOBILE_MODULES.length} specs · {MOBILE_TOTAL_VERIFIED_FILES} PNGs</small>
                  </div>
                </div>
                <div className="wf-chapter-list" role="listbox" aria-label="Mobile wireframe menus">
                  {MOBILE_MODULES.map((mod) => (
                    <button
                      key={mod.id}
                      type="button"
                      role="option"
                      aria-selected={activeMod.id === mod.id}
                      className={"wf-nav-item mwf-nav-item" + (activeMod.id === mod.id ? " active" : "")}
                      onClick={() => selectModule(mod.id, 0)}
                    >
                      <span className="wf-nav-num mono">#{mod.id}</span>
                      <span className="mwf-nav-meta">
                        <span className="wf-nav-title">{mod.name[lang]}</span>
                        <small className="mono">{mod.version} · {mod.badge}</small>
                      </span>
                      <span className={"wf-nav-dot " + (mod.status === "done" ? "done" : "pending")} aria-hidden="true" />
                    </button>
                  ))}
                </div>
              </div>
            </aside>

            {/* Right Active Mobile Module Stage */}
            <article key={activeMod.id} className="wf-lesson panel-in">
              <header className="wf-lesson-head">
                <div className="wf-breadcrumb mono">
                  <span>Mobile Android</span>
                  <span aria-hidden="true">/</span>
                  <span className="wf-bc-cur">#{activeMod.id} · {activeMod.version} · {activeMod.badge}</span>
                </div>
                <div className="wf-lesson-title-row">
                  <h2>{activeMod.name[lang]}</h2>
                  <span className={"wf-item-status " + (activeMod.status === "done" ? "done" : "pending")}>
                    {activeMod.version} · {activeMod.badge}
                  </span>
                </div>
                <p className="wf-lesson-sub">{activeMod.sub[lang]}</p>
                <p className="wf-lesson-summary">{activeMod.purpose[lang]}</p>
              </header>

              {/* Sub-Screen Selector Tabs */}
              {activeMod.screens.length > 1 && (
                <div className="ba-tabs" role="tablist" aria-label={`${activeMod.name[lang]} sub-screens`}>
                  {activeMod.screens.map((sc, idx) => (
                    <button
                      key={sc.id}
                      type="button"
                      role="tab"
                      aria-selected={selectedScreenIdx === idx}
                      className={selectedScreenIdx === idx ? "active" : ""}
                      onClick={() => setSelectedScreenIdx(idx)}
                    >
                      {sc.label}
                    </button>
                  ))}
                </div>
              )}

              {/* Final UI (9:16) vs Wireframe Spec Toggle */}
              {activeMod.kind !== "empty" && (
                <div className="mwf-asset-bar">
                  <div className="seg seg-lg" role="tablist" aria-label="Asset type">
                    <button
                      type="button"
                      role="tab"
                      aria-selected={assetTab === "final"}
                      className={assetTab === "final" ? "active" : ""}
                      onClick={() => setAssetTab("final")}
                    >
                      {copy.tabFinal}
                    </button>
                    <button
                      type="button"
                      role="tab"
                      aria-selected={assetTab === "wireframe"}
                      className={assetTab === "wireframe" ? "active" : ""}
                      onClick={() => setAssetTab("wireframe")}
                    >
                      {copy.tabWire} ({activeScreen.wireframeRatio})
                    </button>
                  </div>

                  {assetTab === "wireframe" && activeScreen.wireframeFileEn && (
                    <div className="seg seg-xs" role="tablist" aria-label="Wireframe guide language">
                      <button
                        type="button"
                        role="tab"
                        aria-selected={wireLang === "hi"}
                        className={wireLang === "hi" ? "active" : ""}
                        onClick={() => setWireLang("hi")}
                      >
                        HI Guide
                      </button>
                      <button
                        type="button"
                        role="tab"
                        aria-selected={wireLang === "en"}
                        className={wireLang === "en" ? "active" : ""}
                        onClick={() => setWireLang("en")}
                      >
                        EN Guide
                      </button>
                    </div>
                  )}
                </div>
              )}

              {/* Smart Dual Asset Viewer */}
              <MobileAssetViewer
                key={`${activeMod.id}-${activeScreen.id}-${assetTab}-${wireLang}`}
                module={activeMod}
                screen={activeScreen}
                assetTab={assetTab}
                wireLang={wireLang}
                copy={copy}
                lang={lang}
                onZoom={onZoom}
              />

              {/* Action & Purpose Spec Cards */}
              <div className="mwf-spec-grid">
                <div className="mwf-spec-card">
                  <span className="mono">{copy.purposeHeading}</span>
                  <p>{activeScreen.purpose[lang]}</p>
                </div>
                <div className="mwf-spec-card">
                  <span className="mono">{copy.controlsHeading}</span>
                  <p>{activeScreen.controls}</p>
                </div>
                <div className="mwf-spec-card span-all">
                  <span className="mono">{copy.responseHeading}</span>
                  <p>{activeScreen.response[lang]}</p>
                </div>
              </div>

              {/* Extra Empty Screen V2 Specs: Zones, Color Tokens, Screen Buckets */}
              {activeMod.kind === "empty" && (
                <div className="mwf-empty-specs">
                  <div>
                    <h4>{copy.emptyZonesTitle}</h4>
                    <div className="mwf-zones">
                      {MOBILE_EMPTY_ZONES.map((z) => (
                        <div className="mwf-zone-row" key={z.label}>
                          <div className="mwf-zone-head">
                            <strong>{z.label}</strong>
                            <span className="mono">{z.spec}</span>
                          </div>
                          <div className="mwf-zone-bar">
                            <i style={{ width: `${z.pct}%`, background: z.color }} />
                          </div>
                          <small className="muted">{z.note}</small>
                        </div>
                      ))}
                    </div>
                  </div>

                  <div>
                    <h4>{copy.emptyTokensTitle}</h4>
                    <div className="mwf-tokens-grid">
                      {MOBILE_COLOR_TOKENS.map((tok) => (
                        <div className="mwf-token-card" key={tok.hex}>
                          <span className="mwf-swatch" style={{ background: tok.hex }} aria-hidden="true" />
                          <div>
                            <strong>{tok.name}</strong>
                            <code className="mono">{tok.hex}</code>
                            <small className="muted">{tok.role}</small>
                          </div>
                        </div>
                      ))}
                    </div>
                  </div>

                  <div>
                    <h4>{copy.emptyBucketsTitle}</h4>
                    <div className="mwf-buckets-grid">
                      {MOBILE_SCREEN_BUCKETS.map((b) => (
                        <div className="mwf-spec-card" key={b.name}>
                          <span className="mono">{b.width}</span>
                          <strong>{b.name}</strong>
                          <p>{b.rule}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                </div>
              )}

              {/* Previous / Next Menu Pager */}
              <nav className="wf-step-pager" aria-label="Mobile module navigation">
                {prevMod ? (
                  <button type="button" className="wf-pager-btn prev" onClick={() => selectModule(prevMod.id)}>
                    <small className="mono">← {copy.prevBtn}</small>
                    <strong>#{prevMod.id} · {prevMod.name[lang]}</strong>
                  </button>
                ) : <div />}
                {nextMod ? (
                  <button type="button" className="wf-pager-btn next" onClick={() => selectModule(nextMod.id)}>
                    <small className="mono">{copy.nextBtn} →</small>
                    <strong>#{nextMod.id} · {nextMod.name[lang]}</strong>
                  </button>
                ) : <div />}
              </nav>
            </article>
          </div>
        </div>
      </section>

      {/* Global UI Rules V4 + Rule #8 Summary */}
      <section className="section section-alt">
        <div className="container">
          <div className="section-head">
            <div>
              <div className="section-kicker">Global UI Rules V4 + #8</div>
              <h2 className="section-title">{copy.rulesTitle}</h2>
            </div>
            <p className="muted">{copy.rulesSub}</p>
          </div>
          <div className="mwf-rules-grid">
            {MOBILE_GLOBAL_RULES.map((rule) => (
              <article className="mwf-rule-card" key={rule.id}>
                <span className="mono">{rule.id}</span>
                <h3>{rule.title}</h3>
                <p>{rule.desc}</p>
              </article>
            ))}
          </div>
        </div>
      </section>
    </>
  );
}
