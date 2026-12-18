// Debug build ke editor REC-log ko admin ke liye samajhna (scripts/analyze_editor_log.py ka JS roop).
const EV = /^([+-]\d+(?:\.\d+)?)s\s+([A-Z]+)\s*(.*)$/;
const f = (x) => { const n = parseFloat(x); return Number.isFinite(n) ? n : 0; };
const near = (a, b) => Math.abs(a - b) < 0.06;

export function parseLog(text) {
  const d = { device: "", audio: null, before: [], events: [], start: [], end: [], summary: [] };
  let sec = 0;
  for (const ln of text.split("\n")) {
    const m = ln.match(/^=== (\d)\./);
    if (m) { sec = +m[1]; continue; }
    if (ln.startsWith("Device:")) d.device = ln.slice(7).trim();
    if (ln.startsWith("Audio:")) { const a = ln.slice(6).trim(); d.audio = a === "none" ? null : a; }
    if (sec === 1 || sec === 3) {
      const e = ln.match(EV);
      const list = sec === 3 ? d.events : d.before;
      if (e) list.push({ t: parseFloat(e[1]), kind: e[2], text: e[3], detail: [] });
      else if (ln.startsWith("        ") && list.length) list[list.length - 1].detail.push(ln.trim());
    } else if (sec === 2) d.start.push(ln);
    else if (sec === 4) d.end.push(ln);
    else if (sec === 5) d.summary.push(ln);
  }
  return d;
}

export function clipsOf(lines) {
  const out = [];
  for (const ln of lines) {
    const m = ln.match(/^clip\[(\d+)\]: source=([^,]*), start=([\d.]+), duration=([\d.]+), speed=([\d.]+)/);
    if (m) out.push({ i: +m[1], src: m[2], start: f(m[3]), dur: f(m[4]), speed: f(m[5]) });
  }
  return out;
}
export function totalOf(lines) {
  for (const ln of lines) { const m = ln.match(/^total length ([\d.]+)s/); if (m) return f(m[1]); }
  return null;
}

// diff ki pankti -> saral bhasha
export function human(detail) {
  const out = [];
  for (const ln of detail) {
    const m = ln.match(/^clip\[(\d+)\]: (.*)$/);
    if (!m) { out.push(ln); continue; }
    const i = +m[1], body = m[2];
    const ch = {};
    for (const x of body.matchAll(/(\w+) ([\d.\-]+|\S+) → ([\d.\-]+|\S+)/g)) ch[x[1]] = [x[2], x[3]];
    if (ch.start && ch.duration && near(f(ch.start[1]) - f(ch.start[0]), f(ch.duration[0]) - f(ch.duration[1])))
      { out.push(`clip #${i}: START trimmed by ${(f(ch.start[1]) - f(ch.start[0])).toFixed(1)}s (now ${ch.duration[1]}s long)`); continue; }
    if (ch.duration && !ch.start) {
      const a = f(ch.duration[0]), b = f(ch.duration[1]);
      out.push(`clip #${i}: ${b < a ? "END trimmed" : "END extended"} by ${Math.abs(a - b).toFixed(1)}s (${a}s → ${b}s)`); continue;
    }
    out.push(`clip #${i}: ${body}`);
  }
  return out;
}

// apni jaanch
export function problems(d) {
  const found = [];
  const ev = d.events;
  for (const e of ev) if (e.kind === "WARN") found.push({ t: e.t, kind: "WARN", msg: e.text });
  let last = totalOf(d.start);
  for (const e of ev) {
    if (!["EDIT", "UNDO", "REDO"].includes(e.kind)) continue;
    const tl = e.detail.map((x) => x.match(/^total length ([\d.]+)s → ([\d.]+)s/)).find(Boolean);
    if (tl) {
      const a = f(tl[1]), b = f(tl[2]);
      if (last !== null && !near(a, last)) found.push({ t: e.t, kind: "LOST UPDATE?", msg: `this ${e.kind} says the timeline was ${a}s before it, but the previous change left it at ${last}s — one change may have overwritten another (or the 'before' was stale)` });
      last = b;
    }
  }
  const endTotal = totalOf(d.end);
  if (last !== null && endTotal !== null && !near(last, endTotal)) found.push({ t: ev.length ? ev[ev.length - 1].t : 0, kind: "END MISMATCH", msg: `after the last change the length should be ${last}s but the final timeline is ${endTotal}s` });
  for (const e of ev) {
    const m = e.text.match(/playhead (?:[\d.\-]+s → )?(-?[\d.]+)s/);
    if ((e.kind === "SEEK" || e.kind === "SCRUB") && m && f(m[1]) < -0.001) found.push({ t: e.t, kind: "NEGATIVE SEEK", msg: `playhead asked to go to ${m[1]}s (below 0)` });
  }
  ev.forEach((e, i) => {
    if (e.kind !== "EDIT") return;
    const m0 = e.text.match(/at ([\d.]+)s/);
    if (!m0) return;
    for (let k = 1; k <= 2; k++) {
      const n = ev[i + k], nx = ev[i + k + 1];
      if (!n) break;
      const scrubbing = n.kind === "SCRUB" || (nx && ["SEEK", "SCRUB"].includes(nx.kind) && nx.t - n.t < 0.3);
      if (["SEEK", "SCRUB"].includes(n.kind) && !scrubbing && n.t - e.t < 1.0) {
        const m = n.text.match(/→ ?(-?[\d.]+)s/);
        if (m && Math.abs(f(m[1]) - f(m0[1])) > 0.5) found.push({ t: n.t, kind: "PLAYHEAD JUMP", msg: `right after the edit at ${m0[1]}s the playhead moved to ${m[1]}s by itself` });
        break;
      }
    }
  });
  for (const [name, lines] of [["start", d.start], ["end", d.end]]) {
    const cs = clipsOf(lines), tot = totalOf(lines);
    const sum = cs.reduce((s, c) => s + c.dur, 0);
    if (cs.length && tot !== null && Math.abs(sum - tot) > 0.15) found.push({ t: 0, kind: "SUM MISMATCH", msg: `${name}: clips add up to ${sum.toFixed(1)}s but total says ${tot}s` });
  }
  return found.sort((a, b) => a.t - b.t);
}

// Lagataar SEEK (ungli se scrub) ko ek pankti banao, taaki asli kaam dikhe.
export function groupSeeks(events) {
  const out = [];
  for (const e of events) {
    const p = out[out.length - 1];
    if (e.kind === "SEEK" && p && p.kind === "SEEK" && e.t - (p.lastT ?? p.t) < 0.6) {
      p.n = (p.n || 1) + 1; p.lastT = e.t; p.to = (e.text.match(/(-?[\d.]+)s\s*$/) || [])[1] ?? p.to;
      p.text = `playhead moved ${p.n} times (finger drag) → ${p.to}s`;
      continue;
    }
    out.push({ ...e, to: (e.text.match(/(-?[\d.]+)s\s*$/) || [])[1] });
  }
  return out;
}
