import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { useConfirm } from "../components/Confirm.jsx";

/** Admin ke liye: users ke ऐप se aayi sari bug / crash report ek screen par, ek jaise bug jod kar. */
export default function AdminBugs() {
  const { t, lang } = useApp();
  const { navigate } = useRouter();
  const confirm = useConfirm();
  const a = t.admin;
  const [csrf, setCsrf] = useState(null);
  const [items, setItems] = useState(null);
  const [open, setOpen] = useState({});   // id -> pura text
  const [error, setError] = useState(null);
  const [days, setDays] = useState(7);
  const [savedMsg, setSavedMsg] = useState(false);
  const when = (ms) => new Date(ms).toLocaleString(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "short" });

  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network"); }, [navigate]);
  const load = useCallback(async () => {
    try { const [me, list, cs] = await Promise.all([adminApi.me(), adminApi.crashes(), adminApi.crashSettings()]); setCsrf(me.csrf); setItems(list); setDays(cs.retentionDays); } catch (e) { fail(e); }
  }, [fail]);
  useEffect(() => { load(); }, [load]);

  const groups = useMemo(() => {
    const m = new Map();
    for (const c of items || []) {
      const g = m.get(c.signature) || { sig: c.signature, title: c.title, kind: c.kind, count: 0, users: new Set(), last: 0, ids: [] };
      g.count++; g.users.add(c.user); g.last = Math.max(g.last, c.createdAt); g.ids.push(c.id); m.set(c.signature, g);
    }
    return [...m.values()].sort((x, y) => y.count - x.count || y.last - x.last);
  }, [items]);

  async function saveDays(e) {
    e.preventDefault(); setSavedMsg(false);
    try { await adminApi.setCrashSettings(Number(days), csrf); setSavedMsg(true); await load(); } catch (err) { fail(err); }
  }
  async function toggle(id) {
    if (open[id]) { setOpen({ ...open, [id]: null }); return; }
    try { const c = await adminApi.crash(id); setOpen({ ...open, [id]: c.body }); } catch (e) { fail(e); }
  }
  async function remove(id) {
    if (!(await confirm({ title: a.bugDelete, message: a.bugDeleteConfirm, confirmText: a.bugDelete, tone: "danger", icon: "🗑" }))) return;
    try { await adminApi.deleteCrash(id, csrf); await load(); } catch (e) { fail(e); }
  }

  return (
    <main className="admin container">
      <div className="admin-top">
        <h1>🐞 {a.bugsTitle}</h1>
        <div className="admin-actions">
          <button className="btn btn-ghost" onClick={() => navigate("/admin")}>{a.bugsBack}</button>
          <button className="btn btn-ghost" onClick={load}>{a.refresh}</button>
        </div>
      </div>
      <p className="muted">{a.bugsHint}</p>
      <form className="notice-form" onSubmit={saveDays}>
        <label htmlFor="kd">{a.keepDays}</label>
        <input id="kd" type="number" min="1" max="365" required value={days} onChange={(e) => { setDays(e.target.value); setSavedMsg(false); }} />
        <button className="btn btn-primary">{a.keepSave}</button>
        {savedMsg && <p className="ok">{a.keepSaved}</p>}
      </form>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      {items && items.length === 0 && <p>{a.bugsNone}</p>}

      {groups.length > 0 && (<>
        <h2>{a.bugsGroups} <span className="muted">({groups.length})</span></h2>
        <div className="table-wrap"><table>
          <thead><tr><th>{a.colKindH}</th><th>{a.colWhat}</th><th>#</th><th>{a.bugsUsers}</th><th>{a.bugLast}</th></tr></thead>
          <tbody>{groups.map((g) => (
            <tr key={g.sig}><td>{a.bugKind[g.kind] || g.kind}</td><td className="bug-title">{g.title}</td><td><strong>{g.count}</strong> {a.bugsCount}</td><td>{g.users.size}</td><td>{when(g.last)}</td></tr>
          ))}</tbody>
        </table></div>

        <h2>{a.bugsAll} <span className="muted">({items.length})</span></h2>
        <ul className="notices">
          {items.map((c) => (
            <li key={c.id}>
              <div><strong>{a.bugKind[c.kind] || c.kind}</strong> <span className="muted">· {when(c.createdAt)} · {c.user} · {c.platform} {c.appVersion} · #{c.installId}</span></div>
              <div className="bug-title">{c.title}</div>
              <div className="admin-actions">
                <button className="btn btn-ghost" onClick={() => toggle(c.id)}>{open[c.id] ? a.bugHide : a.bugView}</button>
                <button className="btn btn-ghost" onClick={() => remove(c.id)}>{a.bugDelete}</button>
              </div>
              {open[c.id] && <pre className="bug-body">{open[c.id]}</pre>}
            </li>
          ))}
        </ul>
      </>)}
    </main>
  );
}
