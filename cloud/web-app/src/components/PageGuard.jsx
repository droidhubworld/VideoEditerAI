import React, { Component, lazy } from "react";

const KEY = "vm_fresh";
/**
 * Alag tukde wala page. Naya build aane par purane khule tab ko apni purani file nahi milti (jaise logout ke baad login page):
 * tab poora page ek baar khud taaza ho jata hai. 20 second me dobara wahi ho to ruk jao, warna ghoomta rahega.
 */
export const page = (load) => lazy(() => load().catch((e) => {
  let last = 0; try { last = Number(sessionStorage.getItem(KEY)) || 0; sessionStorage.setItem(KEY, String(Date.now())); } catch { last = Date.now(); }
  if (Date.now() - last < 20000) throw e;
  window.location.reload();
  return new Promise(() => {});
}));

/** Koi page toote to khali screen nahi: header rahe, aur saaf baat ke saath dobara kholne ka button. */
export default class PageGuard extends Component {
  state = { broken: false };
  static getDerivedStateFromError() { return { broken: true }; }
  render() {
    const { t, children } = this.props;
    if (!this.state.broken) return children;
    return <main className="auth-page"><div className="auth-card" role="alert"><h1>{t.brokenTitle}</h1><p className="muted">{t.brokenText}</p><button type="button" className="btn btn-primary" onClick={() => window.location.reload()}>{t.brokenBtn}</button></div></main>;
  }
}
