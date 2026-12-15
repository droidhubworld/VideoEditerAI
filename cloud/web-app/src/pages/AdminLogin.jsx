import React, { useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";

export default function AdminLogin() {
  const { t } = useApp();
  const { navigate } = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault(); setBusy(true); setError(null);
    try { await adminApi.login(email, password); navigate("/admin"); }
    catch (err) { setError(err.status ? err.code : "network"); }
    finally { setBusy(false); }
  }

  return (
    <main className="auth-page">
      <div className="auth-card">
        <h1>{t.admin.loginTitle}</h1>
        <p className="muted">{t.admin.loginSub}</p>
        {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
        <form onSubmit={submit}>
          <label htmlFor="ae">{t.email}</label>
          <input id="ae" type="email" required autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
          <label htmlFor="ap">{t.password}</label>
          <input id="ap" type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} />
          <button className="btn btn-primary btn-block" disabled={busy}>{busy ? t.working : t.login}</button>
        </form>
      </div>
    </main>
  );
}
