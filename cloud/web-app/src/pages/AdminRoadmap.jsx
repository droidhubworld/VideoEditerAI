import React, { useCallback, useEffect, useRef, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { ListenButton, Player } from "../components/Listen.jsx";
import { useReader } from "../lib/useReader.js";
import "../styles/tests.css";
import "../styles/roadmap.css";

const UI = {
  hi: { title: "आगे का काम", sub: "App में क्या जोड़ना या सुधारना है, और कौन सा काम कहाँ तक पहुँचा।", back: "Admin", add: "नया काम जोड़ें", hearAll: "सब सुनें", find: "काम खोजें", area: "हिस्सा", allAreas: "सारे हिस्से", all: "सब", none: "यहाँ कोई काम नहीं।", loadFail: "सूची नहीं खुली।", retry: "फिर कोशिश करें",
    doing: "चल रहा है", next: "अगला", check: "जाँच बाक़ी", later: "बाद में", done: "हो गया", no: "नहीं करना", status: "हाल", first: "ज़रूरत", p1: "ज़रूरी", p2: "बीच की", p3: "रुक सकता है", note: "अपनी बात लिखें", mine: "आपका जोड़ा हुआ", remove: "यह काम हटाएँ", sure: "यह काम सूची से हमेशा के लिए हट जाएगा। हटाएँ?",
    name: "काम का नाम", about: "छोटा विवरण", save: "जोड़ें", cancel: "रहने दें", saving: "सहेज रहे हैं…", saved: "सहेज लिया", failed: "सहेजा नहीं गया।", size: "अक्षर", smaller: "अक्षर छोटे करें", bigger: "अक्षर बड़े करें", sum: (d, n) => <>{n} में से <b>{d}</b> काम पूरे</> },
  en: { title: "Roadmap", sub: "What to add or improve in the app, and how far each item has come.", back: "Admin", add: "Add an item", hearAll: "Listen to all", find: "Find an item", area: "Area", allAreas: "All areas", all: "All", none: "Nothing here.", loadFail: "The list did not load.", retry: "Try again",
    doing: "In progress", next: "Next", check: "To verify", later: "Later", done: "Done", no: "Won't do", status: "Status", first: "Priority", p1: "High", p2: "Medium", p3: "Can wait", note: "Your note", mine: "Added by you", remove: "Remove this item", sure: "This item will be removed from the list for good. Remove it?",
    name: "Name", about: "Short description", save: "Add", cancel: "Cancel", saving: "Saving…", saved: "Saved", failed: "Not saved.", size: "Text", smaller: "Smaller text", bigger: "Bigger text", sum: (d, n) => <><b>{d}</b> of {n} done</> },
};
const ORDER = ["doing", "next", "check", "later", "done", "no"];
const SIZES = [0.85, 1, 1.15, 1.3, 1.5, 1.75];
const keep = { get: (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* band browser */ } } };

/** Admin: aage ka kaam. Har kaam ka chhota vivaran, haal, zaroorat aur maalik ki baat; apna kaam bhi jud sakta hai. */
export default function AdminRoadmap() {
  const { lang } = useApp(); const { navigate } = useRouter(); const l = lang === "hi" ? "hi" : "en"; const u = UI[l];
  const [data, setData] = useState(null); const [fail, setFail] = useState(false); const [state, setState] = useState(""); const [show, setShow] = useState("all"); const [area, setArea] = useState(""); const [q, setQ] = useState(""); const [adding, setAdding] = useState(false);
  const [size, setSize] = useState(() => { const n = +keep.get("tdoc-size", 1); return n >= 0 && n < SIZES.length ? n : 1; });
  const resize = (d) => setSize((s) => { const n = Math.min(SIZES.length - 1, Math.max(0, s + d)); keep.set("tdoc-size", n); return n; });
  const now = useRef(null);   // haal ka sabse naya: ek ke turant baad doosra badlaav pehle wale ko na mitaye
  const fill = (d) => { now.current = d; setData(d); };
  const load = useCallback(() => { setFail(false); return adminApi.roadmap().then(fill).catch((e) => (e.status === 401 ? navigate("/admin/login") : setFail(true))); }, []); // eslint-disable-line
  useEffect(() => { load(); }, [load]);

  /* Ek ke baad ek bheja jata hai, taaki purana jawab naye ke upar na chadhe. */
  const line = useRef(Promise.resolve());
  const send = (work) => { setState("saving"); const p = line.current.then(async () => { const { csrf } = await adminApi.me(); return work(csrf); }); line.current = p.then(() => setState("saved"), (e) => { setState("failed"); if (e.status === 401) navigate("/admin/login"); else load(); }); return p; };
  const edit = (x, patch) => { const n = { ...now.current.items.find((i) => i.id === x.id), ...patch }; fill({ ...now.current, items: now.current.items.map((i) => (i.id === x.id ? n : i)) }); send((c) => adminApi.roadmapSave(x.id, { status: n.status, first: String(n.first), note: n.note }, c)).catch(() => {}); };
  const drop = (x) => { if (window.confirm(u.sure)) send((c) => adminApi.roadmapDelete(x.id, c)).then(load, () => {}); };

  const items = data?.items || []; const word = q.trim().toLowerCase();
  const near = items.filter((x) => (!area || x.area === area) && (!word || [x.name.hi, x.name.en, x.about.hi, x.about.en, x.note].join(" ").toLowerCase().includes(word)));
  const count = (s) => near.filter((x) => x.status === s).length; const real = items.filter((x) => x.status !== "no"); const done = real.filter((x) => x.status === "done").length;
  const groups = ORDER.filter((s) => show === "all" || show === s).map((s) => [s, near.filter((x) => x.status === s).sort((a, b) => a.first - b.first)]).filter(([, r]) => r.length);
  const reader = useReader(l); const said = reader.at?.id; const rows = groups.flatMap(([, r]) => r);
  const words = (x) => ({ id: x.id, name: x.name[l], text: `${x.name[l]}. ${x.about[l]} ${u.status}: ${u[x.status]}. ${x.note ? `${u.note}: ${x.note}` : ""}` });
  useEffect(() => { if (said) document.getElementById("rm-" + said)?.scrollIntoView({ block: "center" }); }, [said]);
  return (
    <main className="ts rm container" style={{ "--fs": SIZES[size] }}>
      <div className="ts-bar">
        <button className="ts-link" onClick={() => navigate("/admin")}>← {u.back}</button>
        <span className="ts-state" role="status">{state ? u[state] : ""}</span>
        <span className="ts-size" role="group" aria-label={u.size}><button onClick={() => resize(-1)} disabled={size === 0} aria-label={u.smaller}>A−</button><button onClick={() => resize(1)} disabled={size === SIZES.length - 1} aria-label={u.bigger}>A+</button></span>
      </div>
      {fail ? <p className="ts-none">{u.loadFail} <button className="ts-link" onClick={load}>{u.retry}</button></p> : !data ? <p className="ts-none">…</p> : <>
        <header className="ts-head">
          <div><h1>{u.title}</h1><p>{u.sub}</p></div>
          {!adding && <button className="ts-main" onClick={() => setAdding(true)}>＋ {u.add}</button>}
          <div className="ts-total">{u.sum(done, real.length)}<span className="ts-meter">{["done", "check", "doing"].map((s) => <i key={s} className={"r-" + s} style={{ width: `${(real.filter((x) => x.status === s).length / real.length) * 100}%` }} />)}</span></div>
        </header>
        {adding && <Add {...{ u, l, areas: data.areas }} onClose={() => setAdding(false)} onSave={(b) => send((c) => adminApi.roadmapAdd(b, c)).then(() => { setAdding(false); setShow("all"); setArea(""); setQ(""); return load(); })} />}
        <div className="ts-tools">
          <div className="ts-chips">{["all", ...ORDER].map((s) => (s === "all" || count(s) > 0 || show === s) && <button key={s} className={`r-${s}${show === s ? " on" : ""}`} aria-pressed={show === s} onClick={() => setShow(s)}>{u[s]} <b>{s === "all" ? near.length : count(s)}</b></button>)}</div>
          <select value={area} onChange={(e) => setArea(e.target.value)} aria-label={u.area}><option value="">{u.allAreas}</option>{data.areas.map((a) => <option key={a.id} value={a.id}>{a.name[l]}</option>)}</select>
          <input type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder={u.find} aria-label={u.find} />
        </div>
        {rows.length > 0 && !reader.open && <p className="rm-hear"><ListenButton l={l} label={`${u.hearAll} (${rows.length})`} onClick={() => reader.play(rows.map(words))} /></p>}
        {!groups.length && <p className="ts-none">{u.none}</p>}
        {groups.map(([s, rows]) => <section key={s} className={"ts-group r-" + s}><h2>{u[s]} <span>{rows.length}</span></h2><ul className="rm-list">{rows.map((x) => <Item key={x.id} {...{ x, u, l, edit, drop }} said={said === x.id} hear={() => reader.play([words(x)])} area={data.areas.find((a) => a.id === x.area)?.name[l]} />)}</ul></section>)}
        <div className="ls-dock"><Player r={reader} l={l} title={reader.at?.name} /></div>
      </>}
    </main>
  );
}

function Item({ x, u, l, edit, drop, area, said, hear }) {
  const [note, setNote] = useState(x.note); const [open, setOpen] = useState(false);
  const draft = useRef(null);   // sirf sach me likha hua; null = kuchh nahi badla
  const last = useRef(); last.current = () => { const v = draft.current; if (v === null) return; draft.current = null; edit(x, { note: v }); }; const flush = () => last.current();
  useEffect(() => { const t = setTimeout(flush, 700); return () => clearTimeout(t); }, [note]); // eslint-disable-line
  useEffect(() => () => last.current(), []);   // haal badalne par pankti doosre samooh me jati hai: likha hua na chhoote
  return (
    <li id={"rm-" + x.id} className={"r-" + x.status + (said ? " said" : "")}>
      <div className="rm-text"><strong>{x.name[l]}</strong><p>{x.about[l]}</p><small>{area}{x.point && ` · V13 #${x.point}`}{x.own && ` · ${u.mine}`}</small>{!open && x.note && <em>{x.note}</em>}
        {open ? <label className="ts-note">{u.note}<textarea rows="2" maxLength="2000" autoFocus value={note} onChange={(e) => { draft.current = e.target.value; setNote(e.target.value); }} onBlur={() => { flush(); setOpen(false); }} /></label>
          : <><ListenButton small l={l} onClick={hear} /><button className="ts-link" onClick={() => { setNote(x.note); setOpen(true); }}>✎ {u.note}</button></>}
        {x.own && <button className="ts-link rm-del" onClick={() => drop(x)}>{u.remove}</button>}
      </div>
      <div className="rm-set">
        <label>{u.status}<select className="rm-status" value={x.status} onChange={(e) => edit(x, { status: e.target.value })}>{ORDER.map((s) => <option key={s} value={s}>{u[s]}</option>)}</select></label>
        <label>{u.first}<select value={x.first} onChange={(e) => edit(x, { first: +e.target.value })}>{[1, 2, 3].map((p) => <option key={p} value={p}>{u["p" + p]}</option>)}</select></label>
      </div>
    </li>
  );
}

function Add({ u, l, areas, onClose, onSave }) {
  const [b, setB] = useState({ name: "", about: "", area: areas[0].id, first: "2" }); const [busy, setBusy] = useState(false); const set = (k) => (e) => setB({ ...b, [k]: e.target.value });
  const go = async (e) => { e.preventDefault(); setBusy(true); try { await onSave(b); } catch { setBusy(false); } };
  return (
    <form className="rm-add" onSubmit={go}>
      <label>{u.name}<input autoFocus required maxLength="120" value={b.name} onChange={set("name")} /></label>
      <label>{u.about}<textarea rows="2" maxLength="600" value={b.about} onChange={set("about")} /></label>
      <div><label>{u.area}<select value={b.area} onChange={set("area")}>{areas.map((a) => <option key={a.id} value={a.id}>{a.name[l]}</option>)}</select></label><label>{u.first}<select value={b.first} onChange={set("first")}>{["1", "2", "3"].map((p) => <option key={p} value={p}>{u["p" + p]}</option>)}</select></label></div>
      <div className="rm-foot"><button type="button" onClick={onClose}>{u.cancel}</button><button className="go" disabled={busy || !b.name.trim()}>{u.save}</button></div>
    </form>
  );
}
