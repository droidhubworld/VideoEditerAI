import React, { useEffect, useState } from "react";
import { Link, useRouter } from "./Router.jsx";
import { useApp } from "./AppContext.jsx";
import { api, adminApi } from "../api/client.js";
import LangToggle from "./LangToggle.jsx";
import logoImg from "../assets/app/logo.webp";

export default function Header() {
  const { t, user, setUser } = useApp();
  const { path, navigate } = useRouter();
  const [admin, setAdmin] = useState(null);
  const [open, setOpen] = useState(false);
  const [progress, setProgress] = useState(0);
  const [scrolled, setScrolled] = useState(false);

  useEffect(() => { setOpen(false); }, [path]);
  useEffect(() => {
    if (path.startsWith("/admin") && path !== "/admin/login") {
      adminApi.me().then(setAdmin).catch(() => setAdmin(null));
    } else if (path === "/admin/login") {
      setAdmin(null);
    }
  }, [path]);

  useEffect(() => {
    let raf = 0;
    const onScroll = () => {
      if (raf) return;
      raf = requestAnimationFrame(() => {
        const y = window.scrollY;
        const max = document.documentElement.scrollHeight - window.innerHeight;
        setScrolled(y > 24);
        setProgress(max > 0 ? Math.min(1, Math.max(0, y / max)) : 0);
        raf = 0;
      });
    };
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll, { passive: true });
    return () => {
      if (raf) cancelAnimationFrame(raf);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
    };
  }, [path]);

  const currentPath = path.replace(/\/+$/, "") || "/";
  const who = admin
    ? { name: "Admin", to: "/admin" }
    : user
      ? { name: user.email.split("@")[0], to: "/account" }
      : null;

  async function logout() {
    if (admin) {
      try { await adminApi.logout(admin.csrf); } catch { /* ignore */ }
      setAdmin(null);
      navigate("/admin/login");
    } else {
      try { await api.logout(user.csrf); } catch { /* ignore */ }
      setUser(null);
      navigate("/");
    }
  }

  const navItems = [
    { to: "/features", label: t.navFeatures },
    { to: "/platforms", label: t.navPlatforms },
    { to: "/download", label: t.navDownload },
    { to: "/faq", label: "FAQ" },
  ];

  return (
    <header className={"header" + (scrolled ? " scrolled" : "")}>
      <div className="container header-in">
        <Link to="/" className="brand">
          <img src={logoImg} alt="" width={113} height={96} className="brand-mark" />
          {t.brand}
        </Link>

        <nav className={"nav" + (open ? " open" : "")} aria-label="Main" id="main-nav">
          {navItems.map((item) => (
            <Link
              key={item.to}
              to={item.to}
              className={currentPath === item.to ? "active" : ""}
              onClick={() => setOpen(false)}
            >
              {item.label}
            </Link>
          ))}
        </nav>

        <div className="header-actions">
          <LangToggle short />
          {who ? (
            <>
              <Link to={who.to} className="account-link" title={t.account}>{who.name}</Link>
              <button className="btn btn-primary" onClick={logout}>{t.logout}</button>
            </>
          ) : (
            <Link to="/login" className="btn btn-primary">{t.login}</Link>
          )}
          <button
            className="menu-btn"
            aria-label="Menu"
            aria-expanded={open}
            aria-controls="main-nav"
            onClick={() => setOpen(!open)}
          >
            {open ? (
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <path d="M18 6L6 18M6 6l12 12" />
              </svg>
            ) : (
              <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round">
                <path d="M4 7h16M4 12h16M4 17h16" />
              </svg>
            )}
          </button>
        </div>
      </div>
      <div className="scroll-progress" aria-hidden="true" style={{ transform: `scaleX(${progress})` }} />
    </header>
  );
}
