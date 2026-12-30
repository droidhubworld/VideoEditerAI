import React, { useEffect, useRef, useState } from "react";

const RANGE = [
  ["#7a3f86", "M0 210 C120 150 210 190 330 130 S560 60 700 140 S930 190 1060 110 S1320 60 1440 150 V320 H0z", 5],
  ["#54307a", "M0 232 C150 180 260 236 400 190 S640 120 800 200 S1040 236 1180 176 S1360 150 1440 196 V320 H0z", 11],
  ["#3a2360", "M0 262 C170 226 300 276 470 240 S760 196 920 250 S1200 280 1440 236 V320 H0z", 19],
];
/** Poori chaudai ka drishya; mouse ke saath parton ki alag-alag chaal, isse gehrai dikhti hai. */
export function Scene({ flies, children }) {
  const box = useRef(null);
  const move = (e) => { const r = box.current.getBoundingClientRect(); box.current.style.setProperty("--mx", ((e.clientX - r.left) / r.width - 0.5).toFixed(3)); box.current.style.setProperty("--my", ((e.clientY - r.top) / r.height - 0.5).toFixed(3)); };
  return (
    <section className="dh-hero" ref={box} onMouseMove={move}>
      <span className="dh-sun" aria-hidden="true" />
      {RANGE.map(([c, d, k]) => <svg key={c} className="dh-range" style={{ "--k": k }} viewBox="0 0 1440 320" preserveAspectRatio="none" aria-hidden="true"><path d={d} fill={c} /></svg>)}
      {flies}
      <div className="dh-front">{children}</div>
    </section>
  );
}

const EDGE = ["M0 60 C200 8 420 84 680 40 S1130 4 1440 52 V90 H0z", "M0 34 C260 86 470 10 760 44 S1220 86 1440 26 V90 H0z", "M0 56 C180 20 430 70 690 28 S1180 60 1440 18 V90 H0z"];
/** Agli pahaadi: uske upar ye hissa rakha hai. `tone` = parat ka rang (`dash.css`). */
export const Land = ({ tone, children }) => (
  <div className={"dh-land l" + tone}><svg className="dh-edge" viewBox="0 0 1440 90" preserveAspectRatio="none" aria-hidden="true"><path d={EDGE[tone % 3]} /></svg><div className="dh-in">{children}</div></div>
);

/** Ek khada dabba (saamne, upar, daayan chehra). `y` = zameen; `h` hi maan hai, baaki do chehre sirf gehrai. */
function Block({ x, y, w, h, dx = 12, dy = 9, c }) {
  return <g><path d={`M${x + w} ${y - h} l${dx} ${-dy} v${h} l${-dx} ${dy}z`} fill={c[2]} /><path d={`M${x} ${y - h} l${dx} ${-dy} h${w} l${-dx} ${dy}z`} fill={c[1]} /><rect x={x} y={y - h} width={w} height={h} fill={c[0]} /></g>;
}
const TEAL = ["#22c3ad", "#8ff0df", "#0f7f72"], SUN = ["#ffc21a", "#ffe58a", "#bd8000"], PAD = ["#3b5f8f", "#4f7ab3", "#274468"];

/** Roz ke naye users: 30 khaanon ka manch, har naye user wale din par khambha. Khali din bhi apni jagah dikhta hai. Ank har khambhe par, isliye tirchha hone par bhi padhne me galti nahi. */
export function Signups({ days, d, lang }) {
  const [on, setOn] = useState(null); const wrap = useRef(null);
  useEffect(() => { if (wrap.current) wrap.current.scrollLeft = wrap.current.scrollWidth; }, []);   // chhoti screen: aaj wala sira
  const top = Math.max(2, ...days), step = 37, w = 25, floor = 268, high = 190;
  const date = (i, long) => new Date(Date.now() - (days.length - 1 - i) * 864e5).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN", long ? { weekday: "short", day: "numeric", month: "long" } : { day: "numeric", month: "short" });
  const W = 30 + days.length * step + 24, sky = floor - (Math.max(...days, 0.5) / top) * high - 58;   // sabse oonche khambhe ke upar khali jagah nahi
  return (
    <>
      <div className="dh-stage" ref={wrap}>
        <svg viewBox={`0 ${sky} ${W} ${322 - sky}`} role="group" aria-label={d.signups} onMouseLeave={() => setOn(null)}>
          <path d={`M10 ${floor + 10} L40 ${floor - 24} H${W - 6} L${W - 34} ${floor + 10}z`} fill="#2c4a72" /><path d={`M10 ${floor + 10} H${W - 34} V${floor + 26} H10z`} fill="#1a2f4c" /><path d={`M${W - 34} ${floor + 10} L${W - 6} ${floor - 24} V${floor - 8} L${W - 34} ${floor + 26}z`} fill="#13243b" />
          {days.map((v, i) => {
            const x = 26 + i * step, h = v ? (v / top) * high : 0, now = i === days.length - 1;
            return (
              <g key={i} className={"dh-col" + (on === i ? " on" : "")} tabIndex={v ? 0 : -1} role="img" aria-label={`${date(i, true)}: ${v}`} onMouseEnter={() => setOn(i)} onFocus={() => setOn(i)} onBlur={() => setOn(null)}>
                <rect x={x - 6} y="10" width={step} height={floor + 14} fill="transparent" />
                <Block x={x} y={floor} w={w} h={4} c={on === i ? ["#5f8cc7", "#86aee0", "#3a608f"] : PAD} />
                {v > 0 && <g className="dh-rise" style={{ transformOrigin: `${x}px ${floor}px`, animationDelay: `${i * 18}ms` }}><Block x={x} y={floor - 4} w={w} h={h} c={now ? SUN : TEAL} /></g>}
                {v > 0 && <text x={x + w / 2 + 5} y={floor - h - 24} textAnchor="middle" className="dh-num">{v}</text>}
                {(i % 7 === 1 || now) && <text x={x + w / 2} y={floor + 47} textAnchor="middle" className="dh-date">{date(i)}</text>}
              </g>
            );
          })}
        </svg>
      </div>
      <p className="dh-say" aria-live="polite">{on === null ? (days.some(Boolean) ? "\u00a0" : d.none) : <><b>{days[on]}</b> {date(on, true)}</>}</p>
      <details className="dh-table"><summary>{d.table}</summary><table><thead><tr><th>{d.day}</th><th>{d.count}</th></tr></thead><tbody>{days.map((v, i) => v > 0 && <tr key={i}><td>{date(i, true)}</td><td>{v}</td></tr>)}</tbody></table></details>
    </>
  );
}

// rang aur jagah platform ki apni hai, kram ki nahi
const KIND = [["Android", "android", ["#27b87f", "#8df0c4", "#137450"]], ["macOS", "mac", ["#4a97f5", "#a9d0ff", "#255fae"]], ["Windows", "win", ["#e39a12", "#ffd384", "#96620a"]]];
const DEVICE = [
  <g key="p"><rect x="-13" y="-52" width="26" height="50" rx="5" fill="#17141c" /><rect x="-10" y="-48" width="20" height="39" rx="2" fill="#d7ffe9" /><path d="M-10 -20 l7 -11 6 7 4 -5 3 4 v16 h-20z" fill="#27b87f" /></g>,
  <g key="m"><rect x="-26" y="-38" width="52" height="32" rx="4" fill="#17141c" /><rect x="-22" y="-34" width="44" height="25" rx="1.5" fill="#d9eaff" /><path d="M-34 -6 h68 l-5 5 h-58z" fill="#cfd6e4" /><circle cx="0" cy="-22" r="7" fill="#4a97f5" /></g>,
  <g key="w"><rect x="-27" y="-49" width="54" height="36" rx="3" fill="#17141c" /><rect x="-23" y="-45" width="46" height="28" fill="#ffefcf" /><path d="M-9 -40 h8 v8 h-8z M1 -40 h8 v8 h-8z M-9 -30 h8 v8 h-8z M1 -30 h8 v8 h-8z" fill="#e39a12" /><path d="M-4 -13 h8 v8 h9 v4 h-26 v-4 h9z" fill="#17141c" /></g>,
];
/** Teen manch, unchai = kitne users; upar wahi cheez rakhi hai jis par ऐप chalta hai. */
export function Platforms({ data, d }) {
  const rows = Object.entries(data || {}), sum = rows.reduce((a, [, v]) => a + v, 0);
  if (!sum) return <p className="dh-empty">{d.noPlatforms}</p>;
  const of = (k) => rows.filter(([n]) => n.toLowerCase().includes(k)).reduce((a, [, v]) => a + v, 0), list = KIND.map(([n, k, c]) => [n, of(k), c]), top = Math.max(...list.map((x) => x[1]), 1), rest = sum - list.reduce((a, x) => a + x[1], 0);
  return (
    <>
      <svg className="dh-podium" viewBox="0 0 420 268" role="img" aria-label={list.map(([n, v]) => `${n}: ${v}`).join(", ")}>
        <ellipse cx="214" cy="222" rx="204" ry="24" fill="#00000040" />
        {list.map(([n, v, c], i) => { const x = 26 + i * 128, h = 10 + (v / top) * 118; return (
          <g key={n} opacity={v ? 1 : 0.5}><Block x={x} y={222} w={98} h={h} dx={22} dy={15} c={c} /><g transform={`translate(${x + 60} ${222 - h - 5})`}>{DEVICE[i]}</g>
            <text x={x + 49} y={222 - 12 + (h < 34 ? 200 : 0)} textAnchor="middle" className="dh-in-num">{v}</text><text x={x + 49} y="250" textAnchor="middle" className="dh-name">{n} · {Math.round((v / sum) * 100)}%</text>{h < 34 && <text x={x + 108} y={222 - h - 22} textAnchor="middle" className="dh-num">{v}</text>}</g>); })}
      </svg>
      {rest > 0 && <p className="dh-note">+ {rest}</p>}
    </>
  );
}

const STEP = [["#b79dff", "#e3d8ff", "#7e62d6"], ["#a184ff", "#d2c2ff", "#6a4cc4"], ["#8b6bf5", "#c0abff", "#5638ab"], ["#ffc21a", "#ffe58a", "#bd8000"]];
/** Ek ke upar ek gol parat; chaudai = ginti. Sabse upar roz ke saathi, sunehre. */
export function Funnel({ rows }) {
  const top = Math.max(1, rows[0][1]), list = rows.map((r, i) => [...r, STEP[i]]);
  return (
    <svg className="dh-cone" viewBox="0 0 470 268" role="img" aria-label={rows.map(([k, v]) => `${k}: ${v}`).join(", ")}>
      <ellipse cx="134" cy="238" rx="132" ry="25" fill="#00000040" />
      {list.map(([k, v, c], i) => { const r = Math.max(5, (v / top) * 118), y = 226 - i * 50, ry = r * 0.17, h = 34; return (
        <g key={k}><path d={`M${134 - r} ${y - h} v${h} a${r} ${ry} 0 0 0 ${2 * r} 0 v${-h}z`} fill={c[0]} /><path d={`M${134 + r * 0.45} ${y - h} v${h + ry * 0.89} a${r} ${ry} 0 0 0 ${r * 0.55} ${-ry * 0.89} v${-h}z`} fill={c[2]} opacity="0.55" /><ellipse cx="134" cy={y - h} rx={r} ry={ry} fill={c[1]} />
          <path d={`M${140 + r} ${y - h / 2} H276`} stroke="#ffffff55" strokeWidth="1.5" /><text x="284" y={y - h / 2 - 1} className="dh-num big">{v}</text><text x="284" y={y - h / 2 + 17} className="dh-name left">{k}</text></g>); })}
    </svg>
  );
}

/** 30 din ki chhoti patti; `show` = ank ka roop. */
function Mini({ days, show, lang, ink }) {
  const top = Math.max(...days, 1);
  return <div className="dh-mini">{days.map((v, i) => { const day = new Date(Date.now() - (29 - i) * 864e5).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN", { day: "numeric", month: "short" }); return <span key={i} title={`${day}: ${show(v)}`}><i style={{ height: v ? `max(3px, ${(v / top) * 100}%)` : 0, background: ink }} /></span>; })}</div>;
}

/** Ek user ki poori jaankari (`AdminUser.jsx`). */
export function UserInfo({ info, d, lang, when, bytes, onPick }) {
  const sum = (l) => l.reduce((a, b) => a + b, 0), jobs = Object.entries(info.jobs);
  return (
    <div className="dh-info">
      <section><h3>{d.devices} <b>{info.devices.filter((x) => x.known).length || info.devices.length}</b></h3>
        <ul className="dh-dev">{info.devices.map((x, i) => <li key={i} className={x.known ? "" : "old"}><strong>{x.platform} {x.version}</strong>{!x.known && <em>{d.oldInstall}</em>}<span>{d.last}: {when(x.last)}</span><span>{d.first}: {when(x.first)}</span>{x.others.length > 0 && <p className="dh-also">{d.also}: {x.others.map((o) => <button key={o.id} title={`${d.last}: ${when(o.last)}`} onClick={() => onPick(o.id)}>{o.email}</button>)}</p>}</li>)}</ul><p className="dh-note">{d.installNote}</p></section>
      <section><h3>{d.jobs} <b>{sum(info.jobDays)}</b></h3>
        {jobs.length ? <><Mini days={info.jobDays} show={String} lang={lang} ink="#8b7cf0" /><ul className="dh-legend">{jobs.map(([k, v]) => <li key={k}>{d.job[k] || k}<b>{v}</b></li>)}</ul></> : <p className="dh-empty">{d.noJobs}</p>}</section>
      <section><h3>{d.data} <b>{bytes(sum(info.byteDays))}</b></h3><Mini days={info.byteDays} show={bytes} lang={lang} ink="#1baf9b" /><p className="dh-note">{info.downloads} {d.times}. {d.dataNote}</p></section>
      <dl><dt>{d.plan}</dt><dd>{info.plan}</dd><dt>{d.cloud}</dt><dd>{info.cloudProjects} · {bytes(info.cloudBytes)}{info.cloudQuota ? ` / ${bytes(info.cloudQuota)}` : ""} {d.used}</dd><dt>{d.crash}</dt><dd>{info.crashes7d}</dd></dl>
      <p className="dh-note">{d.privacy}</p>
    </div>
  );
}

/** Naam diya ho to naam, saath me chhota email; warna sirf email. */
export const Who = ({ u }) => <strong className="dh-id">{u.name || u.email}{u.name && <small>{u.email}</small>}</strong>;
export const Avatar = ({ email }) => <i style={{ "--h": [...email].reduce((x, y) => (x * 31 + y.charCodeAt(0)) % 360, 7) }} aria-hidden="true">{email[0].toUpperCase()}</i>;

/** Ek hi device par chalne wale khate, jude hue. */
export function Shared({ list, d, when, onPick }) {
  return (
    <section className="dh-shared"><h2>{d.shared} <span>{list.length}</span></h2><p>{d.sharedHint}</p>
      <ul>{list.map((x, i) => <li key={i}><strong>{x.platform} {x.version}</strong><div>{x.users.map((u) => <button key={u.id} onClick={() => onPick(u.id)}><Avatar email={u.email} /><span>{u.name || u.email}<small>{u.name && <>{u.email}<br /></>}{d.last}: {when(u.last)}</small></span></button>)}</div></li>)}</ul></section>
  );
}

export const fmtBytes = (n) => (n >= 1e9 ? (n / 1e9).toFixed(1) + " GB" : n >= 1e6 ? (n / 1e6).toFixed(1) + " MB" : n >= 1e3 ? (n / 1e3).toFixed(0) + " KB" : n + " B");
export const whenIn = (lang, never) => (ms) => (ms ? new Date(ms).toLocaleString(lang === "hi" ? "hi-IN" : "en-IN", { dateStyle: "medium", timeStyle: "short" }) : never);
export const userPath = (id) => `/admin/user?id=${encodeURIComponent(id)}`;
