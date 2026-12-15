import React from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";

const FEATURES = ["f1", "f2", "f3", "f4", "f5", "f6"];
const ICONS = { f1: "✍️", f2: "🎯", f3: "✂️", f4: "🎬", f5: "अ", f6: "🔒" };

export default function Home() {
  const { t, user } = useApp();
  const start = user ? "/account" : "/signup";
  return (
    <main>
      <section className="hero">
        <div className="container hero-in">
          <div>
            <span className="badge">{t.heroBadge}</span>
            <h1>{t.heroTitle}</h1>
            <p className="lead">{t.heroText}</p>
            <div className="hero-cta">
              <Link to={start} className="btn btn-primary btn-lg">{t.heroCta}</Link>
              <a href="#how" className="btn btn-ghost btn-lg">{t.heroSecondary}</a>
            </div>
          </div>
          <div className="phone" aria-hidden="true">
            <div className="phone-screen">
              <div className="card-demo">मुंडेश्वरी मंदिर</div>
              <div className="card-demo small">बिहार का सबसे पुराना मंदिर</div>
              <div className="bar"><span /></div>
            </div>
          </div>
        </div>
      </section>

      <section id="features" className="section">
        <div className="container">
          <h2 className="section-title">{t.featuresTitle}</h2>
          <div className="grid">
            {FEATURES.map((k) => (
              <article key={k} className="feature">
                <div className="icon" aria-hidden="true">{ICONS[k]}</div>
                <h3>{t[k + "t"]}</h3>
                <p className="muted">{t[k + "d"]}</p>
              </article>
            ))}
          </div>
        </div>
      </section>

      <section id="how" className="section alt">
        <div className="container">
          <h2 className="section-title">{t.howTitle}</h2>
          <ol className="steps">
            {["s1", "s2", "s3"].map((k, i) => (
              <li key={k}><span className="num">{i + 1}</span><div><h3>{t[k + "t"]}</h3><p className="muted">{t[k + "d"]}</p></div></li>
            ))}
          </ol>
        </div>
      </section>

      <section id="privacy" className="section">
        <div className="container narrow">
          <h2 className="section-title">{t.privacyTitle}</h2>
          <p className="lead center">{t.privacyText}</p>
        </div>
      </section>

      <section className="cta">
        <div className="container center">
          <h2>{t.ctaTitle}</h2>
          <Link to={start} className="btn btn-light btn-lg">{t.ctaBtn}</Link>
        </div>
      </section>
    </main>
  );
}
