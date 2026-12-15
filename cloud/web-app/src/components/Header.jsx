import React, { useEffect, useState } from "react";
import { Link, useRouter } from "./Router.jsx";
import { useApp } from "./AppContext.jsx";
import { api, adminApi } from "../api/client.js";

export default function Header() {
  const { t, lang, setLang, user, setUser } = useApp();
  const { path, navigate } = useRouter();
  const [admin, setAdmin] = useState(null); // {csrf} jab owner login ho
  const [open, setOpen] = useState(false);
  const onHome = path === "/";
  useEffect(() => { setOpen(false); }, [path]);
  useEffect(() => {
    if (path === "/admin") adminApi.me().then(setAdmin).catch(() => setAdmin(null));
    else if (path === "/admin/login") setAdmin(null);
  }, [path]);

  const who = admin ? { name: "Admin", initial: "A", to: "/admin", crown: true }
    : user ? { name: user.email.split("@")[0], initial: user.email[0].toUpperCase(), to: "/account" } : null;
  async function logout() {
    if (admin) { try { await adminApi.logout(admin.csrf); } catch { /* bahar to nikalna hi hai */ } setAdmin(null); navigate("/admin/login"); }
    else { try { await api.logout(user.csrf); } catch { /* bahar to nikalna hi hai */ } setUser(null); navigate("/"); }
  }

  return (
    <header className="header">
      <div className="container header-in">
        <Link to="/" className="brand"><span className="logo" aria-hidden="true">▶</span>{t.brand}</Link>
        {onHome && (
          <nav className={"nav" + (open ? " open" : "")} aria-label="Main" id="main-nav">
            <a href="#features" onClick={() => setOpen(false)}>{t.navFeatures}</a>
            <a href="#how" onClick={() => setOpen(false)}>{t.navHow}</a>
            <a href="#privacy" onClick={() => setOpen(false)}>{t.navPrivacy}</a>
          </nav>
        )}
        <div className="header-actions">
          <button className="btn btn-ghost" onClick={() => setLang(lang === "en" ? "hi" : "en")}>{t.langSwitch}</button>
          {who ? (
            <>
              <Link to={who.to} className="user-chip" title={t.account}>
                <span className={"avatar" + (who.crown ? " crown" : "")} aria-hidden="true">{who.crown ? "👑" : who.initial}</span>
                <span className="user-name">{who.name}</span>
              </Link>
              <button className="btn btn-primary" onClick={logout}>{t.logout}</button>
            </>
          ) : <Link to="/login" className="btn btn-primary">{t.login}</Link>}
          {onHome && (
            <button className="btn btn-ghost menu-btn" aria-label="Menu" aria-expanded={open} aria-controls="main-nav"
                    onClick={() => setOpen(!open)}>{open ? "✕" : "☰"}</button>
          )}
        </div>
      </div>
    </header>
  );
}
