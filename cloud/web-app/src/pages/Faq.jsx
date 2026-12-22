import React, { useEffect } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { PAGES_COPY } from "../i18n/pages.js";
import { CONTACT_EMAIL } from "../i18n/legal.js";
import FaqAccordion from "../components/FaqAccordion.jsx";

import heroBackdropImg from "../assets/images/bg_hero_projection.webp";

export default function Faq() {
  const { lang, user, t } = useApp();
  const c = PAGES_COPY[lang].faqPage;
  const start = user ? "/account" : "/signup";

  useEffect(() => {
    document.title = `${PAGES_COPY[lang].nav.faq} · JugnuClip`;
  }, [lang]);

  return (
    <main className="page-enter">
      {/* Full-Bleed Page Hero */}
      <section className="page-hero compact">
        <div className="cinema-bg" aria-hidden="true">
          <img src={heroBackdropImg} alt="" className="cinema-bg-img drift-hero" />
          <div className="cinema-scrim hero-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">{c.kicker}</div>
          <h1>{c.title}</h1>
          <p className="lead cinema-lead">{c.sub}</p>
        </div>
      </section>

      {/* Full Accordion List */}
      <section className="section">
        <div className="container faq-page-grid">
          <FaqAccordion items={c.items} defaultOpen={0} />
          <aside className="faq-aside">
            <h3>{c.stillTitle}</h3>
            <p className="muted">{c.stillSub}</p>
            <a href={`mailto:${CONTACT_EMAIL}`} className="btn btn-subtle" style={{ width: "100%" }}>
              {CONTACT_EMAIL}
            </a>
            <hr />
            <p className="muted" style={{ fontSize: 14 }}>{t.privacyText}</p>
            <Link to={start} className="btn btn-primary" style={{ width: "100%" }}>
              {t.ctaBtn}
            </Link>
          </aside>
        </div>
      </section>
    </main>
  );
}
