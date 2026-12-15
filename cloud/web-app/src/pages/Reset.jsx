import React, { useEffect, useState } from "react";
import { Link, useRouter } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { api } from "../api/client.js";

/** Email ke link se aaya token + naya password. Token pehle hi address bar se hata diya jata hai (history/referrer me na rahe). */
export default function Reset() {
  const { t, setUser } = useApp();
  const { navigate } = useRouter();
  const [token] = useState(() => new URLSearchParams(window.location.search).get("token") || "");
  const [password, setPassword] = useState("");
  const [done, setDone] = useState(false);
  const [error, setError] = useState(token ? null : "resetInvalid");
  const [busy, setBusy] = useState(false);

  useEffect(() => { if (window.location.search) window.history.replaceState({}, "", "/reset"); }, []);

  async function submit(e) {
    e.preventDefault(); setBusy(true); setError(null);
    try { await api.reset(token, password); setUser(null); setDone(true); }
    catch (err) { setError(err.status ? err.code : "network"); }
    finally { setBusy(false); }
  }

  return (
    <main className="auth-page">
      <div className="auth-card">
        <h1>{t.resetTitle}</h1>
        {done ? (<>
          <p className="ok" role="status">{t.resetDone}</p>
          <button className="btn btn-primary btn-block" onClick={() => navigate("/login")}>{t.login}</button>
        </>) : (<>
          <p className="muted">{t.resetSub}</p>
          {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
          {token && (
            <form onSubmit={submit}>
              <label htmlFor="np">{t.newPassword}</label>
              <input id="np" type="password" required minLength={8} autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} />
              <small className="muted">{t.passwordHint}</small>
              <button className="btn btn-primary btn-block" disabled={busy}>{busy ? t.working : t.resetSave}</button>
            </form>
          )}
          <p className="muted center"><Link to="/forgot">{t.forgotLink}</Link></p>
        </>)}
      </div>
    </main>
  );
}
