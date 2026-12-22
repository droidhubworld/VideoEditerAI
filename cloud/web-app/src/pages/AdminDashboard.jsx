import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { useConfirm } from "../components/Confirm.jsx";

const SIZE = 20;
const fmtBytes = (n) => (n >= 1e9 ? (n / 1e9).toFixed(1) + " GB" : n >= 1e6 ? (n / 1e6).toFixed(1) + " MB" : n >= 1e3 ? (n / 1e3).toFixed(0) + " KB" : n + " B");

export default function AdminDashboard() {
  const { t, lang } = useApp();
  const { navigate } = useRouter();
  const confirm = useConfirm();
  const [csrf, setCsrf] = useState(null);
  const [stats, setStats] = useState(null);
  const [list, setList] = useState({ items: [], total: 0 });
  const [q, setQ] = useState("");
  const [page, setPage] = useState(0);
  const [notices, setNotices] = useState([]);
  const [msg, setMsg] = useState(null);
  const [error, setError] = useState(null);
  const [form, setForm] = useState({ title: "", body: "", email: "" });
  const [sending, setSending] = useState(false);
  const [mail, setMail] = useState(null);
  const [mailTo, setMailTo] = useState("");
  const [mailMsg, setMailMsg] = useState(null);
  const a = t.admin;
  const when = (ms) => (ms ? new Date(ms).toLocaleString(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "short" }) : a.never);
  const day = (ms) => new Date(ms).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN");

  const fail = useCallback((e) => {
    if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network");
  }, [navigate]);

  const loadAll = useCallback(async () => {
    try {
      const [me, st, us, nt, ml] = await Promise.all([adminApi.me(), adminApi.stats(), adminApi.users(q, page, SIZE), adminApi.notices(), adminApi.mail()]);
      setCsrf(me.csrf); setStats(st); setList(us); setNotices(nt); setMail(ml);
    } catch (e) { fail(e); }
  }, [q, page, fail]);
  useEffect(() => { loadAll(); }, [loadAll]);

  async function send(e) {
    e.preventDefault(); setSending(true); setError(null); setMsg(null);
    try {
      const r = await adminApi.sendNotice(form.title, form.body, form.email.trim(), csrf);
      setMsg(`${a.sent} ${r.target === "all" ? a.all : r.target}`); setForm({ title: "", body: "", email: "" });
      setNotices(await adminApi.notices());
    } catch (err) { fail(err); } finally { setSending(false); }
  }
  async function revoke(u) {
    if (!(await confirm({ title: t.blockTitle, message: a.revokeConfirm2, detail: u.email, confirmText: a.revokeUser, tone: "danger", icon: "⛔" }))) return;
    try { await adminApi.revokeUser(u.id, csrf); await loadAll(); } catch (err) { fail(err); }
  }
  async function testMail(e) {
    e.preventDefault(); setMailMsg(null); setError(null);
    try { await adminApi.mailTest(mailTo.trim(), csrf); setMailMsg({ ok: true, text: a.mailOk }); }
    catch (err) {
      if (err.status === 401) return fail(err);
      setMailMsg({ ok: false, text: `${a.mailFail}: ${err.detail || t.errors[err.code] || err.code}` });
    }
  }
  async function unblock(u) {
    if (!(await confirm({ title: t.unblockTitle, message: a.unblockConfirm, detail: u.email, confirmText: a.unblockUser, tone: "primary", icon: "🔓" }))) return;
    try { await adminApi.unblockUser(u.id, csrf); await loadAll(); } catch (err) { fail(err); }
  }

  const pages = Math.max(1, Math.ceil(list.total / SIZE));
  const cards = stats && [
    [a.totalUsers, stats.totalUsers], [a.usersWithKey, stats.usersWithKey], [a.newUsers7d, stats.newUsers7d],
    [a.active7d, stats.active7d], [a.active30d, stats.active30d], [a.installs, stats.installs],
    [a.jobs30d, stats.jobs30d], [a.download30d, fmtBytes(stats.downloadBytes30d)],
  ];

  return (
    <main className="admin container">
      <div className="admin-top">
        <h1>{a.title}</h1>
        <div className="admin-actions">
          <button className="btn btn-subtle" onClick={() => navigate("/admin/bugs")}>{a.bugsLink}</button>
          <button className="btn btn-subtle" onClick={() => navigate("/admin/test-docs")}>{a.tdoc.link}</button>
          <button className="btn btn-subtle" onClick={() => navigate("/admin/editor-logs")}>{a.elog.link}</button>
          <button className="btn btn-subtle" onClick={() => navigate("/admin/ads")}>{a.adsLink}</button>
          <button className="btn btn-subtle" onClick={() => navigate("/admin/wireframes")}>{a.wireLink}</button>
          <button className="btn btn-ghost" onClick={loadAll}>{a.refresh}</button>
        </div>
      </div>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}

      <h2>{a.statsTitle}</h2>
      <div className="stat-grid">
        {cards ? cards.map(([k, v]) => (<div className="stat" key={k}><div className="stat-v">{v}</div><div className="muted">{k}</div></div>)) : <p className="muted">{t.loading}</p>}
      </div>

      <h2>{a.usersTitle} <span className="muted mono">({list.total})</span></h2>
      <input className="search" type="search" placeholder={a.search} value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} aria-label={a.search} />
      <div className="table-wrap">
        <table className="users">
          <thead><tr><th>{a.colEmail}</th><th>{a.colJoined}</th><th>{a.colKey}</th><th>{a.colLastSeen}</th><th>{a.colApp}</th><th>{a.colJobs}</th><th>{a.colData}</th><th /></tr></thead>
          <tbody>
            {list.items.length === 0 && <tr><td colSpan={8} className="muted">{a.noUsers}</td></tr>}
            {list.items.map((u) => (
              <tr key={u.id}>
                <td data-label={a.colEmail}>{u.email}</td>
                <td data-label={a.colJoined}>{day(u.createdAt)}</td>
                <td data-label={a.colKey}><span className={"pill " + u.key}>{u.key === "active" ? a.keyActive : u.key === "revoked" ? a.keyRevoked : a.keyNone}</span></td>
                <td data-label={a.colLastSeen}>{when(u.lastSeen)}</td>
                <td data-label={a.colApp}>{u.platform ? `${u.platform} ${u.appVersion || ""}` : "—"}{u.devices > 1 ? ` (+${u.devices - 1})` : ""}</td>
                <td data-label={a.colJobs} className="mono">{u.jobs30d}</td>
                <td data-label={a.colData} className="mono">{fmtBytes(u.downloadBytes30d)}</td>
                <td>{u.key !== "revoked"
                  ? <button className="btn btn-ghost btn-sm" onClick={() => revoke(u)}>{a.revokeUser}</button>
                  : <button className="btn btn-primary btn-sm" onClick={() => unblock(u)}>{a.unblockUser}</button>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <div className="pager">
        <button className="btn btn-ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>{a.prev}</button>
        <span className="muted">{a.page} {page + 1} {a.of} {pages}</span>
        <button className="btn btn-ghost" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>{a.next}</button>
      </div>

      <h2>{a.mailTitle}</h2>
      {mail && !mail.configured && <p className="muted">{a.mailOff}</p>}
      {mail && mail.configured && (<>
        <p><span className="pill active">{a.mailOn}</span> {a.mailProvider}: <strong>{mail.provider}</strong> · {a.mailUrl}: <strong>{mail.publicUrl || "—"}</strong></p>
        {!mail.publicUrl && <div className="alert" role="alert">{a.mailNoUrl}</div>}
        <form className="notice-form" onSubmit={testMail}>
          <label htmlFor="mt">{a.mailTo}</label>
          <input id="mt" type="email" required value={mailTo} onChange={(e) => setMailTo(e.target.value)} />
          <button className="btn btn-primary">{a.mailTestSend}</button>
          {mailMsg && <p className={mailMsg.ok ? "ok" : "alert"} role="status">{mailMsg.text}</p>}
        </form>
      </>)}

      <h2>{a.noticeTitle}</h2>
      <form className="notice-form" onSubmit={send}>
        <p className="muted">{a.noticeHint}</p>
        <label htmlFor="nt">{a.noticeSubject}</label>
        <input id="nt" required maxLength={80} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        <label htmlFor="nb">{a.noticeBody}</label>
        <textarea id="nb" required maxLength={500} rows={4} value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
        <label htmlFor="ne">{a.noticeTo}</label>
        <input id="ne" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
        <button className="btn btn-primary" disabled={sending}>{sending ? t.working : a.send}</button>
        {msg && <p className="ok">{msg}</p>}
      </form>

      <h3>{a.recent}</h3>
      <ul className="notices">
        {notices.map((n) => (<li key={n.id}><strong>{n.title}</strong> <span className="muted">→ {n.target === "all" ? a.all : n.target} · {when(n.createdAt)}</span><div>{n.body}</div></li>))}
      </ul>
    </main>
  );
}
