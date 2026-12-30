import React, { useEffect, useRef, useState } from "react";
import { Avatar, Who, fmtBytes, userPath, whenIn } from "./DashParts.jsx";
import { Link } from "./Router.jsx";

const PAD = 26;
/**
 * Raat ke drishya me ghoomte jugnu: har ek ek sakriya user. Poore drishya me apni marzi ki raah; cursor (ya Tab) aaye to ruk jaye, dabane par us user ka card.
 * Chaal React se bahar: har frame me sirf `transform` badalta hai.
 */
export default function Fireflies({ users, a, lang }) {
  const sky = useRef(null), bugs = useRef(new Map()), halt = useRef(null), card = useRef(null);
  const [open, setOpen] = useState(null);   // { user, x, y }
  const d = a.dash, when = whenIn(lang, a.never), few = users.length < 12;

  useEffect(() => {
    const box = sky.current; if (!box || !users.length) return undefined;
    const calm = window.matchMedia("(prefers-reduced-motion: reduce)");
    let W = box.clientWidth, H = box.clientHeight, raf = 0, last = 0, seen = true;
    const size = new ResizeObserver(() => { W = box.clientWidth; H = box.clientHeight; if (calm.matches) paint(0); }); size.observe(box);
    const watch = new IntersectionObserver(([e]) => { seen = e.isIntersecting; last = 0; if (seen && !raf && !calm.matches) raf = requestAnimationFrame(tick); }); watch.observe(box);
    const at = users.map((u) => { const old = bugs.current.get(u.id); return Object.assign(old || {}, { id: u.id, x: old?.x ?? Math.random(), y: old?.y ?? Math.random(), way: old?.way ?? Math.random() * 6.28, turn: old?.turn ?? 0, pace: 26 + Math.random() * 30, beat: Math.random() * 6.28, el: old?.el }); });
    at.forEach((b) => bugs.current.set(b.id, b));
    function paint(now) {
      for (const b of at) { if (!b.el) continue; b.el.style.transform = `translate3d(${PAD + b.x * (W - 2 * PAD)}px, ${PAD + b.y * (H - 2 * PAD)}px, 0)`; b.el.style.setProperty("--lit", halt.current === b.id || !now ? 1 : (0.62 + 0.38 * Math.sin(now / 620 + b.beat)).toFixed(2)); }
    }
    function tick(now) {
      raf = 0; if (!seen) return;
      const dt = Math.min(0.05, last ? (now - last) / 1000 : 0); last = now;
      for (const b of at) {
        if (halt.current === b.id) continue;
        // mudna dheere-dheere badalta hai, isliye raah tedhi par jhatke bina
        b.turn = Math.max(-1.8, Math.min(1.8, b.turn + (Math.random() - 0.5) * 9 * dt)); b.way += b.turn * dt;
        const w = W - 2 * PAD, h = H - 2 * PAD; b.x += (Math.cos(b.way) * b.pace * dt) / w; b.y += (Math.sin(b.way) * b.pace * dt) / h;
        if (b.x < 0 || b.x > 1) { b.x = Math.max(0, Math.min(1, b.x)); b.way = Math.PI - b.way; b.turn = 0; }
        if (b.y < 0 || b.y > 1) { b.y = Math.max(0, Math.min(1, b.y)); b.way = -b.way; b.turn = 0; }
      }
      paint(now); raf = requestAnimationFrame(tick);
    }
    paint(0); if (!calm.matches) raf = requestAnimationFrame(tick);
    return () => { cancelAnimationFrame(raf); size.disconnect(); watch.disconnect(); };
  }, [users]);

  const shut = () => { const id = open?.user.id; setOpen(null); halt.current = null; bugs.current.get(id)?.el?.focus({ preventScroll: true }); halt.current = null; };
  useEffect(() => {
    if (!open) return undefined;
    card.current?.focus({ preventScroll: true });
    const key = (e) => e.key === "Escape" && shut(), away = (e) => { if (!card.current?.contains(e.target) && !e.target.closest?.(".dh-fly")) { setOpen(null); halt.current = null; } };
    window.addEventListener("keydown", key); window.addEventListener("pointerdown", away);
    return () => { window.removeEventListener("keydown", key); window.removeEventListener("pointerdown", away); };
  }, [open]);

  function pick(u, e) {
    const hero = sky.current.parentElement.getBoundingClientRect(), r = e.currentTarget.getBoundingClientRect(), w = Math.min(300, hero.width - 24), h = 262;
    const x = r.left - hero.left + r.width / 2, y = r.top - hero.top + r.height / 2;
    halt.current = u.id;
    setOpen({ user: u, w, x: Math.max(12, Math.min(hero.width - w - 12, x + 26 + w > hero.width - 12 ? x - w - 26 : x + 26)), y: Math.max(12, Math.min(hero.height - h - 12, y - 60)) });
  }
  const hold = (id) => { if (!open) halt.current = id; }, free = () => { if (!open) halt.current = null; };
  const u = open?.user;
  return (
    <>
      <div className={"dh-flies" + (few ? " few" : "")} ref={sky}>
        {users.map((x) => <button key={x.id} type="button" className={"dh-fly" + (u?.id === x.id ? " on" : "")} aria-label={x.name ? `${x.name}, ${x.email}` : x.email} ref={(el) => { const b = bugs.current.get(x.id) || {}; b.el = el; bugs.current.set(x.id, b); }}
          onPointerEnter={() => hold(x.id)} onPointerLeave={free} onFocus={() => hold(x.id)} onBlur={free} onClick={(e) => pick(x, e)}><i /><span>{x.name || x.email}</span></button>)}
      </div>
      {u && (
        <div className="dh-card1" role="dialog" aria-label={u.email} tabIndex={-1} ref={card} style={{ left: open.x, top: open.y, width: open.w }}>
          <header><Avatar email={u.email} /><Who u={u} /><button type="button" onClick={shut} aria-label={d.close}>✕</button></header>
          <dl>
            <div><dt>{d.last}</dt><dd>{when(u.lastSeen)}</dd></div><div><dt>{a.colApp}</dt><dd>{[u.platform, u.appVersion].filter(Boolean).join(" ")}</dd></div>
            <div><dt>{a.colJobs}</dt><dd>{u.jobs30d}</dd></div><div><dt>{a.colData}</dt><dd>{fmtBytes(u.downloadBytes30d)}</dd></div>
          </dl>
          {u.sharedWith > 0 && <p>{d.sharedBadge(u.sharedWith)}</p>}
          <Link to={userPath(u.id)} className="btn btn-light btn-sm">{d.fullPage}</Link>
        </div>
      )}
    </>
  );
}
