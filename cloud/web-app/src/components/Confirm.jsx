import React, { createContext, useCallback, useContext, useEffect, useRef, useState } from "react";
import { useApp } from "./AppContext.jsx";

const Ctx = createContext(null);

/**
 * Poori साइट me ek hi sundar "pakka?" dialog (browser ke kachche window.confirm ki jagah).
 *   const confirm = useConfirm();
 *   if (await confirm({ title, message, detail, confirmText, tone: "danger" | "primary", icon })) { ... }
 * Esc / bahar dabane / Cancel = false. Keyboard se chalta hai aur screen-reader ko `alertdialog` dikhta hai.
 */
export const useConfirm = () => useContext(Ctx);

export function ConfirmProvider({ children }) {
  const [req, setReq] = useState(null);
  const confirm = useCallback((opts) => new Promise((resolve) => setReq({ ...opts, resolve })), []);
  const close = (ok) => { req?.resolve(ok); setReq(null); };
  return (
    <Ctx.Provider value={confirm}>
      {children}
      {req && <Dialog req={req} onClose={close} />}
    </Ctx.Provider>
  );
}

function Dialog({ req, onClose }) {
  const { t } = useApp();
  const okRef = useRef(null);
  const cancelRef = useRef(null);
  const danger = req.tone === "danger";

  useEffect(() => {
    // Khatarnak kaam par pehle "Cancel" par focus (galti se Enter na dab jaye)
    (danger ? cancelRef : okRef).current?.focus();
    const onKey = (e) => {
      if (e.key === "Escape") onClose(false);
      if (e.key === "Tab") { // focus dialog ke andar hi ghume
        const els = [cancelRef.current, okRef.current].filter(Boolean);
        const i = els.indexOf(document.activeElement);
        e.preventDefault(); els[(i + (e.shiftKey ? els.length - 1 : 1)) % els.length].focus();
      }
    };
    document.addEventListener("keydown", onKey);
    const prev = document.body.style.overflow; document.body.style.overflow = "hidden";
    return () => { document.removeEventListener("keydown", onKey); document.body.style.overflow = prev; };
  }, []); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="dlg-overlay" onMouseDown={(e) => { if (e.target === e.currentTarget) onClose(false); }}>
      <div className="dlg" role="alertdialog" aria-modal="true" aria-labelledby="dlg-title" aria-describedby="dlg-msg">
        <div className={"dlg-icon " + (danger ? "danger" : "primary")} aria-hidden="true">{req.icon || (danger ? "⚠️" : "❓")}</div>
        <h2 id="dlg-title">{req.title}</h2>
        {req.message && <p id="dlg-msg" className="muted">{req.message}</p>}
        {req.detail && <div className="dlg-detail">{req.detail}</div>}
        <div className="dlg-actions">
          <button ref={cancelRef} className="btn btn-ghost" onClick={() => onClose(false)}>{req.cancelText || t.cancel}</button>
          <button ref={okRef} className={"btn " + (danger ? "btn-danger" : "btn-primary")} onClick={() => onClose(true)}>{req.confirmText || t.confirm}</button>
        </div>
      </div>
    </div>
  );
}
