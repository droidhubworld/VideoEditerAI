import React, { useEffect, useState } from "react";
import { Link } from "./Router.jsx";
import { useApp } from "./AppContext.jsx";
import AppVideo from "./AppVideo.jsx";

import backdropImg from "../assets/images/bg_hero_projection.webp";
import desktopVideo from "../assets/app/desktop-play.mp4";
import desktopPoster from "../assets/app/desktop-play.webp";
import phoneVideo from "../assets/app/phone-play.mp4";
import phonePoster from "../assets/app/phone-play.webp";
import phoneShot from "../assets/app/phone-editor.webp";

const SMALL = "(max-width: 640px)";

/** Home ka pehla hissa: ek baat, Download button, aur asli app chalta hua. Phone par sirf phone wala video utarta hai. */
export default function Hero({ start }) {
  const { t } = useApp();
  const [small, setSmall] = useState(() => window.matchMedia(SMALL).matches);

  useEffect(() => {
    const mq = window.matchMedia(SMALL);
    const on = (e) => setSmall(e.matches);
    mq.addEventListener("change", on);
    return () => mq.removeEventListener("change", on);
  }, []);

  return (
    <section className="app-hero">
      <div className="cinema-bg" aria-hidden="true">
        <img src={backdropImg} alt="" className="cinema-bg-img" />
        <div className="cinema-scrim hero-scrim" />
      </div>
      <div className="container app-hero-in">
        <div className="app-hero-copy">
          <div className="hero-meta">{t.heroMeta}</div>
          <h1 className="cinema-title">{t.heroTitle}</h1>
          <p className="lead cinema-lead">{t.heroText}</p>
          <div className="hero-cta">
            <Link to="/download" className="btn btn-primary btn-lg">{t.heroDownload}</Link>
            <Link to={start} className="link-quiet">{t.heroCta}</Link>
          </div>
        </div>
        <div className="app-hero-visual">
          {small ? (
            <AppVideo key="phone" src={phoneVideo} poster={phonePoster} label={t.phoneVideoAlt} width={480} height={1032} className="phone" />
          ) : (
            <>
              <AppVideo key="desktop" src={desktopVideo} poster={desktopPoster} label={t.deskVideoAlt} width={1440} height={900} className="desk" />
              <img src={phoneShot} alt={t.phoneShotAlt} width={640} height={1376} className="app-hero-phone" />
            </>
          )}
        </div>
      </div>
    </section>
  );
}
