import React from "react";
import { useApp } from "./AppContext.jsx";

export default function Footer() {
  const { t } = useApp();
  return <footer className="footer"><div className="container">{t.footer}</div></footer>;
}
