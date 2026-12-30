import React, { useEffect, useState } from "react";
import { api } from "../api/client.js";
import { Link } from "./Router.jsx";
import { useApp } from "./AppContext.jsx";
import { LEGAL } from "../i18n/legal.js";

/** Login aur Signup ka saajha form. `mode` = "login" ya "signup". */
export default function AuthForm({ mode, onSubmit }) {
  const { t, lang } = useApp();
  const signup = mode === "signup";
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const [canReset, setCanReset] = useState(false);
  useEffect(() => { if (!signup) api.features().then((f) => setCanReset(!!f.passwordReset)).catch(() => {}); }, [signup]);

  async function submit(e) {
    e.preventDefault();
    setBusy(true); setError(null);
    try { await onSubmit(email, password, name); }
    catch (err) { setError(err.status ? err.code : "network"); }
    finally { setBusy(false); }
  }

  return (
    <div className="auth-card">
      <h1>{signup ? t.signupTitle : t.loginTitle}</h1>
      <p className="muted">{signup ? t.signupSub : t.loginSub}</p>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      <form onSubmit={submit}>
        {signup && <><label htmlFor="name">{t.yourName} <span className="muted">({t.optional})</span></label><input id="name" type="text" maxLength={60} autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} /></>}
        <label htmlFor="email">{t.email}</label>
        <input id="email" type="email" required autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
        <label htmlFor="password">{t.password}</label>
        <input id="password" type="password" required minLength={signup ? 8 : undefined}
               autoComplete={signup ? "new-password" : "current-password"} value={password} onChange={(e) => setPassword(e.target.value)} />
        {signup && <small className="field-hint">{t.passwordHint}</small>}
        {signup && <small className="agree">{LEGAL[lang].agree} <Link to="/terms">{LEGAL[lang].terms.title}</Link> · <Link to="/privacy">{LEGAL[lang].privacy.title}</Link></small>}
        {!signup && canReset && <small className="field-hint"><Link to="/forgot">{t.forgotLink}</Link></small>}
        <button className="btn btn-primary btn-block" disabled={busy}>{busy ? t.working : signup ? t.signup : t.login}</button>
      </form>
      <p className="auth-foot">
        {signup ? t.haveAccount : t.noAccount}{" "}
        <Link to={signup ? "/login" : "/signup"}>{signup ? t.login : t.signup}</Link>
      </p>
    </div>
  );
}
