import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { useConfirm } from "../components/Confirm.jsx";
import { parseLog, clipsOf, totalOf, human, problems, groupSeeks } from "../lib/editorLog.js";

/** Admin: developer ke debug ऐप se aayi editor REC-log (+ aawaz). Kya hua, apne-aap mili gadbadiyan, sthiti, tippani. */
export default function AdminEditorLogs() {
  const { t, lang } = useApp();
  const { navigate } = useRouter();
  const confirm = useConfirm();
  const a = t.admin, L = a.elog;
  const [csrf, setCsrf] = useState(null);
  const [items, setItems] = useState(null);
  const [filter, setFilter] = useState("notfixed");
  const [openId, setOpenId] = useState(null);
  const [detail, setDetail] = useState(null);   // { meta, text, parsed, found }
  const [status, setStatus] = useState("open");
  const [note, setNote] = useState("");
  const [saved, setSaved] = useState(false);
  const [raw, setRaw] = useState(false);
  const [error, setError] = useState(null);
  const when = (ms) => new Date(ms).toLocaleString(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "short" });

  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network"); }, [navigate]);
  const load = useCallback(async () => {
    try { const [me, list] = await Promise.all([adminApi.me(), adminApi.editorLogs()]); setCsrf(me.csrf); setItems(list); } catch (e) { fail(e); }
  }, [fail]);
  useEffect(() => { load(); }, [load]);

  async function openLog(id) {
    if (openId === id) { setOpenId(null); setDetail(null); return; }
    try {
      const r = await adminApi.editorLog(id);
      const parsed = parseLog(r.text);
      setOpenId(id); setDetail({ meta: r.meta, text: r.text, parsed, found: problems(parsed) });
      setStatus(r.meta.status); setNote(r.meta.note || ""); setSaved(false); setRaw(false);
    } catch (e) { fail(e); }
  }
  async function save() {
    try { await adminApi.updateEditorLog(openId, status, note, csrf); setSaved(true); await load(); } catch (e) { fail(e); }
  }
  async function quick(id, st, e) {
    e.stopPropagation();
    const m = items.find((x) => x.id === id);
    try { await adminApi.updateEditorLog(id, st, m?.note || "", csrf); if (openId === id) setStatus(st); await load(); } catch (er) { fail(er); }
  }
  async function removeId(id, e) {
    e?.stopPropagation();
    if (!(await confirm({ title: L.deleteTitle, message: L.deleteConfirm, confirmText: L.delete, tone: "danger", icon: "🗑" }))) return;
    try { await adminApi.deleteEditorLog(id, csrf); if (openId === id) { setOpenId(null); setDetail(null); } await load(); } catch (er) { fail(er); }
  }
  async function remove() {
    if (!(await confirm({ title: L.deleteTitle, message: L.deleteConfirm, confirmText: L.delete, tone: "danger", icon: "🗑" }))) return;
    try { await adminApi.deleteEditorLog(openId, csrf); setOpenId(null); setDetail(null); await load(); } catch (e) { fail(e); }
  }

  const shown = useMemo(() => (items || []).filter((m) => filter === "all" ? true : filter === "notfixed" ? (m.status === "open" || m.status === "fixing") : m.status === filter), [items, filter]);
  const toFix = useMemo(() => (items || []).filter((m) => m.status === "open" || m.status === "fixing"), [items]);
  const mmss = (s) => `${Math.floor(s / 60)}:${String(s % 60).padStart(2, "0")}`;
  const Badge = ({ s }) => <span className={`elog-status ${s}`}>{L.status[s] || s}</span>;

  const d = detail;
  const cs0 = d ? clipsOf(d.parsed.start) : [], cs1 = d ? clipsOf(d.parsed.end) : [];
  const fc = (c) => c ? `${c.src} from ${c.start}s, ${c.dur}s, speed ${c.speed}` : "—";

  return (
    <main className="admin container">
      <div className="admin-top">
        <h1>{L.title}</h1>
        <div className="admin-actions">
          <button className="btn btn-ghost" onClick={() => navigate("/admin")}>{a.bugsBack}</button>
          <button className="btn btn-ghost" onClick={load}>{a.refresh}</button>
        </div>
      </div>
      <p className="muted">{L.hint}</p>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      {items && items.length === 0 && <p>{L.none}</p>}

      {items && items.length > 0 && (<>
        <h2>{L.fixList} <span className="muted">({toFix.length})</span></h2>
        {toFix.length === 0 ? <p className="muted">{L.fixListEmpty}</p> : (
          <ol>{toFix.map((m) => (
            <li key={m.id}><a href="#" onClick={(e) => { e.preventDefault(); openLog(m.id); }}>{when(m.createdAt)}</a> · <Badge s={m.status} /> · {m.problems} {L.colProblems.toLowerCase()}{m.note ? <> — <em>{m.note}</em></> : null}</li>
          ))}</ol>
        )}

        <div className="elog-filter-bar">
          <label htmlFor="ef">{L.filter}</label>
          <select id="ef" value={filter} onChange={(e) => setFilter(e.target.value)}>
            <option value="notfixed">{L.status.open} + {L.status.fixing}</option><option value="all">{L.all}</option>
            {Object.keys(L.status).map((k) => <option key={k} value={k}>{L.status[k]}</option>)}
          </select>
        </div>
        <div className="table-wrap"><table>
          <thead><tr><th>{L.colWhen}</th><th>{L.colUser}</th><th>{L.colLen}</th><th>{L.colEdits}</th><th>{L.colProblems}</th><th>{L.colAudio}</th><th>{L.colStatus}</th><th>{L.colAction}</th></tr></thead>
          <tbody>{shown.map((m) => (
            <tr key={m.id} className={`elog-row ${openId === m.id ? "sel" : ""}`} onClick={() => openLog(m.id)}>
              <td>{when(m.createdAt)}</td><td>{m.user}<div className="muted">{m.device} · {m.appVersion}</div></td><td className="mono">{mmss(m.seconds)}</td><td className="mono">{m.edits}</td>
              <td className="mono">{m.problems > 0 ? <span className="elog-prob-count">{m.problems}</span> : 0}</td><td>{m.hasAudio ? "Yes" : "—"}</td><td><Badge s={m.status} /></td>
              <td style={{ whiteSpace: "nowrap" }}>
                {m.status !== "fixing" && m.status !== "fixed" && <button className="btn btn-ghost btn-sm" onClick={(e) => quick(m.id, "open", e)} disabled={m.status === "open"}>{L.needFix}</button>}{" "}
                {m.status !== "wontfix" && <button className="btn btn-ghost btn-sm" onClick={(e) => quick(m.id, "wontfix", e)}>{L.noFix}</button>}{" "}
                <button className="btn btn-ghost btn-sm" onClick={(e) => removeId(m.id, e)}>{L.delete}</button>
              </td>
            </tr>
          ))}</tbody>
        </table></div>
      </>)}

      {d && (
        <section className="elog-detail" aria-live="polite">
          <div><strong>{when(d.meta.createdAt)}</strong> · {d.meta.user} · {d.meta.device} · {d.meta.appVersion} · <span className="mono">{mmss(d.meta.seconds)}</span></div>

          <div>
            <h3>{L.voice}</h3>
            {d.meta.hasAudio ? <audio controls preload="none" src={`/api/admin/editor-logs/${encodeURIComponent(d.meta.id)}/audio`} style={{ width: "100%" }} /> : <p className="muted">{L.noVoice}</p>}
          </div>

          <div>
            <h3>{L.problemsTitle} <span className="muted">({d.found.length})</span></h3>
            {d.found.length === 0 ? <p className="muted">{L.noProblems}</p> : d.found.map((p, i) => (
              <div className="elog-prob" key={i}><strong>{p.t >= 0 ? "+" : ""}{p.t.toFixed(1)}s · {p.kind}</strong><br />{p.msg}</div>
            ))}
          </div>

          <div>
            <h3>{L.timeline}</h3>
            <p>{L.length}: {totalOf(d.parsed.start)}s → {totalOf(d.parsed.end)}s · {L.clips}: {cs0.length} → {cs1.length}</p>
            <ul>{Array.from({ length: Math.max(cs0.length, cs1.length) }, (_, i) => (
              <li key={i}>clip #{i}: {fc(cs0[i])}{JSON.stringify(cs0[i]) === JSON.stringify(cs1[i]) ? "" : `  →  ${fc(cs1[i])}`}</li>
            ))}</ul>
          </div>

          <div>
            <h3>{L.whatHappened}</h3>
            <ul className="elog-events">
              {d.parsed.before.map((e, i) => <li key={`b${i}`}><span>{e.t.toFixed(1)}s</span><span>{e.kind}</span><span>({L.before}) {e.text}</span></li>)}
              {groupSeeks(d.parsed.events.filter((e) => e.kind !== "REC")).map((e, i) => (
                <React.Fragment key={i}>
                  <li><span>{e.t >= 0 ? "+" : ""}{e.t.toFixed(1)}s</span><span className={`k-${e.kind}`}>{e.kind}</span><span>{(e.text || "").split("\n")[0]}</span></li>
                  {human(e.detail).map((h, j) => <li key={j}><span /><span /><span className="sub">↳ {h}</span></li>)}
                </React.Fragment>
              ))}
            </ul>
          </div>

          <div>
            <label htmlFor="es"><strong>{L.colStatus}</strong></label>{" "}
            <select id="es" value={status} onChange={(e) => { setStatus(e.target.value); setSaved(false); }}>
              {Object.keys(L.status).map((k) => <option key={k} value={k}>{L.status[k]}</option>)}
            </select>
            <p><label htmlFor="en">{L.note}</label></p>
            <textarea id="en" className="elog-note" maxLength={2000} value={note} onChange={(e) => { setNote(e.target.value); setSaved(false); }} />
            <div className="admin-actions">
              <button className="btn btn-primary" onClick={save}>{L.save}</button>
              <button className="btn btn-ghost" onClick={() => setRaw(!raw)}>{raw ? L.rawHide : L.raw}</button>
              <button className="btn btn-ghost" onClick={remove}>{L.delete}</button>
              {saved && <span className="ok">{L.saved}</span>}
            </div>
            {raw && <pre className="bug-body" style={{ maxHeight: 480 }}>{d.text}</pre>}
          </div>
        </section>
      )}
    </main>
  );
}
