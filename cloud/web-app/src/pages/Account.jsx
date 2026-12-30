import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { Link, useRouter } from "../components/Router.jsx";
import { LEGAL } from "../i18n/legal.js";
import { api } from "../api/client.js";
import { useConfirm } from "../components/Confirm.jsx";
import DownloadButton from "../components/DownloadButton.jsx";

/** Khata: kunji yahan kabhi nahi dikhti; har ऐप login par apne device ki kunji khud leta hai. Yahan devices dikhte aur hat sakte hain. */
export default function Account() {
  const { t, user, ready, setUser, refresh, lang } = useApp();
  const { navigate } = useRouter();
  const confirm = useConfirm();
  const [devices, setDevices] = useState(null);
  const [error, setError] = useState(null);
  const [pw, setPw] = useState({ current: "", next: "" });
  const [pwMsg, setPwMsg] = useState(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => { if (ready && !user) navigate("/login"); }, [ready, user, navigate]);

  const load = useCallback(async () => {
    try { setDevices(await api.devices()); } catch (e) { setError(e.status ? e.code : "network"); }
  }, []);
  useEffect(() => { if (user) load(); }, [user, load]);

  if (!user) return <main className="auth-page"><p className="muted">{t.loading}</p></main>;
  const when = (ms) => new Date(ms).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium" });

  async function logout() {
    try { await api.logout(user.csrf); } catch { /* bahar to nikalna hi hai */ }
    setUser(null); navigate("/");
  }
  async function remove(d) {
    if (!(await confirm({ title: t.removeTitle, message: t.removeConfirm, detail: d.label, confirmText: t.remove, tone: "danger", icon: "📱" }))) return;
    setError(null);
    try { await api.removeDevice(d.id, user.csrf); await load(); await refresh(); } catch (e) { setError(e.status ? e.code : "network"); }
  }
  async function changePw(e) {
    e.preventDefault(); setBusy(true); setError(null); setPwMsg(null);
    try {
      const r = await api.changePassword(pw.current, pw.next, user.csrf);
      setPw({ current: "", next: "" }); setPwMsg(t.changePwDone); setUser({ ...user, csrf: r.csrf }); await load();
    } catch (err) { setError(err.status ? err.code : "network"); } finally { setBusy(false); }
  }

  return (
    <main className="auth-page">
      <div className="auth-card wide">
        <h1>{t.hello}, {user.name || user.email}</h1>
        <p className="muted">{t.plan}: <strong>{user.plan}</strong></p>
        {user.blocked && <div className="alert" role="alert">{t.revoked}</div>}
        {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}

        <h2>{t.yourKey}</h2>
        <h3>{t.howToTitle}</h3>
        <p className="muted">{t.howToText}</p>
        <div className="dl-row"><DownloadButton platform="android" /><DownloadButton platform="mac" /></div>

        <h2>{t.devicesTitle}</h2>
        <p className="muted">{t.devicesText}</p>
        {devices && devices.length === 0 && <p className="muted">{t.noDevices}</p>}
        <ul className="notices">
          {(devices || []).map((d) => (
            <li key={d.id}>
              <strong>{d.label}</strong> <span className="muted">· {t.added} {when(d.createdAt)}</span>{" "}
              <button className="btn btn-ghost btn-sm" onClick={() => remove(d)}>{t.remove}</button>
            </li>
          ))}
        </ul>

        <h2>{t.changePwTitle}</h2>
        <p className="muted">{t.changePwText}</p>
        <form onSubmit={changePw}>
          <label htmlFor="cp">{t.currentPassword}</label>
          <input id="cp" type="password" required autoComplete="current-password" value={pw.current} onChange={(e) => setPw({ ...pw, current: e.target.value })} />
          <label htmlFor="np">{t.newPassword}</label>
          <input id="np" type="password" required minLength={8} autoComplete="new-password" value={pw.next} onChange={(e) => setPw({ ...pw, next: e.target.value })} />
          <button className="btn btn-primary" disabled={busy}>{busy ? t.working : t.changePwSave}</button>
          {pwMsg && <p className="ok" role="status">{pwMsg}</p>}
        </form>
        <hr />
        <button className="btn btn-ghost" onClick={logout}>{t.logout}</button>
        <p><small><Link to="/delete-account">{LEGAL[lang].del.title}</Link></small></p>
      </div>
    </main>
  );
}
