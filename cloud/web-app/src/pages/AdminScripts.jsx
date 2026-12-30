import React, { useEffect, useMemo, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import "../styles/dash.css";
import "../styles/scripts.css";

const UI = {
  hi: { title: "Scripts", sub: "App की हर script क्या करती है और कैसे चलानी है। ये website से नहीं, इसी Mac के Terminal में चलती हैं।", first: "पहले एक बार project folder में जाएँ, फिर नीचे की कोई भी line चिपकाएँ", find: "खोजें: tutorial, जाँच, phone, icon…", when: "कब", out: "नतीजा", time: "समय", needs: "ज़रूरी", warn: "ध्यान दें", copy: "Copy", copied: "Copy हुआ", none: "इस शब्द से कोई script नहीं मिली।", auto: "यह ख़ुद चलती है।" },
  en: { title: "Scripts", sub: "What every script does and how to run it. They run in Terminal on this Mac, not from the website.", first: "Go to the project folder once, then paste any line below", find: "Search: tutorial, check, phone, icon…", when: "When", out: "Result", time: "Time", needs: "Needs", warn: "Careful", copy: "Copy", copied: "Copied", none: "No script matches that.", auto: "Runs by itself." },
};
const HOME = "cd /Volumes/MyExternalDrive/Projects/VideoMaker";

function Cmd({ cmd, label, u }) {
  const [ok, setOk] = useState(false);
  const copy = async () => { try { await navigator.clipboard.writeText(cmd); setOk(true); setTimeout(() => setOk(false), 1600); } catch { /* browser ne roka: chunkar copy ho sakta hai */ } };
  return <div className="sc-cmd">{label && <span>{label}</span>}<div><code>{cmd}</code><button type="button" onClick={copy} aria-label={`${u.copy}: ${cmd}`}>{ok ? u.copied : u.copy}</button></div></div>;
}

/** Maalik: app ki saari scripts, kya karti hain aur kaise chalani hain. Soochi `scripts/scripts_page.py` se. */
export default function AdminScripts() {
  const { lang, t } = useApp(); const { navigate } = useRouter(); const l = lang === "hi" ? "hi" : "en"; const u = UI[l];
  const [d, setD] = useState(null); const [q, setQ] = useState(""); const [error, setError] = useState(null);
  useEffect(() => { adminApi.scripts().then(setD).catch((e) => (e.status === 401 ? navigate("/admin/login") : setError(e.status ? e.code : "network"))); }, [navigate]);
  const hit = useMemo(() => { const w = q.toLowerCase().split(/\s+/).filter(Boolean); return (d?.scripts || []).filter((s) => { const x = JSON.stringify(s).toLowerCase(); return w.every((k) => x.includes(k)); }); }, [d, q]);
  return (
    <main className="admin dash sc">
      <h1>{u.title}</h1><p className="sc-sub">{u.sub}</p>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      {d && <>
        <div className="sc-first"><Cmd cmd={HOME} label={u.first} u={u} /></div>
        <input className="sc-find" type="search" value={q} placeholder={u.find} aria-label={u.find} onChange={(e) => setQ(e.target.value)} />
        <nav className="sc-jump" aria-label={u.title}>{d.groups.filter((g) => hit.some((s) => s.group === g.id)).map((g) => <a key={g.id} href={"#sc-" + g.id} style={{ background: g.color }} onClick={(e) => { e.preventDefault(); document.getElementById("sc-" + g.id)?.scrollIntoView({ behavior: "smooth" }); }}>{g.title[l]}<b>{hit.filter((s) => s.group === g.id).length}</b></a>)}</nav>
        {hit.length === 0 && <p className="sc-none">{u.none}</p>}
        {d.groups.map((g) => { const list = hit.filter((s) => s.group === g.id); return list.length > 0 && (
          <section key={g.id} id={"sc-" + g.id} style={{ "--c": g.color }}><header><h2>{g.title[l]}</h2><p>{g.about[l]}</p></header>
            <div className="sc-grid">{list.map((s) => <article key={s.file + s.name[l]}>
              <h3>{s.name[l]}</h3><small className="sc-file">{s.file}</small><p>{s.what[l]}</p>
              <dl><dt>{u.when}</dt><dd>{s.use[l]}</dd>{["out", "time", "needs"].map((k) => s[k] && <React.Fragment key={k}><dt>{u[k]}</dt><dd>{s[k][l]}</dd></React.Fragment>)}</dl>
              {s.cmds.map((c) => <Cmd key={c.cmd} cmd={c.cmd} label={c.label[l]} u={u} />)}{s.cmds.length === 0 && <p className="sc-auto">{u.auto}</p>}
              {s.warn && <p className="sc-warn"><b>{u.warn}:</b> {s.warn[l]}</p>}</article>)}</div></section>); })}
      </>}
    </main>
  );
}
