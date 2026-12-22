import React from "react";
import { useApp } from "./AppContext.jsx";

/** Hindi / English badalne ka button. `short` = header ke liye chhota naam. */
export default function LangToggle({ short = false }) {
  const { t, lang, setLang } = useApp();
  return (
    <button type="button" className={"lang-toggle" + (short ? " short" : "")} onClick={() => setLang(lang === "en" ? "hi" : "en")}
      aria-label={lang === "en" ? "हिंदी में बदलें (switch to Hindi)" : "Switch language to English"}>
      {short ? (lang === "en" ? "हिंदी" : "EN") : t.langSwitch}
    </button>
  );
}
