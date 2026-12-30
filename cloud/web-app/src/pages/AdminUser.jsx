import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { useConfirm } from "../components/Confirm.jsx";
import { adminApi } from "../api/client.js";
import { Avatar, UserInfo, fmtBytes, whenIn } from "../components/DashParts.jsx";
import "../styles/dash.css";

/** Ek user ka page: device, kaam, download, saanjha device, band / chalu, aur sirf usi ko sandesh. */
export default function AdminUser() {
  const { t, lang } = useApp(); const { navigate, search } = useRouter(); const confirm = useConfirm(); const a = t.admin, d = a.dash;
  const id = new URLSearchParams(search).get("id") || "";
  const [u, setU] = useState(null); const [error, setError] = useState(null); const [form, setForm] = useState({ title: "", body: "" }); const [msg, setMsg] = useState(null); const [busy, setBusy] = useState(false);
  const when = whenIn(lang, a.never);
  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status === 404 ? "gone" : e.status ? e.code : "network"); }, [navigate]);
  const load = useCallback(() => adminApi.user(id).then(setU).catch(fail), [id, fail]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { if (u) document.title = `${u.name || u.email} · JugnuClip`; }, [u]);
  /** Badlav wala kaam: taaza CSRF, phir page dobara. */
  async function act(work) { setBusy(true); setError(null); try { const { csrf } = await adminApi.me(); await work(csrf); await load(); } catch (e) { fail(e); } finally { setBusy(false); } }
  async function toggle() {
    const off = u.key === "revoked";
    if (!(await confirm({ title: off ? t.unblockTitle : t.blockTitle, message: off ? a.unblockConfirm : a.revokeConfirm2, detail: u.email, confirmText: off ? a.unblockUser : a.revokeUser, tone: off ? "primary" : "danger", icon: off ? "🔓" : "⛔" }))) return;
    act((csrf) => (off ? adminApi.unblockUser(u.id, csrf) : adminApi.revokeUser(u.id, csrf)));
  }
  const send = (e) => { e.preventDefault(); setMsg(null); act(async (csrf) => { await adminApi.sendNotice(form.title, form.body, u.email, csrf); setMsg(`${a.sent} ${u.email}`); setForm({ title: "", body: "" }); }); };

  return (
    <main className="admin container dash">
      <button className="dh-back" onClick={() => navigate("/admin/users")}>← {d.allUsers}</button>
      {error && <div className="alert" role="alert">{error === "gone" ? d.missing : t.errors[error] || t.errors.badRequest}</div>}
      {!u && !error && <p className="muted">{t.loading}</p>}
      {u && (<>
        <section className="dh-person">
          <Avatar email={u.email} />
          <div><h1>{u.name || u.email}</h1><p>{u.name && <>{u.email} · </>}{d.joined}: {when(u.createdAt)} · {d.seen}: {when(u.devices.reduce((m, x) => Math.max(m, x.last), 0))}</p></div>
          <span className={"dh-state " + u.key}>{a.colKey}: {u.key === "active" ? a.keyActive : u.key === "revoked" ? a.keyRevoked : a.keyNone}</span>
          <button className={"btn " + (u.key === "revoked" ? "btn-primary" : "btn-ghost")} disabled={busy} onClick={toggle}>{u.key === "revoked" ? a.unblockUser : a.revokeUser}</button>
        </section>
        <UserInfo info={u} d={d} lang={lang} when={when} bytes={fmtBytes} onPick={(x) => navigate(`/admin/user?id=${encodeURIComponent(x)}`)} />
        <h2>{d.notify}</h2>
        <form className="notice-form" onSubmit={send}>
          <label htmlFor="ut">{a.noticeSubject}</label><input id="ut" required maxLength={80} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          <label htmlFor="ub">{a.noticeBody}</label><textarea id="ub" required maxLength={500} rows={3} value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })} />
          <button className="btn btn-primary" disabled={busy}>{busy ? t.working : a.send}</button>{msg && <p className="ok" role="status">{msg}</p>}
        </form>
      </>)}
    </main>
  );
}
