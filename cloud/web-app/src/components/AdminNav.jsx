import React, { useEffect, useRef } from "react";
import { useApp } from "./AppContext.jsx";
import { Link } from "./Router.jsx";
import "../styles/adminNav.css";

/** Maalik ke har page par upar wala menu. Chhoti screen par khisakta hai; khula page hamesha dikhe. */
export default function AdminNav({ route }) {
  const { t } = useApp(); const a = t.admin; const bar = useRef(null);
  const items = [["/admin", a.navHome, "sun"], ["/admin/users", a.usersTitle, "leaf"], ["/admin/guide", "App guide", "sky"], ["/admin/wireframes", a.wireLink, "plum"], ["/admin/bugs", a.bugsLink, "rose"], ["/admin/looks", "Reel log", "leaf"], ["/admin/editor-logs", a.elog.link, "sky"], ["/admin/scripts", "Scripts", "plum"], ["/admin/test-docs", a.tdoc.link, "sand"], ["/admin/roadmap", "Roadmap", "sun"], ["/admin/ads", a.adsLink, "rose"]];
  const here = route === "/admin/user" ? "/admin/users" : route;
  useEffect(() => { const on = bar.current?.querySelector(".on"); if (on) bar.current.scrollLeft = on.offsetLeft - 60; }, [here]);
  return <nav className="an" aria-label={a.title}><div className="container" ref={bar}>{items.map(([to, name, c]) => <Link key={to} to={to} className={c + (to === here ? " on" : "")} aria-current={to === here ? "page" : undefined}>{name}</Link>)}</div></nav>;
}
