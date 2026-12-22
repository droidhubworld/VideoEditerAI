import React from "react";
import { useApp } from "./AppContext.jsx";
import { Link } from "./Router.jsx";
import { LEGAL, CONTACT_EMAIL } from "../i18n/legal.js";
import LangToggle from "./LangToggle.jsx";
import logoImg from "../assets/app/logo.webp";

export default function Footer() {
  const { t, lang } = useApp();
  const l = LEGAL[lang];
  return (
    <footer className="footer">
      <div className="container footer-in">
        <div className="footer-brand">
          <img src={logoImg} alt="" width={113} height={96} className="brand-mark" loading="lazy" />
          <span>{t.brand}</span>
        </div>

        <nav className="footer-links" aria-label="Footer">
          <Link to="/features">{t.navFeatures}</Link>
          <Link to="/platforms">{t.navPlatforms}</Link>
          <Link to="/download">{t.navDownload}</Link>
          <Link to="/faq">FAQ</Link>
          <Link to="/privacy">{l.privacy.title}</Link>
          <Link to="/terms">{l.terms.title}</Link>
          <Link to="/delete-account">{l.del.title}</Link>
          <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a>
        </nav>

        <div style={{ display: "flex", alignItems: "center", gap: 16, flexWrap: "wrap" }}>
          <LangToggle />
          <span>{t.footer}</span>
        </div>
      </div>
    </footer>
  );
}
