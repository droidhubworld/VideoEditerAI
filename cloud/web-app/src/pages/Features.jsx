import React, { useEffect } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { PAGES_COPY } from "../i18n/pages.js";

import opticsBackdropImg from "../assets/images/bg_optics_macro.webp";
import templeReelImg from "../assets/images/reel_temple_mundeshwari.webp";
import cityReelImg from "../assets/images/reel_portrait_city.webp";
import hostReelImg from "../assets/images/reel_portrait_studio.webp";
import desktopShot from "../assets/app/desktop-editor.webp";

const CHAPTER_IMAGES = [templeReelImg, cityReelImg, hostReelImg, desktopShot];

export default function Features() {
  const { lang, t, user } = useApp();
  const c = PAGES_COPY[lang].featuresPage;
  const start = user ? "/account" : "/signup";

  useEffect(() => {
    document.title = `${PAGES_COPY[lang].nav.features} · JugnuClip`;
  }, [lang]);

  return (
    <main className="page-enter">
      {/* Full-Bleed Page Hero */}
      <section className="page-hero">
        <div className="cinema-bg" aria-hidden="true">
          <img src={opticsBackdropImg} alt="" className="cinema-bg-img drift-hero" />
          <div className="cinema-scrim optics-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">{c.kicker}</div>
          <h1>{c.title}</h1>
          <p className="lead cinema-lead">{c.sub}</p>
          <div className="hero-cta">
            <Link to={start} className="btn btn-primary btn-lg">{t.heroCta}</Link>
            <Link to="/platforms" className="link-quiet">{c.explorePlatforms}</Link>
          </div>
        </div>
      </section>

      {/* Deep-Dive Editorial Feature Chapters */}
      <section className="section">
        <div className="container chapters-wrap">
          {c.sections.map((sec, idx) => (
            <article key={sec.num} className={"chapter-row" + (idx % 2 === 1 ? " reverse" : "")}>
              <div className="chapter-copy">
                <div className="bento-num">{sec.num}</div>
                <h2>{sec.title}</h2>
                <p className="chapter-body">{sec.body}</p>
                <ul className="platform-points">
                  {sec.bullets.map((b) => <li key={b}>{b}</li>)}
                </ul>
                <div className="chapter-meta">{sec.meta}</div>
              </div>
              <div className={"chapter-media" + (CHAPTER_IMAGES[idx] === desktopShot ? " shot" : "")}>
                <img src={CHAPTER_IMAGES[idx]} alt={sec.title} loading={idx ? "lazy" : undefined} decoding="async" />
              </div>
            </article>
          ))}
        </div>
      </section>

      {/* Closing CTA */}
      <section className="cta-band">
        <div className="container">
          <div className="cta-inner">
            <div>
              <h2>{c.ctaTitle}</h2>
              <p>{c.ctaSub}</p>
            </div>
            <Link to="/platforms" className="btn btn-primary btn-lg">{c.ctaBtn}</Link>
          </div>
        </div>
      </section>
    </main>
  );
}
