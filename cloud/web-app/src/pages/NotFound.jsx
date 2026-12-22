import React from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";

export default function NotFound() {
  const { t } = useApp();
  return (
    <main className="auth-page page-enter">
      <div className="auth-card not-found">
        <div className="mono not-found-code">404</div>
        <h1>{t.nfTitle}</h1>
        <p className="muted">{t.nfText}</p>
        <Link to="/" className="btn btn-primary btn-block">{t.nfBtn}</Link>
      </div>
    </main>
  );
}
