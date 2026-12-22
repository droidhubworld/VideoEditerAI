import React, { useEffect, useState } from "react";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { CONTACT_EMAIL, LEGAL } from "../i18n/legal.js";
import LegalHeader from "../components/LegalHeader.jsx";

/** Safely turns inline https:// URLs and "Label: detail" lead-ins into clean React nodes (zero raw HTML). */
function renderRichText(text) {
  const urlMatch = text.match(/^(.*?)(https:\/\/[^\s]+)(.*)$/);
  if (urlMatch) {
    const [, before, url, after] = urlMatch;
    return (
      <>
        {before}
        <a href={url} target="_blank" rel="noopener noreferrer" className="lgl-ext-link">
          {url}
        </a>
        {after}
      </>
    );
  }
  const colonIdx = text.indexOf(":");
  if (colonIdx > 0 && colonIdx <= 34) {
    const lead = text.slice(0, colonIdx);
    const rest = text.slice(colonIdx + 1);
    return (
      <>
        <strong>{lead}:</strong>
        {rest}
      </>
    );
  }
  return text;
}

/** Privacy Policy and Terms of Use rendered inside the cohesive Dark Pro Trust Center layout. */
export default function Legal({ page }) {
  const { lang } = useApp();
  const l = LEGAL[lang];
  const doc = l[page];
  const isHi = lang === "hi";
  const [activeIdx, setActiveIdx] = useState(0);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    document.title = `${doc.title} · JugnuClip`;
    setActiveIdx(0);
  }, [doc.title, page]);

  useEffect(() => {
    const els = doc.sections
      .map((_, idx) => document.getElementById(`sec-${page}-${idx}`))
      .filter(Boolean);
    if (!els.length || typeof IntersectionObserver === "undefined") return;

    const obs = new IntersectionObserver(
      (entries) => {
        const visible = entries.find((e) => e.isIntersecting);
        if (visible) {
          const idNum = Number(visible.target.id.split("-").pop());
          if (!Number.isNaN(idNum)) setActiveIdx(idNum);
        }
      },
      { rootMargin: "-20% 0px -65% 0px", threshold: 0.01 }
    );
    els.forEach((el) => obs.observe(el));
    return () => obs.disconnect();
  }, [doc.sections, page]);

  const jumpTo = (idx) => {
    setActiveIdx(idx);
    const el = document.getElementById(`sec-${page}-${idx}`);
    if (el) el.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  const copyEmail = () => {
    if (navigator.clipboard?.writeText) {
      navigator.clipboard
        .writeText(CONTACT_EMAIL)
        .then(() => {
          setCopied(true);
          window.setTimeout(() => setCopied(false), 1600);
        })
        .catch(() => {});
    }
  };

  return (
    <main className="page-enter">
      <LegalHeader
        active={page}
        lang={lang}
        title={doc.title}
        intro={doc.intro}
        updated={l.updated}
      />

      <section className="section">
        <div className="container">
          <div className="lgl-layout">
            {/* Sticky Left Table of Contents */}
            <aside className="lgl-sidebar" aria-label={isHi ? "अनुक्रमणिका" : "Table of contents"}>
              <div className="lgl-toc-card">
                <div className="lgl-toc-head mono">
                  {isHi ? "इस पेज पर" : "On This Page"} · {doc.sections.length}
                </div>
                <nav className="lgl-toc-list">
                  {doc.sections.map(([heading], idx) => (
                    <button
                      key={heading}
                      type="button"
                      className={"lgl-toc-item" + (activeIdx === idx ? " active" : "")}
                      onClick={() => jumpTo(idx)}
                    >
                      <span className="mono">{String(idx + 1).padStart(2, "0")}</span>
                      <span>{heading}</span>
                    </button>
                  ))}
                </nav>
              </div>

              <div className="lgl-aside-card">
                <span className="mono lgl-aside-kicker">{l.contact}</span>
                <strong>JugnuClip · Eduversam</strong>
                <a href={`mailto:${CONTACT_EMAIL}`} className="mono lgl-email-link">
                  {CONTACT_EMAIL}
                </a>
                <div className="lgl-aside-actions">
                  <button type="button" className="btn btn-subtle btn-sm" onClick={copyEmail}>
                    {copied
                      ? (isHi ? "कॉपी हो गया" : "Copied")
                      : (isHi ? "ईमेल कॉपी करें" : "Copy Email")}
                  </button>
                  <button
                    type="button"
                    className="btn btn-subtle btn-sm"
                    onClick={() => window.print()}
                  >
                    {isHi ? "प्रिंट करें" : "Print"}
                  </button>
                </div>
              </div>
            </aside>

            {/* Right Structured Legal Sections */}
            <div className="lgl-content">
              {doc.sections.map(([heading, ...items], idx) => (
                <article
                  key={heading}
                  id={`sec-${page}-${idx}`}
                  className="lgl-section-card"
                >
                  <header className="lgl-sec-head">
                    <span className="mono lgl-sec-num">
                      {String(idx + 1).padStart(2, "0")}
                    </span>
                    <h2>{heading}</h2>
                  </header>

                  {items.length === 1 ? (
                    <p className="lgl-sec-body">{renderRichText(items[0])}</p>
                  ) : (
                    <ul className="lgl-sec-list">
                      {items.map((item) => (
                        <li key={item}>{renderRichText(item)}</li>
                      ))}
                    </ul>
                  )}
                </article>
              ))}

              {/* Cross-Navigation Footer Card */}
              <div className="lgl-footer-card">
                <div>
                  <span className="mono lgl-aside-kicker">{isHi ? "आगे पढ़ें" : "Related Policies"}</span>
                  <h3>
                    {page === "privacy"
                      ? (isHi ? "इस्तेमाल की शर्तें और खाता नियंत्रण" : "Terms & Account Controls")
                      : (isHi ? "निजता नीति और खाता नियंत्रण" : "Privacy & Account Controls")}
                  </h3>
                  <p className="muted">
                    {isHi
                      ? "हमारा डेटा उपयोग जानें या कभी भी अपना खाता और उससे जुड़ी जानकारी तुरंत हटाएँ।"
                      : "Review how data stays on your device or permanently delete your account at any time."}
                  </p>
                </div>
                <div className="lgl-footer-btns">
                  <Link
                    to={page === "privacy" ? "/terms" : "/privacy"}
                    className="btn btn-subtle"
                  >
                    {page === "privacy" ? l.terms.title : l.privacy.title}
                  </Link>
                  <Link to="/delete-account" className="btn btn-primary">
                    {l.del.title}
                  </Link>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>
    </main>
  );
}
