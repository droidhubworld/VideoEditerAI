import React, { useEffect, useState } from "react";
import { api } from "../api/client.js";
import { Link } from "../components/Router.jsx";
import { useApp } from "../components/AppContext.jsx";
import { useConfirm } from "../components/Confirm.jsx";
import { CONTACT_EMAIL, LEGAL } from "../i18n/legal.js";
import LegalHeader from "../components/LegalHeader.jsx";

/** Play Store compliant public account deletion page (/delete-account) in cohesive Dark Pro Trust Center layout. */
export default function DeleteAccount() {
  const { t, lang, user, setUser } = useApp();
  const l = LEGAL[lang].del;
  const isHi = lang === "hi";
  const confirm = useConfirm();
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    document.title = `${l.title} · JugnuClip`;
  }, [l.title]);

  async function submit(e) {
    e.preventDefault();
    if (
      !(await confirm({
        title: l.confirmTitle,
        message: l.confirmText,
        detail: user.email,
        confirmText: l.button,
        tone: "danger",
        icon: "🗑️",
      }))
    )
      return;
    setBusy(true);
    setError(null);
    try {
      await api.deleteAccount(password, user.csrf);
      setDone(true);
      setUser(null);
    } catch (err) {
      setError(err.status ? err.code : "network");
    } finally {
      setBusy(false);
    }
  }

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

  const dataCards = [
    {
      badge: isHi ? "तुरंत मिटता है" : "Deleted Immediately",
      tone: "danger",
      text: l.what[0],
    },
    {
      badge: isHi ? "खाते से अलग" : "Not Linked / Auto-Expire",
      tone: "neutral",
      text: l.what[1],
    },
    {
      badge: isHi ? "डिवाइस पर सुरक्षित" : "Stays On Your Device",
      tone: "safe",
      text: l.what[2],
    },
  ];

  return (
    <main className="page-enter">
      <LegalHeader
        active="delete"
        lang={lang}
        title={l.title}
        intro={l.intro}
        updated={LEGAL[lang].updated}
      />

      <section className="section">
        <div className="container lgl-del-stack">
          {/* 1. 3-Step Visual Process */}
          <div>
            <div className="section-kicker">{isHi ? "प्रक्रिया" : "3-Step Process"}</div>
            <h2 className="section-title lgl-del-h2">{l.howTitle}</h2>
            <ol className="lgl-steps-grid">
              {l.how.map((step, idx) => (
                <li key={step} className="lgl-step-card">
                  <span className="mono lgl-sec-num">{`0${idx + 1}`}</span>
                  <p>{step}</p>
                </li>
              ))}
            </ol>
          </div>

          {/* 2. Data Impact Breakdown */}
          <div>
            <div className="section-kicker">{isHi ? "डेटा प्रभाव" : "Data Breakdown"}</div>
            <h2 className="section-title lgl-del-h2">{l.whatTitle}</h2>
            <div className="lgl-impact-grid">
              {dataCards.map((card) => (
                <article key={card.badge} className={`lgl-impact-card ${card.tone}`}>
                  <span className="mono lgl-impact-tag">{card.badge}</span>
                  <p>{card.text}</p>
                </article>
              ))}
            </div>
          </div>

          {/* 3. Interactive Danger Zone + Email Support Split */}
          <div className="lgl-action-split">
            <div className="lgl-danger-card">
              <div className="lgl-danger-head">
                <span className="mono lgl-impact-tag danger">
                  {isHi ? "स्थायी कार्रवाई" : "Permanent Action"}
                </span>
                <h3>{l.title}</h3>
                <p className="muted">{l.confirmText}</p>
              </div>

              {done && (
                <div className="lgl-done-box" role="status">
                  <strong>{l.done}</strong>
                  <Link to="/" className="btn btn-subtle btn-sm">
                    {isHi ? "होम पर लौटें" : "Back to Home"}
                  </Link>
                </div>
              )}

              {!done && !user && (
                <div className="lgl-login-prompt">
                  <p className="muted" style={{ margin: 0 }}>
                    {isHi
                      ? "अपना खाता सत्यापित करके तुरंत मिटाने के लिए पहले लॉगिन करें।"
                      : "Sign in with your account email and password to verify ownership and delete immediately."}
                  </p>
                  <Link to="/login" className="btn btn-primary btn-lg">
                    {l.loginFirst}
                  </Link>
                </div>
              )}

              {!done && user && (
                <form className="lgl-del-form" onSubmit={submit}>
                  <div className="lgl-user-pill mono">
                    <span>{isHi ? "साइन इन:" : "Signed in:"}</span>
                    <strong>{user.email}</strong>
                  </div>
                  {error && (
                    <div className="alert" role="alert">
                      {t.errors[error] || t.errors.badRequest}
                    </div>
                  )}
                  <label htmlFor="dp">{t.password}</label>
                  <input
                    id="dp"
                    type="password"
                    required
                    autoComplete="current-password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                  />
                  <button className="btn btn-danger btn-block btn-lg" disabled={busy}>
                    {busy ? t.working : l.button}
                  </button>
                </form>
              )}
            </div>

            <aside className="lgl-aside-card lgl-help-card">
              <span className="mono lgl-aside-kicker">{isHi ? "वैकल्पिक तरीका" : "Email Assistance"}</span>
              <h3>{isHi ? "लॉगिन नहीं हो पा रहा?" : "Locked out of your account?"}</h3>
              <p className="muted">{l.byMail}</p>
              <a href={`mailto:${CONTACT_EMAIL}`} className="mono lgl-email-link">
                {CONTACT_EMAIL}
              </a>
              <div className="lgl-aside-actions">
                <button type="button" className="btn btn-subtle btn-sm" onClick={copyEmail}>
                  {copied
                    ? (isHi ? "कॉपी हो गया" : "Copied")
                    : (isHi ? "ईमेल कॉपी करें" : "Copy Email")}
                </button>
                <Link to="/privacy" className="btn btn-subtle btn-sm">
                  {LEGAL[lang].privacy.title}
                </Link>
              </div>
            </aside>
          </div>
        </div>
      </section>
    </main>
  );
}
