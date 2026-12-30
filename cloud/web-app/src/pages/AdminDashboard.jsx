import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { Link, useRouter } from "../components/Router.jsx";
import DashArt from "../components/DashArt.jsx";
import Fireflies from "../components/Fireflies.jsx";
import { adminApi } from "../api/client.js";
import { Avatar, Funnel, Land, Platforms, Scene, Signups, Who, fmtBytes, userPath, whenIn } from "../components/DashParts.jsx";
import "../styles/dash.css";

const LIT = 60;   // itne hi jugnu; isse zyada me kisi par cursor le jana mushkil
const SIZE = 5;   // yahan sirf sabse naye; poori soochi `/admin/users`

export default function AdminDashboard() {
  const { t, lang } = useApp();
  const { navigate } = useRouter();
  const [csrf, setCsrf] = useState(null);
  const [stats, setStats] = useState(null);
  const [list, setList] = useState({ items: [], total: 0 });
  const [lit, setLit] = useState([]);
  const [notices, setNotices] = useState([]);
  const [msg, setMsg] = useState(null);
  const [error, setError] = useState(null);
  const [form, setForm] = useState({ title: "", body: "", email: "" });
  const [sending, setSending] = useState(false);
  const [mail, setMail] = useState(null);
  const [mailTo, setMailTo] = useState("");
  const [mailMsg, setMailMsg] = useState(null);
  const a = t.admin;
  const when = whenIn(lang, a.never);

  const fail = useCallback((e) => {
    if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network");
  }, [navigate]);

  const loadAll = useCallback(async () => {
    try {
      const [me, st, us, nt, ml, ac] = await Promise.all([adminApi.me(), adminApi.stats(), adminApi.users("", 0, SIZE), adminApi.notices(), adminApi.mail(), adminApi.users("", 0, LIT, "active", "seen")]);
      setCsrf(me.csrf); setStats(st); setList(us); setLit(ac.items); setNotices(nt); setMail(ml);
    } catch (e) { fail(e); }
  }, [fail]);
  useEffect(() => { loadAll(); }, [loadAll]);

  async function send(e) {
    e.preventDefault(); setSending(true); setError(null); setMsg(null);
    try {
      const r = await adminApi.sendNotice(form.title, form.body, form.email.trim(), csrf);
      setMsg(`${a.sent} ${r.target === "all" ? a.all : r.target}`); setForm({ title: "", body: "", email: "" });
      setNotices(await adminApi.notices());
    } catch (err) { fail(err); } finally { setSending(false); }
  }
  async function testMail(e) {
    e.preventDefault(); setMailMsg(null); setError(null);
    try { await adminApi.mailTest(mailTo.trim(), csrf); setMailMsg({ ok: true, text: a.mailOk }); }
    catch (err) {
      if (err.status === 401) return fail(err);
      setMailMsg({ ok: false, text: `${a.mailFail}: ${err.detail || t.errors[err.code] || err.code}` });
    }
  }
  const d = a.dash; const hour = new Date().getHours();
  const big = stats && [[a.totalUsers, stats.totalUsers, "sun"], [a.newUsers7d, stats.newUsers7d, "leaf"], [a.active30d, stats.active30d, "sky"], [a.jobs30d, stats.jobs30d, "rose"], [a.installs, stats.installs, "plum"], [a.download30d, fmtBytes(stats.downloadBytes30d), "sand"]];
  // naam, ek line ki baat, chitra; ginti ho to alag se dikhe
  const go = [["/admin/guide", "App guide", d.guideNote, "guide"], ["/admin/users", a.usersTitle, stats ? `${stats.totalUsers} ${d.total}` : "", "users"], ["/admin/wireframes", a.wireLink, d.wireNote, "wire"], ["/admin/bugs", a.bugsLink, stats ? d.bugsNote(stats.crashes7d) : "", "bugs"],
    ["/admin/editor-logs", a.elog.link, stats ? `${stats.logsOpen} ${d.logsNote}` : "", "logs"], ["/admin/test-docs", a.tdoc.link, d.testNote, "test"], ["/admin/ads", a.adsLink, d.adsNote, "ads"]];

  return (
    <main className="admin dash dh-page">
      <Scene flies={<Fireflies users={lit} a={a} lang={lang} />}>
        <div className="dh-hello">
          <p>{new Date().toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN", { weekday: "long", day: "numeric", month: "long" })}</p>
          <h1>{d.hello[hour < 12 ? 0 : hour < 17 ? 1 : 2]}</h1>
          <button className="btn btn-light btn-sm" onClick={loadAll}>{a.refresh}</button>
        </div>
        {stats && <div className="dh-active"><strong>{stats.active7d}</strong><span>{a.active7d}</span><small>{stats.active7d ? d.flies : d.quiet}</small></div>}
      </Scene>
      <Land tone={1}>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}

      <div className="dh-tiles">{big ? big.map(([k, v, c]) => <div key={k} className={"dh-tile " + c}><strong>{v}</strong><span>{k}</span></div>) : <p className="muted">{t.loading}</p>}</div>

      <nav className="dh-go" aria-label={d.tools}>{go.map(([to, name, note, art]) => <Link key={to} to={to} className={"go-" + art}><DashArt name={art} /><strong>{name}</strong><span>{note}</span></Link>)}</nav>

      </Land>
      <Land tone={2}>
      {stats && <div className="dh-charts">
        <section className="dh-card wide"><h2>{d.signups} <span>{stats.signups.reduce((x, y) => x + y, 0)} {d.total}</span></h2><Signups days={stats.signups} d={d} lang={lang} /></section>
        <section className="dh-card"><h2>{d.platforms}</h2><Platforms data={stats.platforms} d={d} /></section>
        <section className="dh-card"><h2>{d.funnel}</h2><Funnel rows={[[a.totalUsers, stats.totalUsers], [a.usersWithKey, stats.usersWithKey], [a.active30d, stats.active30d], [a.active7d, stats.active7d]]} /></section>
      </div>}


      </Land>
      <Land tone={3}>
      {stats?.sharedDevices > 0 && <button className="dh-alert" onClick={() => navigate("/admin/users?show=shared")}><strong>{d.sharedShort(stats.sharedDevices)}</strong><span>{d.see} →</span></button>}

      <h2 className="dh-row">{d.newest}<button className="btn btn-subtle btn-sm" onClick={() => navigate("/admin/users")}>{d.allUsers} ({list.total}) →</button></h2>
      <div className="dh-new">{list.items.map((u) => <button key={u.id} onClick={() => navigate(userPath(u.id))}><Avatar email={u.email} /><Who u={u} /><span>{d.joined}: {when(u.createdAt)}</span></button>)}{list.items.length === 0 && <p className="dh-empty">{a.noUsers}</p>}</div>

      </Land>
      <Land tone={4}>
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
      <div className="dh-notice">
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
      <aside><p>{d.preview}</p><div className="dh-toast"><img src="/favicon.png" alt="" width="34" height="34" /><div><strong>{form.title || d.previewTitle}</strong><span>{form.body || d.previewBody}</span></div></div></aside>
      </div>

      <h3>{a.recent}</h3>
      <ul className="notices">
        {notices.map((n) => (<li key={n.id}><strong>{n.title}</strong> <span className="muted">→ {n.target === "all" ? a.all : n.target} · {when(n.createdAt)}</span><div>{n.body}</div></li>))}
      </ul>
      </Land>
    </main>
  );
}
