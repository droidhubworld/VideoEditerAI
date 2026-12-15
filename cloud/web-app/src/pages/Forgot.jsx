import React, { useState } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { api } from "../api/client.js";

/** "Password bhool gaye": email do, link email par aata hai. Jawab hamesha ek jaisa (khata hai ya nahi, ye nahi khulta). */
export default function Forgot() {
  const { t } = useApp();
  const [email, setEmail] = useState("");
  const [sent, setSent] = useState(false);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault(); setBusy(true); setError(null);
    try { await api.forgot(email); setSent(true); }
    catch (err) { setError(err.status ? err.code : "network"); }
    finally { setBusy(false); }
  }

  return (
    <main className="auth-page">
      <div className="auth-card">
        <h1>{t.forgotTitle}</h1>
        {sent ? (<>
          <p className="ok" role="status">{t.forgotSent}</p>
          <p className="muted center"><Link to="/login">{t.backLogin}</Link></p>
        </>) : (<>
          <p className="muted">{t.forgotSub}</p>
          {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
          <form onSubmit={submit}>
            <label htmlFor="email">{t.email}</label>
            <input id="email" type="email" required autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} />
            <button className="btn btn-primary btn-block" disabled={busy}>{busy ? t.working : t.forgotSend}</button>
          </form>
          <p className="muted center"><Link to="/login">{t.backLogin}</Link></p>
        </>)}
      </div>
    </main>
  );
}
