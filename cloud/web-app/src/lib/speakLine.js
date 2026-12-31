/**
 * Ek tukda bolo aur uske khatm hone ka bharosemand jawab do. Browser ka "end" hamesha nahi aata (kai phone aur internet wali aawazein), isliye khud bhi dekhte hain:
 * bolna ruk gaya => poora; der tak shuru na ho ya hadd se lamba atke => aage badho. `done(ok)` ek hi baar. Wapas: rokne wala.
 */
export function speakLine(synth, make, text, rate, done, { now = Date.now, every = (f) => { const t = setInterval(f, 250); return () => clearInterval(t); } } = {}) {
  let over = false, began = 0, idle = 0; const asked = now(); const most = 6000 + (text.length * 170) / rate;
  const finish = (ok, why) => { if (over) return; over = true; stop(); if (why === "stuck") synth.cancel(); done(ok, why); };
  const u = make(text); u.onstart = () => { began ||= now(); };
  u.onend = () => finish(began > 0 || now() - asked > 80, "end");   // bina bole turant "poora" = bola hi nahi
  u.onerror = (e) => finish(false, e?.error || "error");
  const stop = every(() => {
    if (over) return; const busy = synth.speaking || synth.pending;
    if (synth.speaking && !synth.pending) began ||= now();
    idle = began && !busy ? idle + 1 : 0;
    if (idle >= 3) finish(true, "quiet"); else if (!began && now() - asked > 7000) finish(false, "stuck"); else if (began && now() - began > most) finish(true, "stuck");
  });
  synth.resume?.(); synth.speak(u);
  return { hold: u, drop: () => { over = true; stop(); } };
}
