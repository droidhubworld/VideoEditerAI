import React from "react";
import { useApp } from "./AppContext.jsx";
import { DOWNLOADS } from "../config/downloads.js";
import { DOWNLOAD_COPY } from "../i18n/download.js";

/** Ek platform ("android" | "mac") ka download button. Link config/downloads.js me na ho to "Coming soon" likha dikhta hai. */
export default function DownloadButton({ platform, primary = false }) {
  const { lang } = useApp();
  const c = DOWNLOAD_COPY[lang];
  const url = DOWNLOADS[platform];
  if (!url) return <span className="dl-soon">{c.soon[platform]}</span>;
  return (
    <a href={url} target="_blank" rel="noopener noreferrer" className={"btn btn-lg " + (primary ? "btn-primary" : "btn-subtle")}>
      {c.get[platform]}
    </a>
  );
}
