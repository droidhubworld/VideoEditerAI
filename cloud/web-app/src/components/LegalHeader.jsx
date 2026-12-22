import React from "react";
import { Link } from "./Router.jsx";
import { CONTACT_EMAIL, LEGAL } from "../i18n/legal.js";
import glassBackdropImg from "../assets/images/bg_studio_glass.webp";

export default function LegalHeader({ active, lang, title, intro, updated }) {
  const l = LEGAL[lang];
  const isHi = lang === "hi";

  const tabs = [
    { id: "privacy", to: "/privacy", label: l.privacy.title },
    { id: "terms", to: "/terms", label: l.terms.title },
    { id: "delete", to: "/delete-account", label: l.del.title },
  ];

  const stats = isHi
    ? [
        { value: "100%", label: "वीडियो डिवाइस पर प्रोसेस" },
        { value: "0", label: "क्लाउड वीडियो अपलोड" },
        { value: "7 Days", label: "डिफ़ॉल्ट क्रैश लॉग रिटेंशन" },
        { value: CONTACT_EMAIL, label: "सीधा सपोर्ट ईमेल", mono: true },
      ]
    : [
        { value: "100%", label: "Local-First Video Processing" },
        { value: "0", label: "Cloud Video Uploads" },
        { value: "7 Days", label: "Default Crash Log Retention" },
        { value: CONTACT_EMAIL, label: "Direct Privacy & Support", mono: true },
      ];

  return (
    <>
      <section className="page-hero compact">
        <div className="cinema-bg" aria-hidden="true">
          <img src={glassBackdropImg} alt="" className="cinema-bg-img static-soft" />
          <div className="cinema-scrim glass-scrim" />
        </div>
        <div className="container page-hero-in">
          <div className="section-kicker">
            {isHi ? "JugnuClip · ट्रस्ट और लीगल सेंटर" : "JugnuClip · Trust & Legal Center"}
          </div>
          <h1>{title}</h1>
          <p className="lead cinema-lead">{intro}</p>

          <div className="lgl-tabs-row">
            <nav className="lgl-tabs" aria-label={isHi ? "लीगल दस्तावेज़" : "Legal documents"}>
              {tabs.map((tab) => (
                <Link
                  key={tab.id}
                  to={tab.to}
                  className={"lgl-tab" + (active === tab.id ? " active" : "")}
                >
                  {tab.label}
                </Link>
              ))}
            </nav>
            {updated && <span className="mono lgl-updated">{updated}</span>}
          </div>
        </div>
      </section>

      <section className="specs-band" aria-label={isHi ? "डेटा सुरक्षा सारांश" : "Data safety summary"}>
        <div className="container">
          <div className="specs-strip">
            {stats.map((st) => (
              <div className="spec-cell" key={st.label}>
                <div
                  className={"spec-val" + (st.mono ? " mono lgl-stat-email" : "")}
                  style={{ color: st.mono ? "var(--cyan)" : "var(--accent)" }}
                >
                  {st.value}
                </div>
                <div className="spec-label">{st.label}</div>
              </div>
            ))}
          </div>
        </div>
      </section>
    </>
  );
}
