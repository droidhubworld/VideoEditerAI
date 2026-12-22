import React, { useEffect } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { PAGES_COPY } from "../i18n/pages.js";
import DownloadButton from "../components/DownloadButton.jsx";
import PhoneShots from "../components/PhoneShots.jsx";

import glassBackdropImg from "../assets/images/bg_studio_glass.webp";
import desktopShot from "../assets/app/desktop-editor.webp";

export default function Platforms() {
  const { lang, t, user } = useApp();
  const c = PAGES_COPY[lang].platformsPage;
  const start = user ? "/account" : "/signup";

  useEffect(() => {
    document.title = `${PAGES_COPY[lang].nav.platforms} · JugnuClip`;
  }, [lang]);

  return (
    <main className="page-enter">
      {/* Full-Bleed Page Hero */}
      <section className="page-hero">
        <div className="cinema-bg" aria-hidden="true">
          <img src={glassBackdropImg} alt="" className="cinema-bg-img drift-hero" />
          <div className="cinema-scrim glass-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">{c.kicker}</div>
          <h1>{c.title}</h1>
          <p className="lead cinema-lead">{c.sub}</p>
          <div className="hero-cta">
            <Link to={start} className="btn btn-primary btn-lg">{t.heroCta}</Link>
            <Link to="/privacy" className="link-quiet">{c.privacyLink}</Link>
          </div>
        </div>
      </section>

      {/* Side-by-Side Desktop + Mobile Showcase */}
      <section className="section section-alt">
        <div className="container">
          <div className="platform-grid">
            <article className="platform-card">
              <div className="platform-media">
                <img src={desktopShot} alt={t.deskShotAlt} width={1600} height={1000} />
              </div>
              <div className="platform-copy">
                <div className="platform-meta">{t.platDesktopMeta}</div>
                <h3>{t.platDesktopTitle}</h3>
                <p>{t.platDesktopDesc}</p>
                <p className="muted" style={{ fontSize: 14 }}>{c.desktopNote}</p>
                <ul className="platform-points">
                  {t.platDesktopPoints.map((pt) => <li key={pt}>{pt}</li>)}
                </ul>
                <div className="dl-row"><DownloadButton platform="mac" /></div>
              </div>
            </article>

            <article className="platform-card">
              <div className="platform-media mobile-ratio">
                <PhoneShots />
              </div>
              <div className="platform-copy">
                <div className="platform-meta">{t.platMobileMeta}</div>
                <h3>{t.platMobileTitle}</h3>
                <p>{t.platMobileDesc}</p>
                <p className="muted" style={{ fontSize: 14 }}>{c.mobileNote}</p>
                <ul className="platform-points">
                  {t.platMobilePoints.map((pt) => <li key={pt}>{pt}</li>)}
                </ul>
                <div className="dl-row"><DownloadButton platform="android" /></div>
              </div>
            </article>
          </div>
        </div>
      </section>

      {/* System Specifications Comparison Table */}
      <section className="section">
        <div className="container">
          <div className="section-head">
            <div>
              <div className="section-kicker">{c.kicker}</div>
              <h2 className="section-title">{c.tableTitle}</h2>
            </div>
          </div>

          <div className="table-wrap spec-table-wrap">
            <table className="spec-table">
              <thead>
                <tr>
                  {c.tableCols.map((col) => <th key={col}>{col}</th>)}
                </tr>
              </thead>
              <tbody>
                {c.rows.map(([label, desk, mob]) => (
                  <tr key={label}>
                    <td data-label={c.tableCols[0]}><strong>{label}</strong></td>
                    <td data-label={c.tableCols[1]}>{desk}</td>
                    <td data-label={c.tableCols[2]}>{mob}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </section>

      {/* Closing CTA */}
      <section className="cta-band">
        <div className="container">
          <div className="cta-inner">
            <div>
              <h2>{t.ctaTitle}</h2>
              <p>{t.ctaSub}</p>
            </div>
            <Link to={start} className="btn btn-primary btn-lg">{t.ctaBtn}</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
