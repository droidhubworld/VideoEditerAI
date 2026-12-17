import React, { useState } from "react";
import { api } from "../api/client.js";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { useConfirm } from "../components/Confirm.jsx";
import { LEGAL, CONTACT_EMAIL } from "../i18n/legal.js";

/** Play Store ki shart: bina app lagaye bhi khata mitane ka saarvajanik pata (/delete-account). */
export default function DeleteAccount() {
  const { t, lang, user, setUser } = useApp();
  const l = LEGAL[lang].del;
  const confirm = useConfirm();
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    if (!(await confirm({ title: l.confirmTitle, message: l.confirmText, detail: user.email, confirmText: l.button, tone: "danger", icon: "🗑️" }))) return;
    setBusy(true); setError(null);
    try { await api.deleteAccount(password, user.csrf); setDone(true); setUser(null); }
    catch (err) { setError(err.status ? err.code : "network"); }
    finally { setBusy(false); }
  }

  return (
    <main className="container legal">
      <h1>{l.title}</h1>
      <p>{l.intro}</p>
      <h2>{l.howTitle}</h2>
      <ol>{l.how.map((x) => <li key={x}>{x}</li>)}</ol>
      <h2>{l.whatTitle}</h2>
      <ul>{l.what.map((x) => <li key={x}>{x}</li>)}</ul>
      {done && <p className="ok" role="status">{l.done}</p>}
      {!done && !user && <p><Link to="/login" className="btn btn-primary">{l.loginFirst}</Link></p>}
      {!done && user && (
        <form className="auth-card" onSubmit={submit}>
          {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
          <label htmlFor="dp">{t.password}</label>
          <input id="dp" type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
          <button className="btn btn-danger btn-block" disabled={busy}>{busy ? t.working : l.button}</button>
        </form>
      )}
      <p className="muted">{l.byMail} <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a></p>
    </main>
  );
}
