import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";

/** Admin ke liye: free users ke vigyapan aur loader ka kam se kam intezaar. */
export default function AdminAds() {
  const { t } = useApp();
  const { navigate } = useRouter();
  const a = t.admin;
  const [csrf, setCsrf] = useState(null);
  const [enabled, setEnabled] = useState(true);
  const [wait, setWait] = useState(5);
  const [error, setError] = useState(null);
  const [saved, setSaved] = useState(false);

  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network"); }, [navigate]);
  useEffect(() => {
    Promise.all([adminApi.me(), adminApi.adSettings()]).then(([me, s]) => { setCsrf(me.csrf); setEnabled(s.enabled); setWait(s.waitSec); }).catch(fail);
  }, [fail]);

  async function save(e) {
    e.preventDefault(); setSaved(false); setError(null);
    try { await adminApi.setAdSettings(enabled, Number(wait), csrf); setSaved(true); } catch (err) { fail(err); }
  }

  return (
    <main className="admin container">
      <div className="admin-top">
        <h1>{a.adsTitle}</h1>
        <div className="admin-actions">
          <button className="btn btn-ghost" onClick={() => navigate("/admin")}>{a.bugsBack}</button>
        </div>
      </div>
      <p className="muted">{a.adsHint}</p>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      <form className="notice-form" onSubmit={save}>
        <label className="check-row">
          <input type="checkbox" checked={enabled} onChange={(e) => { setEnabled(e.target.checked); setSaved(false); }} />
          <span>{a.adsEnabled}</span>
        </label>
        <label htmlFor="adw">{a.adsWait}</label>
        <input id="adw" type="number" min="0" max="30" required value={wait} onChange={(e) => { setWait(e.target.value); setSaved(false); }} />
        <div className="admin-actions" style={{ marginTop: 10 }}>
          {[0, 5].map((n) => (
            <button type="button" key={n} className={Number(wait) === n ? "btn btn-primary btn-sm" : "btn btn-ghost btn-sm"} onClick={() => { setWait(n); setSaved(false); }}>{n}s</button>
          ))}
        </div>
        <p className="field-hint">{a.adsWaitHint}</p>
        <button className="btn btn-primary" disabled={!csrf}>{a.keepSave}</button>
        {saved && <p className="ok">{a.keepSaved}</p>}
      </form>
      <p className="muted">{a.adsNoNetwork}</p>
    </main>
  );
}
