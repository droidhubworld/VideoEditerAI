import React, { useEffect } from "react";
import { useApp } from "../components/AppContext.jsx";
import { LEGAL, CONTACT_EMAIL } from "../i18n/legal.js";

/** Privacy policy aur Terms of use. `page` = "privacy" | "terms". Matn i18n/legal.js me. */
export default function Legal({ page }) {
  const { lang } = useApp();
  const l = LEGAL[lang];
  const doc = l[page];
  useEffect(() => { document.title = `${doc.title} · JugnuClip`; }, [doc.title]);
  return (
    <main className="container legal">
      <h1>{doc.title}</h1>
      <p className="muted">{l.updated}</p>
      <p>{doc.intro}</p>
      {doc.sections.map(([heading, ...items]) => (
        <section key={heading}>
          <h2>{heading}</h2>
          {items.length === 1 ? <p>{items[0]}</p> : <ul>{items.map((x) => <li key={x}>{x}</li>)}</ul>}
        </section>
      ))}
      <h2>{l.contact}</h2>
      <p>JugnuClip · Eduversam · <a href={`mailto:${CONTACT_EMAIL}`}>{CONTACT_EMAIL}</a></p>
    </main>
  );
}
