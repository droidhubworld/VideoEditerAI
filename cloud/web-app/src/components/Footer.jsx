import React from "react";
import { useApp } from "./AppContext.jsx";
import { Link } from "./Router.jsx";
import { LEGAL } from "../i18n/legal.js";

export default function Footer() {
  const { t, lang } = useApp();
  const l = LEGAL[lang];
  return (
    <footer className="footer"><div className="container">
      <nav className="footer-links" aria-label="Legal">
        <Link to="/privacy">{l.privacy.title}</Link>
        <Link to="/terms">{l.terms.title}</Link>
        <Link to="/delete-account">{l.del.title}</Link>
      </nav>
      {t.footer}
    </div></footer>
  );
}
