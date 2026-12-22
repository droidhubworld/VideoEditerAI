import React, { useEffect } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import Steps from "../components/Steps.jsx";
import DownloadButton from "../components/DownloadButton.jsx";
import { DOWNLOADS } from "../config/downloads.js";
import { DOWNLOAD_COPY } from "../i18n/download.js";

import heroBackdropImg from "../assets/images/bg_hero_projection.webp";

/** Download page: dono app ke button, zarooratein, aur khate se pehli reel tak ke teen kadam. */
export default function Download() {
  const { lang, t, user } = useApp();
  const c = DOWNLOAD_COPY[lang];
  const anySoon = c.cards.some((card) => !DOWNLOADS[card.id]);

  useEffect(() => { document.title = `${c.title} · JugnuClip`; }, [c.title]);

  return (
    <main className="page-enter">
      <section className="page-hero compact">
        <div className="cinema-bg" aria-hidden="true">
          <img src={heroBackdropImg} alt="" className="cinema-bg-img drift-hero" />
          <div className="cinema-scrim hero-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">{c.kicker}</div>
          <h1>{c.heading}</h1>
          <p className="lead cinema-lead">{c.sub}</p>
        </div>
      </section>

      <section className="section">
        <div className="container">
          <div className="dl-grid">
            {c.cards.map((card) => (
              <article key={card.id} className="dl-card">
                <div className="platform-meta">{card.meta}</div>
                <h2>{card.name}</h2>
                <ul className="platform-points">
                  {card.points.map((p) => <li key={p}>{p}</li>)}
                </ul>
                <DownloadButton platform={card.id} primary />
              </article>
            ))}
          </div>
          {anySoon && !user && (
            <div className="dl-note">
              <p>{c.soonNote}</p>
              <Link to="/signup" className="btn btn-primary btn-lg">{t.heroCta}</Link>
            </div>
          )}
        </div>
      </section>

      <section className="section section-alt">
        <div className="container">
          <div className="section-kicker">{t.howKicker}</div>
          <h2 className="section-title dl-steps-title">{t.howTitle}</h2>
          <Steps />
        </div>
      </section>
    </main>
  );
}
