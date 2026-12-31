import React, { useEffect, useState } from "react";
import { useApp } from "./AppContext.jsx";
import { GUIDES } from "../lib/testGuides.js";

/** Admin: Test docs ke purane flow (`?g=`): ek guide, kadam-dar, aur har kadam ka "kya dikhna chahiye" (tick progress browser me yaad rehta hai). */
export default function FlowDocs({ id }) {
  const { t, lang } = useApp();
  const L = t.admin.tdoc;
  const [ticks, setTicks] = useState({});
  const L2 = lang === "hi" ? "hi" : "en";

  useEffect(() => { try { setTicks(JSON.parse(localStorage.getItem("tdoc-ticks") || "{}")); } catch { /* khali */ } }, []);
  const toggle = (k) => setTicks((p) => { const n = { ...p, [k]: !p[k] }; localStorage.setItem("tdoc-ticks", JSON.stringify(n)); return n; });
  const reset = (id) => setTicks((p) => { const n = { ...p }; Object.keys(n).forEach((k) => { if (k.startsWith(id + ":")) delete n[k]; }); localStorage.setItem("tdoc-ticks", JSON.stringify(n)); return n; });

  const g = GUIDES.find((x) => x.id === id);
  const total = (x) => x.sections.reduce((s, sec) => s + sec.steps.length, 0);
  const done = (x) => x.sections.reduce((s, sec, i) => s + sec.steps.filter((_, j) => ticks[`${x.id}:${i}:${j}`]).length, 0);

  return (
    g ? (
        <article className="tdoc">
          <h2>{g.icon} {g.title[L2]}</h2>
          <p>{g.about[L2]}</p>
          <div className="tdoc-need"><strong>{L.need}</strong><ul>{g.need[L2].map((n, i) => <li key={i}>{n}</li>)}</ul></div>
          <p className="muted">{done(g)} / {total(g)} {L.stepsDone} · <a href="#" onClick={(e) => { e.preventDefault(); reset(g.id); }}>{L.reset}</a></p>
          {g.sections.map((sec, i) => (
            <section key={i} className="tdoc-sec">
              <h3>{sec.title[L2]}</h3>
              <ol className="tdoc-steps">
                {sec.steps.map((st, j) => {
                  const k = `${g.id}:${i}:${j}`;
                  return (
                    <li key={j} className={ticks[k] ? "ticked" : ""}>
                      <label><input type="checkbox" checked={!!ticks[k]} onChange={() => toggle(k)} /> <span>{st.do[L2]}</span></label>
                      <div className="tdoc-expect"><em>{L.expect}:</em> {st.expect[L2]}</div>
                    </li>
                  );
                })}
              </ol>
            </section>
          ))}
          <p className="muted">{g.note[L2]}</p>
        </article>
      ) : null
  );
}
