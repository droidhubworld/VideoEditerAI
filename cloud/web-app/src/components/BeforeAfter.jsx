import React, { useState } from "react";
import { useApp } from "./AppContext.jsx";
import { BEFORE_AFTER_EXAMPLES } from "../i18n/beforeAfter.js";

/** Compact Before / After slider with multiple switchable creator examples. */
export default function BeforeAfter({ images }) {
  const { lang } = useApp();
  const examples = BEFORE_AFTER_EXAMPLES[lang];
  const [activeIdx, setActiveIdx] = useState(0);
  const [pos, setPos] = useState(50);

  const cur = examples[activeIdx] || examples[0];
  const imgSrc = images[cur.id];

  return (
    <div className="ba-wrap">
      <div className="ba-tabs" role="tablist" aria-label="Comparison examples">
        {examples.map((ex, idx) => (
          <button
            key={ex.id}
            type="button"
            role="tab"
            aria-selected={activeIdx === idx}
            className={activeIdx === idx ? "active" : ""}
            onClick={() => { setActiveIdx(idx); setPos(50); }}
          >
            {ex.tab}
          </button>
        ))}
      </div>

      <div key={cur.id} className="ba-stage panel-in">
        {/* Raw / Before layer */}
        <div className="ba-layer ba-raw">
          <img
            src={imgSrc}
            alt={`${cur.tab} raw vs finished comparison`}
            style={{ filter: cur.rawFilter }}
           
            draggable="false"
            loading="lazy"
          />
          <div className="ba-tag ba-tag-left">{cur.beforeLabel}</div>
        </div>

        {/* Finished / After layer */}
        <div className="ba-layer ba-after" style={{ clipPath: `inset(0 0 0 ${pos}%)` }}>
          <img
            src={imgSrc}
            alt=""
            aria-hidden="true"
            style={{ filter: cur.afterFilter }}
           
            draggable="false"
            loading="lazy"
          />
          <div className="ba-caption-scrim">
            <span className="ba-caption-main">{cur.captionTitle}</span>
            <span className="ba-caption-sub">{cur.captionSub}</span>
          </div>
          <div className="ba-tag ba-tag-right">{cur.afterLabel}</div>
        </div>

        {/* Divider hairline with yellow/cyan studio handle */}
        <div className="ba-handle" style={{ left: `${pos}%` }} aria-hidden="true">
          <span className="ba-knob">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round">
              <path d="M9 18l-6-6 6-6" />
              <path d="M15 6l6 6-6 6" />
            </svg>
          </span>
        </div>

        <input
          type="range"
          min="8"
          max="92"
          value={pos}
          onChange={(e) => setPos(Number(e.target.value))}
          className="ba-range"
          aria-label={`Compare ${cur.beforeLabel} and ${cur.afterLabel}`}
        />
      </div>

      <div className="ba-notes">
        <span>{cur.noteBefore}</span>
        <span>{cur.noteAfter}</span>
      </div>
    </div>
  );
}
