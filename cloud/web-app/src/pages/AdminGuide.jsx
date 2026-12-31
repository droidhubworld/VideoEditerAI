import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { buildIndex, search } from "../lib/guideSearch.js";
import "../styles/guide.css";

const UI = {
  hi: { title: "App गाइड", sub: "हर option app की असली screen के साथ", find: "खोजें: रंग, rang, color", wire: "Wireframes (design)", home: "सारे हिस्से", back: "Admin", soon: "जल्द आ रहा है", options: "options", results: "नतीजे", none: "कुछ नहीं मिला। कोई दूसरा शब्द लिखें।", when: "कब काम आए", on: "किस पर चले", steps: "कैसे करें", before: "पहले", after: "बाद में", drag: "बीच की रेखा खींचकर मिलाएँ", tip: "ध्यान दें", video: "Video", sample: "यह नमूने की तस्वीर है। आपकी photo डालते ही उसकी जगह वही दिखेगी।", yours: "आपकी photo", addVideo: "Video डालें", addPhoto: "Photo डालें", addAny: "Video या photo डालें", change: "बदलें", remove: "हटाएँ", noVideo: "इस option का video अभी नहीं है।", list: "कच्चा video / photo", listSub: "सिर्फ़ सादा video या photo दें, screen recording नहीं। App चलते हुए का tutorial script ख़ुद बनाती है। 30 MB तक।", got: "मिल गया", need: "चाहिए", tooBig: "File 30 MB से बड़ी है।", badType: "यह file नहीं चलेगी। Video: MP4, MOV, WebM। Photo: JPG, PNG, WebP।", failed: "नहीं हो पाया। दोबारा कोशिश करें।", busy: "डाल रहे हैं…", next: "आगे", prev: "पीछे", open: "option खोलें", sureRemove: "हटा दें?" },
  hl: { title: "App guide", sub: "Har option app ki asli screen ke saath", find: "Khojein: rang, रंग, color", wire: "Wireframes (design)", home: "Saare hisse", back: "Admin", soon: "Jald aa raha hai", options: "options", results: "nateeje", none: "Kuchh nahi mila. Koi doosra shabd likhein.", when: "Kab kaam aaye", on: "Kis par chale", steps: "Kaise karein", before: "Pehle", after: "Baad me", drag: "Beech ki rekha kheenchkar milayein", tip: "Dhyan dein", video: "Video", sample: "Ye namoone ki tasveer hai. Aapki photo daalte hi uski jagah wahi dikhegi.", yours: "Aapki photo", addVideo: "Video daalein", addPhoto: "Photo daalein", addAny: "Video ya photo daalein", change: "Badlein", remove: "Hatayein", noVideo: "Is option ka video abhi nahi hai.", list: "Kachcha video / photo", listSub: "Sirf saada video ya photo dein, screen recording nahi. App chalte hue ka tutorial script khud banati hai. 30 MB tak.", got: "Mil gaya", need: "Chahiye", tooBig: "File 30 MB se badi hai.", badType: "Ye file nahi chalegi. Video: MP4, MOV, WebM. Photo: JPG, PNG, WebP.", failed: "Nahi ho paya. Dobara koshish karein.", busy: "Daal rahe hain…", next: "Aage", prev: "Peechhe", open: "Option kholein", sureRemove: "Hata dein?" },
  en: { title: "App guide", sub: "Every option, shown on the real app screen", find: "Search: color, rang, रंग", wire: "Wireframes (design)", home: "All sections", back: "Admin", soon: "Coming soon", options: "options", results: "results", none: "Nothing found. Try another word.", when: "When to use it", on: "Works on", steps: "How to do it", before: "Before", after: "After", drag: "Drag the line to compare", tip: "Good to know", video: "Video", sample: "This is a sample picture. Add your photo and it takes its place.", yours: "Your photo", addVideo: "Add video", addPhoto: "Add photo", addAny: "Add video or photo", change: "Replace", remove: "Remove", noVideo: "No video for this option yet.", list: "Raw video / photo", listSub: "Give plain footage or a photo, not a screen recording. The script makes the tutorial of the app being used. Up to 30 MB.", got: "Received", need: "Needed", tooBig: "The file is larger than 30 MB.", badType: "This file will not work. Video: MP4, MOV, WebM. Photo: JPG, PNG, WebP.", failed: "That did not work. Please try again.", busy: "Uploading…", next: "Next", prev: "Previous", open: "Open option", sureRemove: "Remove it?" },
};
const LANGS = [["hi", "हिन्दी"], ["hl", "Hinglish"], ["en", "English"]];
const MAX = 30_000_000;
const shot = (n) => `/api/admin/guide/shot/${n}`;
const place = () => { const q = new URLSearchParams(window.location.search); return { o: q.get("o") || "", s: q.get("s") || "", list: q.has("list") }; };

/** **mota** likhai. */
const Rich = ({ text }) => text.split("**").map((x, i) => (i % 2 ? <b key={i}>{x}</b> : <React.Fragment key={i}>{x}</React.Fragment>));

/** App ki screen; `mark` = [x, y, w, h] 0..1 me, wahan chamakta ghera. */
function Phone({ name, mark, label }) {
  return (
    <div className="gd-phone"><img src={shot(name)} alt={label} width="390" height="844" />
      {mark && <span key={name + mark.join()} className="gd-mark" style={{ left: `${mark[0] * 100}%`, top: `${mark[1] * 100}%`, width: `${mark[2] * 100}%`, height: `${mark[3] * 100}%` }} />}
    </div>
  );
}

/** Ek hi jagah pehle aur baad: beech ki rekha khisakti hai. Screen ka sirf preview wala hissa. */
function Compare({ a, b, u }) {
  const [at, setAt] = useState(50);
  return (
    <figure className="gd-compare">
      <div className="gd-pair" style={{ "--at": `${at}%` }}>
        <span className="gd-half" style={{ backgroundImage: `url(${shot(b)})` }} /><span className="gd-half gd-old" style={{ backgroundImage: `url(${shot(a)})` }} />
        <i className="gd-tag gd-l">{u.before}</i><i className="gd-tag gd-r">{u.after}</i><i className="gd-line" />
        <input type="range" min="0" max="100" value={at} onChange={(e) => setAt(+e.target.value)} aria-label={u.drag} />
      </div>
      <figcaption>{u.drag}</figcaption>
    </figure>
  );
}

function Upload({ id, kind, has, u, onDone }) {
  const ref = useRef(null); const [busy, setBusy] = useState(false); const [err, setErr] = useState("");
  const send = async (work) => { setBusy(true); setErr(""); try { const { csrf } = await adminApi.me(); await work(csrf); await onDone(); } catch (e) { setErr(e.status === 413 ? u.tooBig : e.status === 415 ? u.badType : u.failed); } finally { setBusy(false); } };
  const pick = (e) => { const f = e.target.files[0]; e.target.value = ""; if (!f) return; if (f.size > MAX) return setErr(u.tooBig); send((csrf) => adminApi.guidePut(id, kind === "any" ? (f.type.startsWith("image/") ? "photo" : "video") : kind, f, csrf)); };
  return (
    <span className="gd-up">
      <input ref={ref} type="file" hidden accept={kind === "any" ? "video/mp4,video/quicktime,video/webm,image/jpeg,image/png,image/webp" : kind === "video" ? "video/mp4,video/quicktime,video/webm" : "image/jpeg,image/png,image/webp"} onChange={pick} />
      <button className={"btn btn-sm " + (has ? "btn-ghost" : "btn-primary")} disabled={busy} onClick={() => ref.current.click()}>{busy ? u.busy : has ? u.change : kind === "any" ? u.addAny : kind === "video" ? u.addVideo : u.addPhoto}</button>
      {has && <button className="btn btn-sm btn-ghost" disabled={busy} onClick={() => window.confirm(u.sureRemove) && send((csrf) => adminApi.guideDelete(id, kind, csrf))}>{u.remove}</button>}
      {err && <em role="alert">{err}</em>}
    </span>
  );
}

function Option({ sec, item, marks, media, l, u, go, reload }) {
  const [on, setOn] = useState(0);
  useEffect(() => setOn(0), [item.id]);
  const step = item.steps[on] || item.steps[0]; const name = step.shot || item.shot; const mark = step.mark ? marks[name]?.[step.mark] : null;
  const mine = (k, id = item.id) => media.find((m) => m.id === id && m.kind === k); const video = mine("video", `${item.id}-${l}`) || mine("video"), photo = mine("photo");
  const src = (m) => `/api/admin/guide/media/${m.id}/${m.kind}?v=${m.at}`;
  const n = sec.items.indexOf(item);
  return (
    <article className="gd-option" style={{ "--c": sec.color }}>
      <header><h1>{item.name}</h1><p>{item.about[l]}</p><p className="gd-where">{item.where}</p></header>
      <div className="gd-main">
        <Phone name={name} mark={mark} label={item.name} />
        <div>
          <h2>{u.steps}</h2>
          <ol className="gd-steps">
            {item.steps.map((s, i) => (
              <li key={i}><button className={i === on ? "on" : ""} aria-current={i === on ? "step" : undefined} onClick={() => setOn(i)} onMouseEnter={() => setOn(i)} onFocus={() => setOn(i)}><i>{i + 1}</i><span><Rich text={s.text[l]} /></span></button></li>
            ))}
          </ol>
          <dl className="gd-facts"><dt>{u.when}</dt><dd>{item.use[l]}</dd><dt>{u.on}</dt><dd>{item.on[l]}</dd>{item.tip && <><dt>{u.tip}</dt><dd><Rich text={item.tip[l]} /></dd></>}</dl>
        </div>
      </div>
      <div className="gd-media">
        <section><h2>{u.video}</h2>{video ? <video key={video.at} src={src(video)} controls playsInline preload="metadata" /> : <p className="muted">{u.noVideo}</p>}<Upload id={video?.id || item.id} kind="video" has={!!video} u={u} onDone={reload} /></section>
        {/* aawaz wale options me pehle / baad ki tasveer ek jaisi hoti hai */}
        {(item.before || photo) && <section><h2>{photo ? u.yours : `${u.before} / ${u.after}`}</h2>{photo ? <img className="gd-photo" src={src(photo)} alt={item.name} /> : <><Compare key={item.id} a={item.before} b={item.shot} u={u} /><p className="muted">{u.sample}</p></>}<Upload id={item.id} kind="photo" has={!!photo} u={u} onDone={reload} /></section>}
      </div>
      <nav className="gd-next">{n > 0 && <button className="btn btn-ghost" onClick={() => go({ o: sec.items[n - 1].id })}>← {sec.items[n - 1].name}</button>}<span />{n < sec.items.length - 1 && <button className="btn btn-subtle" onClick={() => go({ o: sec.items[n + 1].id })}>{sec.items[n + 1].name} →</button>}</nav>
    </article>
  );
}

const Tile = ({ sec, item, l, go }) => (
  <button className="gd-tile" style={{ "--c": sec.color }} onClick={() => go({ o: item.id })}><span className="gd-crop" style={{ backgroundImage: `url(${shot(item.shot)})`, ...(item.peek != null && { backgroundPositionY: `${item.peek}%` }) }} /><strong>{item.name}</strong><span>{item.about[l]}</span></button>
);

/** Maalik ki app guide. Likhai, screens aur video sab login ke peechhe se aate hain. */
export default function AdminGuide() {
  const { lang } = useApp(); const { navigate } = useRouter();
  const [data, setData] = useState(null); const [error, setError] = useState(false); const [q, setQ] = useState(""); const [at, setAt] = useState(place);
  const [l, setL] = useState(() => localStorage.getItem("guide-lang") || (lang === "en" ? "en" : "hi")); const u = UI[l];
  const load = useCallback(async () => { try { setData(await adminApi.guide()); } catch (e) { if (e.status === 401) navigate("/admin/login"); else setError(true); } }, [navigate]);
  useEffect(() => { load(); }, [load]);
  useEffect(() => { const back = () => setAt(place()); window.addEventListener("popstate", back); return () => window.removeEventListener("popstate", back); }, []);
  const go = (to) => { const p = new URLSearchParams(); if (to.o) p.set("o", to.o); if (to.s) p.set("s", to.s); if (to.list) p.set("list", "1"); window.history.pushState({}, "", "/admin/guide" + (p.size ? `?${p}` : "")); setAt(place()); setQ(""); window.scrollTo(0, 0); };
  const pickLang = (x) => { setL(x); localStorage.setItem("guide-lang", x); };
  const index = useMemo(() => (data ? buildIndex(data.sections) : []), [data]); const found = useMemo(() => search(index, q), [index, q]);
  if (error) return <main className="admin container"><p className="alert" role="alert">{u.failed}</p></main>;
  if (!data) return <main className="admin container"><p className="muted">…</p></main>;
  const open = index.find((e) => e.item.id === at.o); const sec = open?.sec || data.sections.find((x) => x.id === at.s);
  const raw = (w) => data.media.find((m) => m.id === w.id); const has = (w) => !!raw(w);

  return (
    <main className="gd container" lang={l === "en" ? "en" : l === "hi" ? "hi" : "hi-Latn"}>
      <aside className="gd-side">
        <input type="search" value={q} onChange={(e) => { setQ(e.target.value); window.scrollTo(0, 0); }} placeholder={u.find} aria-label={u.find} />
        <nav>
          <button className={!sec && !at.list && !q ? "on" : ""} onClick={() => go({})}>{u.home}</button>
          {data.sections.map((x) => <button key={x.id} style={{ "--c": x.color }} className={"gd-dot" + (sec?.id === x.id && !q ? " on" : "")} onClick={() => go({ s: x.id })}>{x.title[l]}</button>)}
          <button className={at.list && !q ? "on" : ""} onClick={() => go({ list: true })}>{u.list} · {data.wanted.filter(has).length}/{data.wanted.length}</button>
          <button onClick={() => navigate("/admin/wireframes")}>{u.wire}</button>
          <button onClick={() => navigate("/admin")}>← {u.back}</button>
        </nav>
      </aside>
      <div className="gd-body">
        <div className="gd-langs" role="group">{LANGS.map(([k, n]) => <button key={k} className={k === l ? "on" : ""} aria-pressed={k === l} onClick={() => pickLang(k)}>{n}</button>)}</div>
        {q.trim() ? (
          <section><h1>“{q.trim()}” · {found.length} {u.results}</h1>{found.length ? <div className="gd-grid">{found.map((e) => <Tile key={e.item.id} {...e} l={l} go={go} />)}</div> : <p className="muted">{u.none}</p>}</section>
        ) : open ? <Option key={open.item.id} sec={open.sec} item={open.item} marks={data.marks} media={data.media} l={l} u={u} go={go} reload={load} />
        : at.list ? (
          <section><h1>{u.list}</h1><p className="gd-lead">{u.listSub}</p>
            <ul className="gd-wanted">{data.wanted.map((w) => { const e = index.find((x) => x.item.id === w.covers[0]); return (
              <li key={w.id}><div><strong>{w.what[l]}</strong><p>{w.how[l]}</p>{e && <button className="gd-link" onClick={() => go({ o: w.covers[0] })}>{u.open}</button>}</div><span className={"gd-state" + (has(w) ? " ok" : "")}>{has(w) ? u.got : u.need}</span><Upload id={w.id} kind={has(w) ? raw(w).kind : "any"} has={has(w)} u={u} onDone={load} /></li>); })}</ul></section>
        ) : sec ? (
          <section style={{ "--c": sec.color }}><h1>{sec.title[l]}</h1><p className="gd-lead">{sec.about[l]}</p>{sec.items.length ? <div className="gd-grid">{sec.items.map((item) => <Tile key={item.id} sec={sec} item={item} l={l} go={go} />)}</div> : <p className="gd-soon">{u.soon}</p>}</section>
        ) : (
          <section><h1>{u.title}</h1><p className="gd-lead">{u.sub}</p>
            <div className="gd-secs">{[...data.sections].sort((a, b) => (b.items.length > 0) - (a.items.length > 0)).map((x) => <button key={x.id} className={"gd-sec" + (x.items.length ? "" : " off")} style={{ "--c": x.color }} onClick={() => go({ s: x.id })}>{x.items.length > 0 && <span className="gd-crop" style={{ backgroundImage: `url(${shot(x.items[2].shot)})` }} />}<strong>{x.title[l]}</strong><span>{x.about[l]}</span><em>{x.items.length ? `${x.items.length} ${u.options}` : u.soon}</em></button>)}</div></section>
        )}
      </div>
    </main>
  );
}
