import React from "react";
import "../styles/listen.css";

const UI = {
  hi: { listen: "सुनें", pause: "रोकें", play: "चलाएँ", back: "पिछला हिस्सा", next: "अगला हिस्सा", rate: "रफ़्तार", close: "सुनना बंद करें", bar: "पढ़कर सुनाना", noVoice: "इस browser में Hindi आवाज़ नहीं मिली। Phone या computer की settings में Hindi आवाज़ जोड़ें, या भाषा English करें।", failed: "आवाज़ शुरू नहीं हुई। फिर से दबाएँ।", online: "यह आवाज़ internet से चलती है: लिखाई browser की कंपनी के server पर जाती है।" },
  en: { listen: "Listen", pause: "Pause", play: "Play", back: "Previous part", next: "Next part", rate: "Speed", close: "Stop listening", bar: "Reading aloud", noVoice: "This browser has no English voice. Add one in your phone or computer settings.", failed: "The voice did not start. Try again.", online: "This voice works over the internet: the text goes to the browser company's server." },
};
const Shape = ({ d }) => <svg viewBox="0 0 24 24" width="1.25em" height="1.25em" aria-hidden="true"><path d={d} fill="currentColor" /></svg>;
const PLAY = "M7 4.5v15l12.5-7.5z"; const PAUSE = "M6 5h4v14H6zM14 5h4v14h-4z"; const BACK = "M6 5h3v14H6zM20 5v14L9.500 12z"; const NEXT = "M15 5h3v14h-3zM4 5v14l10.500-7z"; const CLOSE = "M6.400 5 5 6.400 10.600 12 5 17.600 6.400 19 12 13.400 17.600 19 19 17.600 13.400 12 19 6.400 17.600 5 12 10.600z";

/** Shuru karne ka button; `label` = "sab sunen" jaisa apna naam. */
export function ListenButton({ l, label, onClick, small }) { return <button type="button" className={"ls-start" + (small ? " small" : "")} onClick={onClick}><Shape d={PLAY} />{label || UI[l].listen}</button>; }

/** Neeche tika player; chal na raha ho to kuchh nahi, sirf galti ki baat. */
export function Player({ r, l, title }) {
  const u = UI[l];
  if (!r.open) return r.error ? <p className="ls-msg" role="alert">{u[r.error]}</p> : null;
  return (
    <div className="ls-bar" role="group" aria-label={u.bar}>
      <span className="ls-now"><strong>{title}</strong>{r.error ? <small role="alert">{u[r.error]}</small> : r.online ? <small>{u.online}</small> : null}</span>
      <span className="ls-keys">
        <button type="button" onClick={() => r.go(-1)} disabled={r.i === 0} aria-label={u.back} title={u.back}><Shape d={BACK} /></button>
        <button type="button" className="ls-main" onClick={r.toggle} aria-label={r.on ? u.pause : u.play} title={r.on ? u.pause : u.play}><Shape d={r.on ? PAUSE : PLAY} /></button>
        <button type="button" onClick={() => r.go(1)} disabled={r.i >= r.count - 1} aria-label={u.next} title={u.next}><Shape d={NEXT} /></button>
        <button type="button" className="ls-rate" onClick={r.pace} aria-label={`${u.rate} ${r.rate}x`} title={u.rate}>{r.rate}x</button>
        <span className="ls-count">{r.i + 1} / {r.count}</span>
        <button type="button" onClick={r.stop} aria-label={u.close} title={u.close}><Shape d={CLOSE} /></button>
      </span>
      <i className="ls-line" style={{ width: `${((r.i + 1) / r.count) * 100}%` }} />
    </div>
  );
}
