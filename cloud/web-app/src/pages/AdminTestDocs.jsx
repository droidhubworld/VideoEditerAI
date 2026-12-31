import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { forUser, merged } from "../lib/testMerge.js";
import FlowDocs from "../components/FlowDocs.jsx";
import { GUIDES } from "../lib/testGuides.js";
import { ListenButton, Player } from "../components/Listen.jsx";
import { useReader } from "../lib/useReader.js";
import "../styles/tests.css";

const UI = {
  hi: { title: "Editor की जाँच", sub: "हर option को app में चलाकर देखें। एक बार में एक test।", start: "जाँच शुरू करें", go: "जहाँ छोड़ा था, वहीं से", again: "फिर से देखें", back: "Admin", list: "सारे test", of: "में से", done: "जाँचे गए",
    all: "सब", left: "बाक़ी", ok: "ठीक है", bad: "गड़बड़ है", change: "UI बदलना है", retest: "दोबारा जाँचें", find: "option खोजें", none: "यहाँ कोई test नहीं।", other: "दूसरे test docs",
    where: "कहाँ मिलेगा", steps: "ऐसे करें", expect: "ऐसा दिखना चाहिए", how: "कैसा रहा?", noteBad: "क्या गड़बड़ हुई? किस क़दम पर?", noteChange: "UI में क्या बदलना है?", note: "कुछ लिखना हो तो", pics: "तस्वीर जोड़ें", drop: "Screenshot चुनें, यहाँ खींचकर छोड़ें या paste करें।", remove: "यह तस्वीर हटाएँ", sure: "यह तस्वीर हमेशा के लिए हट जाएगी। हटाएँ?",
    prev: "पिछला", next: "अगला test", saving: "सहेज रहे हैं…", saved: "सहेज लिया", failed: "सहेजा नहीं गया।", retry: "फिर कोशिश करें", size: "अक्षर", smaller: "अक्षर छोटे करें", bigger: "अक्षर बड़े करें", device: "Phone का नाम", tooBig: "तस्वीर 30 MB से बड़ी है।", badType: "सिर्फ़ JPG, PNG या WebP तस्वीर चलेगी।", tooMany: "एक test में 12 तस्वीरें ही जुड़ सकती हैं।", loadFail: "Test नहीं खुले।", copy: "सारी दिक़्क़तें copy करें", copied: "Copy हो गया", adding: "जोड़ रहे हैं…",
    report: "Bug या सुझाव जोड़ें", reports: "Bug और सुझाव", bug: "Bug", idea: "सुझाव", rName: "एक पंक्ति में बताएँ", rNote: "पूरी बात", rNoteBug: "क्या हुआ, और कैसे दोबारा दिखेगा?", rNoteIdea: "क्या बदले या जुड़े, और क्यों?", rGroup: "किस हिस्से में", rAny: "पता नहीं / कहीं और", rAdd: "जोड़ें", rStatus: "हाल", rDelete: "यह हटाएँ", rSure: "यह और इसकी तस्वीरें हमेशा के लिए हट जाएँगी। हटाएँ?", testers: "User के हिसाब से", testersHint: "App से जाँचने वाले। नाम दबाने पर उनकी पूरी report।", lastAt: "आख़िरी जाँच", phones: "Phone", report1: "की report", copyReport: "Report copy करें", everyone: "सब मिलाकर", found: "किसने क्या पाया", website: "आप (website)", ask: "दोबारा जाँचने को कहें", asked: "App में सबको फिर से दिखेगा।", stepNo: "क़दम", rGone: "यह bug या सुझाव नहीं मिला।", r_open: "नया", r_doing: "चल रहा है", r_retest: "दोबारा जाँचें", r_ok: "हो गया", r_no: "नहीं करना" },
  en: { title: "Editor testing", sub: "Try every option in the app, one test at a time.", start: "Start testing", go: "Continue where you left off", again: "Look again", back: "Admin", list: "All tests", of: "of", done: "tested",
    all: "All", left: "To do", ok: "Works", bad: "Broken", change: "Change the UI", retest: "Test again", find: "Find an option", none: "No tests here.", other: "Other test docs",
    where: "Where it is", steps: "Do this", expect: "You should see", how: "How did it go?", noteBad: "What went wrong, and at which step?", noteChange: "What should change in the UI?", note: "Notes, if any", pics: "Add pictures", drop: "Choose screenshots, drop them here, or paste.", remove: "Remove this picture", sure: "This picture will be removed for good. Remove it?",
    prev: "Previous", next: "Next test", saving: "Saving…", saved: "Saved", failed: "Not saved.", retry: "Try again", size: "Text", smaller: "Smaller text", bigger: "Bigger text", device: "Phone name", tooBig: "The picture is larger than 30 MB.", badType: "Only JPG, PNG or WebP pictures work.", tooMany: "A test can hold 12 pictures.", loadFail: "The tests did not load.", copy: "Copy all problems", copied: "Copied", adding: "Adding…",
    report: "Add a bug or idea", reports: "Bugs and ideas", bug: "Bug", idea: "Idea", rName: "Say it in one line", rNote: "Details", rNoteBug: "What happened, and how can it be seen again?", rNoteIdea: "What should change or be added, and why?", rGroup: "Part of the editor", rAny: "Not sure / elsewhere", rAdd: "Add", rStatus: "Status", rDelete: "Delete this", rSure: "This and its pictures will be gone for good. Delete?", testers: "By user", testersHint: "People testing from the app. Tap a name for the full report.", lastAt: "Last tested", phones: "Phone", report1: "report", copyReport: "Copy report", everyone: "Everyone", found: "Who found what", website: "You (website)", ask: "Ask to test again", asked: "Everyone will see it again in the app.", stepNo: "Step", rGone: "This bug or idea was not found.", r_open: "New", r_doing: "In progress", r_retest: "Test again", r_ok: "Done", r_no: "Won't do" },
};
const MARKS = { ok: "✓", bad: "✕", change: "✎", retest: "↻" };
const SIZES = [0.85, 1, 1.15, 1.3, 1.5, 1.75];
const keep = { get: (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* band browser */ } } };
const Rich = ({ text }) => text.split("**").map((x, i) => (i % 2 ? <b key={i}>{x}</b> : <React.Fragment key={i}>{x}</React.Fragment>));
const when = (at, l) => (at ? new Date(at).toLocaleString(l === "hi" ? "hi-IN" : "en-IN", { day: "numeric", month: "short", hour: "numeric", minute: "2-digit" }) : "-");
const EMPTY = { status: "", note: "", device: "", pics: [] };

/** Admin: Test docs. Editor ke har option ka test: kadam, kya dikhna chahiye, nateeja, likhi baat aur tasveerein (server par). `?c=` ek test, `?g=` purane flow. */
export default function AdminTestDocs() {
  const { lang } = useApp(); const { navigate, search } = useRouter();
  const l = lang === "hi" ? "hi" : "en"; const u = UI[l];
  const q = new URLSearchParams(search); const caseId = q.get("c"); const flow = q.get("g"); const rep = q.get("b"); const who = q.get("u") || "";
  const [data, setData] = useState(null); const [res, setRes] = useState({}); const [fail, setFail] = useState(false);
  const [state, setState] = useState(""); const [size, setSize] = useState(() => { const n = +keep.get("tdoc-size", 1); return n >= 0 && n < SIZES.length ? n : 1; });
  const latest = useRef({}); const waiting = useRef({}); const busy = useRef(false); const people = useRef("");

  const load = useCallback(() => { setFail(false); return adminApi.tests().then((d) => { const m = Object.fromEntries([...d.results, ...d.reports].map((r) => [r.id, r])); latest.current = m; setRes(m); setData(d); }).catch((e) => (e.status === 401 ? navigate("/admin/login") : setFail(true))); }, []); // eslint-disable-line
  useEffect(() => { load(); }, [load]);
  /* App se aaye nateeje: page khula ho to har 10 second. Jo abhi yahan likha ya bheja ja raha hai use nahi chhoota. */
  useEffect(() => {
    const look = () => { if (document.hidden || busy.current || Object.keys(waiting.current).length) return; adminApi.tests().then((d) => { if (busy.current || Object.keys(waiting.current).length) return; const m = Object.fromEntries([...d.results, ...d.reports].map((r) => [r.id, r])); const t = JSON.stringify(d.testers); if (JSON.stringify(m) === JSON.stringify(latest.current) && t === people.current) return; people.current = t; latest.current = m; setRes(m); setData(d); }).catch(() => {}); };
    const t = setInterval(look, 10_000); document.addEventListener("visibilitychange", look); return () => { clearInterval(t); document.removeEventListener("visibilitychange", look); };
  }, []);
  const cases = useMemo(() => (data ? data.groups.flatMap((g) => g.cases.map((c) => ({ ...c, group: g }))) : []), [data]);

  /* Likhte-likhte saheja jata hai; ek samay ek hi bheja jata hai, aur haal ka sabse naya. */
  const push = useCallback(async () => {
    if (busy.current) return; busy.current = true;
    try {
      for (let id; (id = Object.keys(waiting.current)[0]);) {
        setState("saving"); delete waiting.current[id]; const r = latest.current[id];
        try { const { csrf } = await adminApi.me(); if (r.kind) await adminApi.reportSave(id, { kind: r.kind, name: r.name, group: r.group, status: r.status, note: r.note, device: r.device }, csrf); else await adminApi.testSave(id, { status: r.status, note: r.note, device: r.device }, csrf); } catch (e) { waiting.current[id] = true; if (e.status === 401) navigate("/admin/login"); throw e; }
      }
      setState("saved");
    } catch { setState("failed"); } finally { busy.current = false; }
  }, []); // eslint-disable-line
  const timer = useRef(0);
  const edit = (id, patch, wait = 0) => {
    const r = { ...EMPTY, ...latest.current[id], ...("status" in patch && patch.status !== latest.current[id]?.status ? { device: keep.get("tdoc-device", ""), at: Date.now() } : {}), ...patch }; latest.current = { ...latest.current, [id]: r }; setRes(latest.current);
    waiting.current[id] = true; clearTimeout(timer.current); timer.current = setTimeout(push, wait);
  };
  const setPics = (id, f) => { const r = { ...EMPTY, ...latest.current[id] }; latest.current = { ...latest.current, [id]: { ...r, pics: f(r.pics) } }; setRes(latest.current); };
  useEffect(() => { const ask = (e) => { if (Object.keys(waiting.current).length || busy.current) { push(); e.preventDefault(); } }; window.addEventListener("beforeunload", ask); return () => { window.removeEventListener("beforeunload", ask); clearTimeout(timer.current); if (Object.keys(waiting.current).length) push(); }; }, [push]);

  const resize = (d) => setSize((s) => { const n = Math.min(SIZES.length - 1, Math.max(0, s + d)); keep.set("tdoc-size", n); return n; });
  const marksOf = useCallback((id) => (data?.testers || []).filter((t) => t.marks[id]).map((t) => ({ ...t.marks[id], name: t.name || t.email })), [data]);
  const at = cases.findIndex((c) => c.id === caseId);
  const open = (id) => { keep.set("tdoc-last", id); navigate(`/admin/test-docs?c=${id}`); };

  return (
    <main className="ts container" style={{ "--fs": SIZES[size] }}>
      <div className="ts-bar">
        {caseId || flow || rep || who ? <button className="ts-link" onClick={() => navigate("/admin/test-docs")}>← {u.list}</button> : <button className="ts-link" onClick={() => navigate("/admin")}>← {u.back}</button>}
        <span className="ts-state" role="status">{state === "failed" ? <>{u.failed} <button className="ts-link" onClick={push}>{u.retry}</button></> : state ? u[state] : ""}</span>
        <span className="ts-size" role="group" aria-label={u.size}><button onClick={() => resize(-1)} disabled={size === 0} aria-label={u.smaller}>A−</button><button onClick={() => resize(1)} disabled={size === SIZES.length - 1} aria-label={u.bigger}>A+</button></span>
      </div>
      {flow ? <FlowDocs id={flow} />
        : fail ? <p className="ts-none">{u.loadFail} <button className="ts-link" onClick={load}>{u.retry}</button></p>
        : !data ? <p className="ts-none">…</p>
        : rep === "new" ? <NewReport {...{ data, u, l, load, navigate, setState }} />
        : rep ? (res[rep]?.kind ? <Report key={rep} r={res[rep]} {...{ data, u, l, edit, setPics, setState, load, navigate }} forget={(id) => { delete waiting.current[id]; }} /> : <p className="ts-none">{u.rGone}</p>)
        : at >= 0 ? <One key={caseId} c={cases[at]} n={at} cases={cases} marks={data.marks} r={{ ...EMPTY, ...res[caseId] }} found={marksOf(caseId)} {...{ u, l, edit, open, setPics, setState }} />
        : <Home key={who} {...{ cases, data, res, u, l, open, navigate, marksOf }} who={data.testers.find((t) => t.id === who)} />}
    </main>
  );
}

function Home({ cases, data, res, u, l, open, navigate, marksOf, who }) {
  const [show, setShow] = useState(() => keep.get("tdoc-show", "all")); const [q, setQ] = useState(""); const [copied, setCopied] = useState(false);
  const st = (c) => (who ? forUser(res[c.id], who.marks[c.id]) : merged(res[c.id], marksOf(c.id))); const count = (s) => cases.filter((c) => st(c) === s).length;
  const tested = cases.length - count("") - count("retest");
  const last = cases.findIndex((c) => c.id === keep.get("tdoc-last", "")); const todo = (c) => !st(c) || st(c) === "retest";
  const nextUp = (last >= 0 && (todo(cases[last]) ? cases[last] : cases.slice(last).find(todo))) || cases.find(todo) || cases[0];
  /** Kisne paaya: app wale ke naam aur phone, warna website par likha phone. */
  const from = (c) => { const x = marksOf(c.id).filter((m) => m.status === st(c)).map((m) => [m.name, m.device].filter(Boolean).join(", ")); const d = res[c.id]?.device; return x.length ? ` · ${x.join("; ")}` : d ? ` · ${d}` : ""; };
  const word = q.trim().toLowerCase();
  const fits = (c) => (show === "all" || st(c) === (show === "left" ? "" : show)) && (!word || [c.name, c.where, c.expect].map((x) => `${x.hi} ${x.en}`).join(" ").toLowerCase().includes(word));
  const groups = data.groups.map((g) => ({ ...g, hit: g.cases.filter(fits) })).filter((g) => g.hit.length);
  const problems = cases.filter((c) => ["bad", "change"].includes(st(c)));
  const mine = data.reports.map((r) => res[r.id] || r); const openOnes = mine.filter((r) => !["ok", "no"].includes(r.status)); const [old, setOld] = useState(false);
  const copy = async () => { await navigator.clipboard.writeText([...problems.map((c) => { const r = res[c.id] || EMPTY; return `[${u[st(c)]}] ${c.name[l]} (${c.where[l]})${from(c)}\n${r.note || "-"}${r.pics.length ? `\n📷 ${r.pics.length}` : ""}`; }), ...openOnes.map((r) => `[${u[r.kind]}] ${r.name}${r.device ? ` · ${r.device}` : ""}\n${r.note || "-"}${r.pics.length ? `\n📷 ${r.pics.length}` : ""}`)].join("\n\n")); setCopied(true); setTimeout(() => setCopied(false), 2000); };
  const tally = (t) => { const s = { ok: 0, bad: 0, change: 0, retest: 0, done: 0, last: 0, phones: [] }; for (const c of cases) { const m = t.marks[c.id]; const x = forUser(res[c.id], m); if (x) s[x] += 1; if (x && x !== "retest") s.done += 1; if (m) { s.last = Math.max(s.last, m.at); if (m.device && !s.phones.includes(m.device)) s.phones.push(m.device); } } return s; };
  const seen = who && tally(who);
  const copyReport = async () => { const line = (c) => `- ${c.name[l]} (${c.where[l]}) · ${when(who.marks[c.id]?.at, l)}`; const part = (k) => { const x = cases.filter((c) => st(c) === k); return x.length ? `\n\n${u[k]} (${x.length})\n${x.map(line).join("\n")}` : ""; };
    await navigator.clipboard.writeText(`${who.name || who.email} ${u.report1}\n${u.phones}: ${seen.phones.join(", ")}\n${l === "hi" ? `${cases.length} ${u.of} ${seen.done} ${u.done}` : `${seen.done} ${u.of} ${cases.length} ${u.done}`} · ${u.ok} ${seen.ok} · ${u.bad} ${seen.bad} · ${u.change} ${seen.change}${part("bad")}${part("change")}${part("retest")}${part("ok")}`); setCopied(true); setTimeout(() => setCopied(false), 2000); };
  return (<>
    <header className="ts-head">
      <div><h1>{who ? `${who.name || who.email} ${u.report1}` : u.title}</h1><p>{who ? <>{u.phones}: {seen.phones.join(", ") || "-"} · {u.lastAt}: {when(seen.last, l)}</> : u.sub}</p></div>
      {who ? <button className="ts-main" onClick={copyReport}>{copied ? u.copied : u.copyReport}</button> : <button className="ts-main" onClick={() => open(nextUp.id)}>{tested === cases.length ? u.again : tested ? u.go : u.start} →<small>{nextUp.name[l]}</small></button>}
      <div className="ts-total">{l === "hi" ? <>{cases.length} {u.of} <b>{tested}</b> {u.done}</> : <><b>{tested}</b> {u.of} {cases.length} {u.done}</>}<span className="ts-meter">{["ok", "change", "bad"].map((s) => <i key={s} className={"s-" + s} style={{ width: `${(count(s) / cases.length) * 100}%` }} />)}</span></div>
    </header>
    {!who && data.testers.length > 0 && <section className="ts-group ts-people"><h2>{u.testers} <span>{u.testersHint}</span></h2><ul>{data.testers.map((t) => { const s = tally(t); return (
      <li key={t.id}><button onClick={() => navigate(`/admin/test-docs?u=${t.id}`)}><span><strong>{t.name || t.email}</strong><small>{s.done} {l === "hi" ? "/" : u.of} {cases.length} {u.done} · {s.phones.join(", ")} · {when(s.last, l)}</small>
        <span className="ts-meter">{["ok", "change", "bad"].map((k) => <i key={k} className={"s-" + k} style={{ width: `${(s[k] / cases.length) * 100}%` }} />)}</span></span><b className="s-ok">✓ {s.ok}</b><b className="s-bad">✕ {s.bad}</b><b className="s-change">✎ {s.change}</b></button></li>); })}</ul></section>}
    {!who && <section className="ts-group ts-reports">
      <h2>{u.reports} <span>{openOnes.length} / {mine.length}</span></h2>
      <ul>
        <li><button className="ts-new" onClick={() => navigate("/admin/test-docs?b=new")}><i className="ts-dot">＋</i><span><strong>{u.report}</strong></span></button></li>
        {(old ? mine : openOnes).map((r) => <li key={r.id}><button onClick={() => navigate(`/admin/test-docs?b=${r.id}`)}><i className={"ts-dot s-" + (r.status === "ok" ? "ok" : r.status === "retest" ? "retest" : r.kind === "bug" ? "bad" : "change")}>{r.status === "ok" ? "✓" : r.status === "retest" ? "↻" : r.kind === "bug" ? "✕" : "✎"}</i><span><strong>{r.name}</strong><small>{u[r.kind]} · {u["r_" + r.status]}{r.group && ` · ${data.groups.find((g) => g.id === r.group)?.title[l]}`}</small></span>{r.pics.length > 0 && <u>📷 {r.pics.length}</u>}</button></li>)}
      </ul>
      {mine.length > openOnes.length && !old && <button className="ts-link" onClick={() => setOld(true)}>{u.all} {mine.length}</button>}
    </section>}
    <div className="ts-tools">
      <div className="ts-chips">{["all", "left", "bad", "change", "retest", "ok"].map((s) => { const n = s === "all" ? cases.length : count(s === "left" ? "" : s); return (s !== "retest" || n > 0) && <button key={s} className={`s-${s}${show === s ? " on" : ""}`} aria-pressed={show === s} onClick={() => { setShow(s); keep.set("tdoc-show", s); }}>{u[s]} <b>{n}</b></button>; })}</div>
      <input type="search" value={q} onChange={(e) => setQ(e.target.value)} placeholder={u.find} aria-label={u.find} />
      {!who && problems.length + openOnes.length > 0 && <button className="ts-link" onClick={copy}>{copied ? u.copied : u.copy}</button>}
    </div>
    {!groups.length && <p className="ts-none">{u.none}</p>}
    {groups.map((g) => (
      <section key={g.id} className="ts-group">
        <h2>{g.title[l]} <span>{g.cases.filter((c) => !todo(c)).length} / {g.cases.length}</span></h2>
        <ul>{g.hit.map((c) => { const r = res[c.id] || EMPTY; return (
          <li key={c.id}><button onClick={() => open(c.id)}><i className={"ts-dot s-" + st(c)} aria-label={u[st(c) || "left"]}>{MARKS[st(c)] || ""}</i><span><strong>{c.name[l]}</strong>{["bad", "change", "retest"].includes(st(c)) && r.note ? <em>{r.note}</em> : <small>{c.where[l]}{!who && ["bad", "change"].includes(st(c)) && from(c)}</small>}</span>{r?.pics.length > 0 && <u>📷 {r.pics.length}</u>}</button></li>); })}</ul>
      </section>
    ))}
    {!who && <section className="ts-group"><h2>{u.other}</h2><ul>{GUIDES.map((x) => <li key={x.id}><button onClick={() => navigate(`/admin/test-docs?g=${x.id}`)}><i className="ts-dot">{x.icon}</i><span><strong>{x.title[l]}</strong><small>{x.about[l]}</small></span></button></li>)}</ul></section>}
  </>);
}

function One({ c, n, cases, marks, r, found, u, l, edit, open, setPics, setState }) {
  const [step, setStep] = useState(0); const [device, setDevice] = useState(() => keep.get("tdoc-device", ""));
  const note = useRef(null);
  const s = c.steps[step]; const shot = s.shot || [...c.steps.slice(0, step)].reverse().find((x) => x.shot)?.shot || c.steps.find((x) => x.shot)?.shot || c.shot; const mark = s.mark && marks[s.shot]?.[s.mark];
  const choose = (x) => { edit(c.id, { status: r.status === x ? "" : x }); if (x !== "ok" && r.status !== x) setTimeout(() => note.current?.focus(), 60); };
  const reader = useReader(l); const said = reader.at?.id; const box = useRef(null);
  const listen = () => reader.play([{ id: "name", text: `${c.name[l]}. ${u.where}: ${c.where[l]}.` }, ...c.steps.map((x, i) => ({ id: i, text: `${u.stepNo} ${i + 1}: ${x.text[l]}` })), { id: "expect", text: `${u.expect}: ${c.expect[l]}` }]);
  useEffect(() => { if (said === undefined) return; if (typeof said === "number") setStep(said); const el = said === "expect" ? box.current?.querySelector(".ts-expect") : typeof said === "number" ? box.current?.querySelectorAll(".ts-do ol > li")[said]?.firstChild : null; el?.scrollIntoView({ block: "center" }); }, [said]);
  const phone = shot ? <div className="ts-phone"><img src={`/api/admin/guide/shot/${shot}`} alt="" width="390" height="844" />{mark && <span key={shot + mark.join()} style={{ left: `${mark[0] * 100}%`, top: `${mark[1] * 100}%`, width: `${mark[2] * 100}%`, height: `${mark[3] * 100}%` }} />}</div> : null;
  return (
    <article className="ts-one" ref={box}>
      <header><p>{c.group.title[l]} · {n + 1} / {cases.length}</p><h1>{c.name[l]}</h1><p className="ts-where"><span>{u.where}:</span> {c.where[l]}</p>{!reader.open && <ListenButton l={l} onClick={listen} />}</header>
      {phone}
      <div className="ts-do">
        <h2>{u.steps}</h2>
        <ol>{c.steps.map((x, i) => <li key={i}><button className={i === step ? "on" : ""} aria-pressed={i === step} onClick={() => setStep(i)}><i>{i + 1}</i><span><Rich text={x.text[l]} /></span></button>{i === step && phone}</li>)}</ol>
        <div className={"ts-expect" + (said === "expect" ? " said" : "")}><h2>{u.expect}</h2><p>{c.expect[l]}</p></div>
        <label className="ts-note">{r.status === "bad" ? u.noteBad : r.status === "change" ? u.noteChange : u.note}<textarea ref={note} rows="3" maxLength="4000" value={r.note} onChange={(e) => edit(c.id, { note: e.target.value }, 700)} /></label>
        {(found.length > 0 || (r.status && r.status !== "retest")) && <section className="ts-found"><h2>{u.found}</h2><ul>
          {[...(r.status ? [{ ...r, name: u.website }] : []), ...found].sort((a, b) => b.at - a.at).map((m) => <li key={m.name + m.at}><i className={"ts-dot s-" + m.status}>{MARKS[m.status]}</i><span><strong>{m.name}</strong><small>{[u[m.status], m.device, when(m.at, l)].filter(Boolean).join(" · ")}</small></span></li>)}</ul>
          {r.status === "retest" ? <p>{u.asked}</p> : <button className="ts-link" onClick={() => edit(c.id, { status: "retest" })}>↻ {u.ask}</button>}</section>}
        <Pics id={c.id} pics={r.pics} {...{ u, setPics, setState }} />
        <label className="ts-device">{u.device}<input value={device} maxLength="120" placeholder="CPH2467" onChange={(e) => { setDevice(e.target.value); keep.set("tdoc-device", e.target.value); if (r.status || r.note) edit(c.id, { device: e.target.value }, 700); }} /></label>
      </div>
      <nav className="ts-nav"><Player r={reader} l={l} title={c.name[l]} /><button disabled={n === 0} onClick={() => open(cases[n - 1].id)}>← <span>{u.prev}</span></button><div className="ts-pick" role="group" aria-label={u.how}>{["ok", "bad", "change"].map((x) => <button key={x} className={`s-${x}${r.status === x ? " on" : ""}`} aria-pressed={r.status === x} onClick={() => choose(x)}><i>{MARKS[x]}</i>{u[x]}</button>)}</div><button className={r.status ? "go" : ""} disabled={n === cases.length - 1} onClick={() => open(cases[n + 1].id)}>{u.next} →</button></nav>
    </article>
  );
}

/** Tasveerein: chunna, page par chhodna, ya paste. */
function Pics({ id, pics, u, setPics, setState }) {
  const [adding, setAdding] = useState(0); const [err, setErr] = useState(""); const [over, setOver] = useState(false); const file = useRef(null);
  const put = async (work) => { setErr(""); try { const { csrf } = await adminApi.me(); return await work(csrf); } catch (e) { setErr({ 413: u.tooBig, 415: u.badType, 409: u.tooMany }[e.status] || u.failed); throw e; } };
  const add = async (files) => { const list = [...files]; if (!list.length) return; setAdding(list.length); try { for (const f of list) { if (f.size > 30_000_000) { setErr(u.tooBig); continue; } const { name } = await put((csrf) => adminApi.testPic(id, f, csrf)); setPics(id, (p) => [...p, name]); setAdding((x) => x - 1); } setState("saved"); } catch { /* likha hua upar */ } finally { setAdding(0); } };
  const drop = async (name) => { if (!window.confirm(u.sure)) return; try { await put((csrf) => adminApi.testPicDelete(name, csrf)); setPics(id, (p) => p.filter((x) => x !== name)); } catch { /* likha hua upar */ } };
  useEffect(() => { const paste = (e) => { const f = [...(e.clipboardData?.files || [])].filter((x) => x.type.startsWith("image/")); if (f.length) { e.preventDefault(); add(f); } }; window.addEventListener("paste", paste); return () => window.removeEventListener("paste", paste); }); // eslint-disable-line
  /* Tasveer page par kahin bhi chhodi ja sakti hai. */
  useEffect(() => { const on = (e) => { e.preventDefault(); setOver(true); }; const off = (e) => { if (!e.relatedTarget) setOver(false); }; const put1 = (e) => { e.preventDefault(); setOver(false); add(e.dataTransfer.files); }; window.addEventListener("dragover", on); window.addEventListener("dragleave", off); window.addEventListener("drop", put1); return () => { window.removeEventListener("dragover", on); window.removeEventListener("dragleave", off); window.removeEventListener("drop", put1); }; }); // eslint-disable-line
  return (<>
        <div className={"ts-pics" + (over ? " over" : "")}>
          {pics.map((p) => <figure key={p}><a href={`/api/admin/tests/pics/${p}`} target="_blank" rel="noreferrer"><img src={`/api/admin/tests/pics/${p}`} alt="" /></a><button onClick={() => drop(p)} aria-label={u.remove} title={u.remove}>🗑</button></figure>)}
          <button className="ts-add" disabled={adding > 0} onClick={() => file.current.click()}><b>{adding ? u.adding : `📷 ${u.pics}`}</b><small>{u.drop}</small></button>
          <input ref={file} type="file" hidden multiple accept="image/jpeg,image/png,image/webp" onChange={(e) => { add([...e.target.files]); e.target.value = ""; }} />
        </div>
        {err && <p className="ts-err" role="alert">{err}</p>}
  </>);
}

const ReportFields = ({ v, set, data, u, l, focus }) => (<>
  <div className="ts-pick ts-kind" role="group" aria-label={u.report}>{["bug", "idea"].map((k) => <button type="button" key={k} className={`s-${k === "bug" ? "bad" : "change"}${v.kind === k ? " on" : ""}`} aria-pressed={v.kind === k} onClick={() => set({ kind: k })}><i>{k === "bug" ? "✕" : "✎"}</i>{u[k]}</button>)}</div>
  <label className="ts-note">{u.rName}<input required maxLength="160" autoFocus={focus} value={v.name} onChange={(e) => set({ name: e.target.value }, 700)} /></label>
  <label className="ts-note">{v.kind === "bug" ? u.rNoteBug : u.rNoteIdea}<textarea rows="5" maxLength="4000" value={v.note} onChange={(e) => set({ note: e.target.value }, 700)} /></label>
  <label className="ts-note">{u.rGroup}<select value={v.group} onChange={(e) => set({ group: e.target.value })}><option value="">{u.rAny}</option>{data.groups.map((g) => <option key={g.id} value={g.id}>{g.title[l]}</option>)}</select></label>
</>);

/** Naya bug / sujhaav. Tasveerein pehle chuni ja sakti hain; jodne par saath jati hain. */
function NewReport({ data, u, l, load, navigate, setState }) {
  const [v, setV] = useState({ kind: "bug", name: "", note: "", group: "" }); const [device, setDevice] = useState(() => keep.get("tdoc-device", "")); const [files, setFiles] = useState([]); const [busy, setBusy] = useState(false); const [err, setErr] = useState(""); const file = useRef(null);
  const pick = async (list) => { const ok = [...list].filter((f) => /^image\/(jpeg|png|webp)$/.test(f.type) && f.size <= 30_000_000); setErr(ok.length < list.length ? u.badType : files.length + ok.length > 12 ? u.tooMany : ""); const seen = await Promise.all(ok.map((f) => new Promise((done) => { const r = new FileReader(); r.onload = () => done({ f, url: r.result }); r.onerror = () => done(null); r.readAsDataURL(f); }))); setFiles((p) => [...p, ...seen.filter(Boolean)].slice(0, 12)); };   // blob: site ki CSP rokti hai
  useEffect(() => { const paste = (e) => { const f = [...(e.clipboardData?.files || [])]; if (f.length) { e.preventDefault(); pick(f); } }; const stop = (e) => e.preventDefault(); const drop = (e) => { e.preventDefault(); pick(e.dataTransfer.files); }; window.addEventListener("paste", paste); window.addEventListener("dragover", stop); window.addEventListener("drop", drop); return () => { window.removeEventListener("paste", paste); window.removeEventListener("dragover", stop); window.removeEventListener("drop", drop); }; }); // eslint-disable-line
  const go = async (e) => {
    e.preventDefault(); setBusy(true); setErr(""); let id;
    try { const { csrf } = await adminApi.me(); id = (await adminApi.reportAdd({ ...v, device }, csrf)).id; for (const { f } of files) await adminApi.testPic(id, f, csrf); setState("saved"); } catch { setState("failed"); if (!id) { setErr(u.failed); setBusy(false); return; } }
    await load(); navigate(`/admin/test-docs?b=${id}`);   // tasveer na ja paye to bhi likha hua bacha hai; wahin se dobara jod sakte hain
  };
  return (
    <form className="ts-report" onSubmit={go}>
      <h1>{u.report}</h1>
      <ReportFields focus {...{ v, data, u, l }} set={(p) => setV((x) => ({ ...x, ...p }))} />
      <div className="ts-pics">{files.map((x, i) => <figure key={i}><img src={x.url} alt="" /><button type="button" onClick={() => setFiles((p) => p.filter((_, k) => k !== i))} aria-label={u.remove} title={u.remove}>🗑</button></figure>)}<button type="button" className="ts-add" onClick={() => file.current.click()}><b>📷 {u.pics}</b><small>{u.drop}</small></button><input ref={file} type="file" hidden multiple accept="image/jpeg,image/png,image/webp" onChange={(e) => { pick([...e.target.files]); e.target.value = ""; }} /></div>
      {err && <p className="ts-err" role="alert">{err}</p>}
      <label className="ts-device">{u.device}<input value={device} maxLength="120" placeholder="CPH2467" onChange={(e) => { setDevice(e.target.value); keep.set("tdoc-device", e.target.value); }} /></label>
      <button className="ts-main" disabled={busy || !v.name.trim()}>{busy ? u.saving : u.rAdd}</button>
    </form>
  );
}

function Report({ r, data, u, l, edit, setPics, setState, load, navigate, forget }) {
  const [name, setName] = useState(r.name); const reader = useReader(l);
  const set = (p, wait) => { if ("name" in p) { setName(p.name); if (!p.name.trim()) return; } edit(r.id, { device: r.device, ...p }, wait); };
  const drop = async () => { if (!window.confirm(u.rSure)) return; try { const { csrf } = await adminApi.me(); forget(r.id); await adminApi.reportDelete(r.id, csrf); await load(); navigate("/admin/test-docs"); } catch { setState("failed"); } };
  return (
    <article className="ts-report">
      <h1>{u[r.kind]}</h1>
      {!reader.open && <ListenButton l={l} onClick={() => reader.play([{ id: "name", text: `${u[r.kind]}. ${r.name}` }, { id: "note", text: r.note }, { id: "status", text: `${u.rStatus}: ${u["r_" + r.status]}` }].filter((x) => x.text))} />}
      <div className="ts-chips" role="group" aria-label={u.rStatus}>{["open", "doing", "retest", "ok", "no"].map((s) => <button key={s} className={r.status === s ? "on" : ""} aria-pressed={r.status === s} onClick={() => set({ status: s })}>{u["r_" + s]}</button>)}</div>
      <ReportFields v={{ ...r, name }} {...{ set, data, u, l }} />
      <Pics id={r.id} pics={r.pics} {...{ u, setPics, setState }} />
      <button className="ts-link ts-del" onClick={drop}>{u.rDelete}</button>
      <div className="ls-dock"><Player r={reader} l={l} title={r.name} /></div>
    </article>
  );
}
