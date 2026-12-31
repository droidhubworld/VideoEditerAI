import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { whenIn } from "../components/DashParts.jsx";
import "../styles/dash.css";
import "../styles/looks.css";

const UI = {
  hi: { title: "Reel log", sub: "“Video देखकर वैसा बनाओ” ने किसी reel में क्या समझा और क्या नहीं। इसी से तय करें कि आगे क्या जोड़ना है।", on: "Log चालू है", off: "Log बंद है", turnOn: "चालू करें", turnOff: "बंद करें", offNote: "बंद रहने पर कोई नई जानकारी नहीं आती। पुरानी यहीं रहती है।", total: "बार चला",
    steps: "Tutorial में क्या-क्या लगा",
    who: "“Make one like this” किसे दिखे", whoAll: "सब users को", whoSome: "सिर्फ़ चुने हुए खातों को", whoNote: "Phone के app में जिस email से login है, वही खाता चुनें। असर app दोबारा खोलने पर, या 10 मिनट में।", whoNone: "अभी कोई खाता चुना नहीं है, इसलिए यह menu किसी को नहीं दिखेगा।", whoSure: "यह menu सब users को दिखने लगेगा। खोलें?",
    unknown: "App पहचान नहीं पाया", unknownSub: "Reel में कुछ बदला, पर app उसका तरीक़ा नहीं समझा।", missing: "App में नहीं है", missingSub: "User ने यह नाम लिखा, और app में कोई मिलता-जुलता option नहीं मिला।", alias: "है, पर दूसरे नाम से", aliasSub: "User ने कुछ और नाम लिखा और नीचे वाला option चुना।", none: "अभी कुछ नहीं।", times: "बार", users: "users", last: "आख़िरी बार", ours: "हमारे app में",
    st: { open: "देखना है", doing: "बन रहा है", done: "जोड़ दिया", no: "नहीं चाहिए" }, note: "अपना नोट", save: "सेव करें", known: "दूसरी apps के जाने-पहचाने नाम", knownSub: "मुख्य सूची (docs/app-options.md) से। Log में कोई नाम आए तो पहले यहाँ देखें।", theirs: "वहाँ का नाम", state: { yes: "है", part: "थोड़ा", no: "नहीं" }, runs: "हर बार का ब्योरा", shots: "हिस्से", beat: "कटाव beat पर", made: "Video बनी", notMade: "बीच में छोड़ा", clear: "सारे log मिटाएँ", sure: "सारे log हमेशा के लिए मिट जाएँगे। मिटाएँ?", names: { transition: "अनजान transition", "colour change inside a shot": "एक ही हिस्से में बदला रंग", "many flashes": "बहुत सारी चमक" }, photo: "Photo", video: "Video", nothing: "अभी किसी ने नहीं चलाया। Phone पर Home → “Video देखकर वैसा बनाओ” चलाएँ।" },
  en: { title: "Reel log", sub: "What “Make one like this” understood in a reel, and what it did not. Use it to decide what to add next.", on: "Log is on", off: "Log is off", turnOn: "Turn on", turnOff: "Turn off", offNote: "While it is off nothing new arrives. Older entries stay here.", total: "runs",
    steps: "What the tutorial used",
    who: "Who sees “Make one like this”", whoAll: "All users", whoSome: "Only chosen accounts", whoNote: "Choose the account you log in with on the phone. It takes effect when the app is reopened, or within 10 minutes.", whoNone: "No account is chosen, so nobody sees this menu.", whoSure: "Every user will see this menu. Open it?",
    unknown: "Not recognised", unknownSub: "Something changed in the reel, but the app could not tell how.", missing: "Not in the app", missingSub: "A user typed this name and no option came close.", alias: "Here, under another name", aliasSub: "A user typed one name and picked the option shown.", none: "Nothing yet.", times: "times", users: "users", last: "Last", ours: "In our app",
    st: { open: "To check", doing: "Building", done: "Added", no: "Not needed" }, note: "Your note", save: "Save", known: "Names other apps use", knownSub: "From the main list (docs/app-options.md). Look here first when a name shows up in the log.", theirs: "Their name", state: { yes: "Yes", part: "Partly", no: "No" }, runs: "Every run", shots: "shots", beat: "cuts on the beat", made: "Video made", notMade: "Left midway", clear: "Delete all logs", sure: "All logs will be deleted for good. Delete?", names: { transition: "Unknown transition", "colour change inside a shot": "Colour change inside a shot", "many flashes": "Many flashes" }, photo: "Photo", video: "Video", nothing: "No one has used it yet. On the phone, open Home → “Make one like this”." },
};

function Gap({ g, u, when, onSave }) {
  const [note, setNote] = useState(g.note);
  return (
    <li className={"lk-gap " + g.status}>
      <div className="lk-name"><strong>{u.names[g.name] || g.name}</strong>{g.ours && <span>{u.ours}: <b>{g.ours}</b></span>}<small>{g.times} {u.times} · {g.users} {u.users} · {u.last}: {when(g.last)}</small></div>
      <select value={g.status} onChange={(e) => onSave({ key: g.key, status: e.target.value, note })} aria-label={g.name}>{Object.entries(u.st).map(([k, n]) => <option key={k} value={k}>{n}</option>)}</select>
      <form onSubmit={(e) => { e.preventDefault(); onSave({ key: g.key, status: g.status, note }); }}><input value={note} maxLength={500} placeholder={u.note} aria-label={u.note} onChange={(e) => setNote(e.target.value)} />{note !== g.note && <button className="btn btn-primary btn-sm">{u.save}</button>}</form>
    </li>
  );
}

/** Maalik: "Video dekhkar banao" ka process log. Chalu / band yahin se. */
export default function AdminLooks() {
  const { lang, t } = useApp(); const { navigate } = useRouter(); const u = UI[lang === "hi" ? "hi" : "en"]; const when = whenIn(lang, "");
  const [d, setD] = useState(null); const [csrf, setCsrf] = useState(null); const [error, setError] = useState(null);
  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network"); }, [navigate]);
  const load = useCallback(async () => { try { const [me, x] = await Promise.all([adminApi.me(), adminApi.looks()]); setCsrf(me.csrf); setD(x); } catch (e) { fail(e); } }, [fail]);
  useEffect(() => { load(); }, [load]);
  const save = async (body) => { try { await adminApi.setLooks(body, csrf); await load(); } catch (e) { fail(e); } };
  if (!d) return <main className="admin dash"><h1>{u.title}</h1>{error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}</main>;
  return (
    <main className="admin dash lk">
      <h1>{u.title}</h1><p className="lk-sub">{u.sub}</p>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      <div className={"lk-switch" + (d.on ? " on" : "")}><button type="button" role="switch" aria-checked={d.on} aria-label={d.on ? u.turnOff : u.turnOn} onClick={() => save({ on: !d.on })}><i /></button><strong>{d.on ? u.on : u.off}</strong><span>{d.total} {u.total}</span>{!d.on && <small>{u.offNote}</small>}</div>
      <section className="lk-box lk-who"><h2>{u.who}</h2>
        <div role="radiogroup" aria-label={u.who}>{[[false, u.whoSome], [true, u.whoAll]].map(([v, n]) => <button key={n} type="button" role="radio" aria-checked={d.forAll === v} className={d.forAll === v ? "on" : ""} onClick={() => { if (d.forAll !== v && (!v || window.confirm(u.whoSure))) save({ forAll: v }); }}>{n}</button>)}</div>
        {!d.forAll && <><p>{u.whoNote}</p>{!d.users.some((x) => x.on) && <p className="lk-warn">{u.whoNone}</p>}<ul>{d.users.map((x) => <li key={x.id}><label><input type="checkbox" checked={x.on} onChange={() => save({ user: x.id, allow: !x.on })} /><span>{x.name && <strong>{x.name}</strong>}{x.email}</span></label></li>)}</ul></>}</section>
      <div className="lk-three">{["unknown", "missing", "alias"].map((k) => { const l = d.gaps.filter((g) => g.kind === k); return (
        <section key={k} className={"lk-" + k}><h2>{u[k]} <span>{l.length}</span></h2><p>{u[k + "Sub"]}</p>{l.length ? <ul>{l.map((g) => <Gap key={g.key + g.status + g.note} g={g} u={u} when={when} onSave={save} />)}</ul> : <p className="lk-none">{u.none}</p>}</section>); })}</div>
      <section className="lk-box"><h2>{u.runs}</h2>{d.logs.length === 0 ? <p className="lk-none">{u.nothing}</p> : d.logs.map((r) => (
        <details key={r.id}><summary><strong>{when(r.at)}</strong><span>{r.user}</span><span>{r.shots.length} {u.shots} · {r.seconds} s</span>{r.lesson && <span>Tutorial</span>}<span className={r.made ? "ok" : ""}>{r.made ? u.made : u.notMade}</span>{r.cuts > 0 && <span>{r.onBeat}/{r.cuts} {u.beat}</span>}{r.gaps.length > 0 && <em>{r.gaps.length}</em>}</summary>
          <div className="lk-strip">{r.shots.map((s, i) => <div key={i} className={s.photo ? "p" : "v"} style={{ flexGrow: Math.max(0.5, s.len) }}><b>{i + 1}</b><span>{s.photo ? u.photo : u.video} · {s.len} s</span><small>{[s.move, s.join !== "cut" && s.join, s.person !== "none" && s.person, ...s.ideas].filter(Boolean).join(", ")}</small></div>)}</div>
          {(r.steps || []).length > 0 && <><p className="lk-steps">{u.steps}</p><ul className="lk-list">{r.steps.map((x, i) => <li key={i}>{{ YES: "✅", PART: "🟠", NO: "❌" }[x.have]} {x.at} s · <b>{x.name}</b>{x.ours ? <> → {x.ours}</> : <> · {u.missing}</>}</li>)}</ul></>}
          {r.gaps.length > 0 && <ul className="lk-list">{r.gaps.map((g, i) => <li key={i}>{g.at} s · {u[g.kind]}: <b>{u.names[g.name] || g.name}</b>{g.ours && <> → {g.ours}</>}</li>)}</ul>}</details>))}
        {d.logs.length > 0 && <button className="btn btn-ghost btn-sm" onClick={async () => { if (window.confirm(u.sure)) { try { await adminApi.clearLooks(csrf); await load(); } catch (e) { fail(e); } } }}>{u.clear}</button>}</section>
      <section className="lk-box"><h2>{u.known}</h2><p>{u.knownSub}</p><div className="table-wrap"><table><thead><tr><th>{u.theirs}</th><th>{u.ours}</th><th /></tr></thead><tbody>{d.names.map((n, i) => <tr key={i}><td data-label={u.theirs}>{n.theirs}</td><td data-label={u.ours}>{n.ours}<small>{n.where}</small></td><td><span className={"lk-state " + n.state}>{u.state[n.state]}</span>{n.note && <small>{n.note}</small>}</td></tr>)}</tbody></table></div></section>
    </main>
  );
}
