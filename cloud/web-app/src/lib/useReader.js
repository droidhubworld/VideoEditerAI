import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { pieces, plain } from "./speakText.js";
import { speakLine } from "./speakLine.js";

const synth = typeof window === "undefined" ? null : window.speechSynthesis;
const keep = { get: (k, d) => { try { return localStorage.getItem(k) ?? d; } catch { return d; } }, set: (k, v) => { try { localStorage.setItem(k, v); } catch { /* band browser */ } } };
export const RATES = [0.75, 1, 1.25, 1.5];

/** Us bhasha ki aawaz; device ki apni pehle, kyunki internet wali ko likhai bahar bhejni padti hai. */
export const voiceFor = (voices, lang) => {
  const mine = voices.filter((v) => v.lang.toLowerCase().replace("_", "-").startsWith(lang)); const local = mine.filter((v) => v.localService); const from = local.length ? local : mine;
  return from.find((v) => /[-_]in$/i.test(v.lang)) || from.find((v) => v.default) || from[0] || null;
};

/**
 * Browser ki apni aawaz se padhna. `play([{ id, text }], i)`; `at.id` = abhi kya bola ja raha hai.
 * Rokna = band karke usi tukde se dobara shuru: Android par browser ka apna pause kaam nahi karta.
 */
export function useReader(lang) {
  const [voices, setVoices] = useState(() => synth?.getVoices() || []); const [list, setList] = useState([]); const [i, setI] = useState(0); const [on, setOn] = useState(false); const [error, setError] = useState("");
  const [rate, setRate] = useState(() => { const r = +keep.get("reader-rate", 1); return RATES.includes(r) ? r : 1; });
  const turn = useRef(0); const spot = useRef({ list: [], i: 0, k: 0 }); const speed = useRef(rate); const line = useRef(null); const miss = useRef(0);
  const voice = useMemo(() => voiceFor(voices, lang), [voices, lang]); const say = useRef(null); say.current = { voice, lang };

  useEffect(() => { if (!synth) return undefined; const get = () => setVoices(synth.getVoices()); get(); synth.addEventListener?.("voiceschanged", get); return () => synth.removeEventListener?.("voiceschanged", get); }, []);

  /* Sirf apna bolna roko: cancel poore browser ki kataar par lagta hai. */
  const quiet = () => { turn.current += 1; if (line.current) { line.current.drop(); line.current = null; synth?.cancel(); } };
  const stop = useCallback(() => { quiet(); spot.current = { list: [], i: 0, k: 0 }; setList([]); setI(0); setOn(false); }, []);
  const run = useCallback(() => {
    quiet(); const me = turn.current; const s = spot.current;
    if (!synth || !say.current.voice) { setError("noVoice"); setList([]); setOn(false); return; }
    let tries = 0; miss.current = 0;
    const next = () => {
      if (me !== turn.current) return;
      const item = s.list[s.i]; if (!item) { stop(); return; }
      const parts = pieces(plain(item.text, say.current.lang)); if (s.k >= parts.length) { s.i += 1; s.k = 0; next(); return; }
      setI(s.i);
      const make = (text) => { const u = new SpeechSynthesisUtterance(text); u.voice = say.current.voice; u.lang = u.voice.lang; u.rate = speed.current; return u; };
      line.current = speakLine(synth, make, parts[s.k], speed.current, (ok, why) => {
        if (me !== turn.current) return; line.current = null;
        if (ok) { miss.current = 0; tries = 0; s.k += 1; next(); return; }
        // ek tukda na bole to ek baar phir, phir use chhod kar aage; lagataar teen na bolein tabhi ruko
        miss.current += 1; if (why === "not-allowed" || miss.current >= 3) { miss.current = 0; turn.current += 1; synth.cancel(); setOn(false); setError("failed"); return; }
        if (tries) { tries = 0; s.k += 1; } else tries = 1;
        setTimeout(next, 250);
      });
    };
    setError(""); setOn(true); setTimeout(next, 60);   // cancel ke turant baad speak kuchh browser nigal jate hain
  }, [stop]);

  const play = useCallback((items, from = 0) => { spot.current = { list: items, i: from, k: 0 }; setList(items); setI(from); run(); }, [run]);
  const toggle = () => { if (on) { quiet(); setOn(false); } else run(); };
  const go = (d) => { const s = spot.current; if (!s.list.length) return; const to = s.i + d; if (to >= s.list.length) return; s.i = Math.max(0, to); s.k = 0; setI(s.i); if (on) run(); };
  const pace = () => { const r = RATES[(RATES.indexOf(rate) + 1) % RATES.length]; speed.current = r; setRate(r); keep.set("reader-rate", r); if (on) run(); };
  useEffect(() => { const bye = () => quiet(); window.addEventListener("pagehide", bye); return () => { window.removeEventListener("pagehide", bye); quiet(); }; }, []);
  useEffect(() => { stop(); setError(""); }, [lang, stop]);
  return { on, open: list.length > 0, at: list[i] || null, i, count: list.length, rate, error, online: !!voice && !voice.localService, play, toggle, go, pace, stop };
}
