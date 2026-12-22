import React from "react";
import { useApp } from "./AppContext.jsx";

/** "Teen kadam": khata, install, pehli reel. Home aur Download dono par. */
export default function Steps() {
  const { t } = useApp();
  const steps = [[t.s1t, t.s1d], [t.s2t, t.s2d], [t.s3t, t.s3d]];
  return (
    <ol className="lgl-steps-grid">
      {steps.map(([title, body], i) => (
        <li key={title} className="lgl-step-card">
          <span className="mono lgl-sec-num">{`0${i + 1}`}</span>
          <h3>{title}</h3>
          <p>{body}</p>
        </li>
      ))}
    </ol>
  );
}
