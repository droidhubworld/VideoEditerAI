import React, { useCallback, useEffect, useState } from "react";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { adminApi } from "../api/client.js";
import { Avatar, Who, Shared, fmtBytes, userPath, whenIn } from "../components/DashParts.jsx";
import "../styles/dash.css";

const SIZE = 25;

/** Saare users: khoj, chhantai, kram. Pankti dabane par us user ka apna page. */
export default function AdminUsers() {
  const { t, lang } = useApp(); const { navigate } = useRouter(); const a = t.admin, d = a.dash;
  const [q, setQ] = useState(""); const [show, setShow] = useState(() => new URLSearchParams(window.location.search).get("show") || ""); const [sort, setSort] = useState("");
  const [page, setPage] = useState(0); const [list, setList] = useState(null); const [mates, setMates] = useState([]); const [error, setError] = useState(null);
  const when = whenIn(lang, a.never), day = (ms) => new Date(ms).toLocaleDateString(lang === "hi" ? "hi-IN" : "en-IN");
  const fail = useCallback((e) => { if (e.status === 401) navigate("/admin/login"); else setError(e.status ? e.code : "network"); }, [navigate]);
  // likhte waqt har akshar par nahi; purana jawab naye par na chadhe
  useEffect(() => { let live = true; const wait = setTimeout(() => adminApi.users(q, page, SIZE, show, sort).then((x) => live && setList(x)).catch((e) => live && fail(e)), q ? 250 : 0); return () => { live = false; clearTimeout(wait); }; }, [q, page, show, sort, fail]);
  useEffect(() => { adminApi.sharedDevices().then(setMates).catch(fail); }, [fail]);
  const pick = (x) => { setShow(x); setPage(0); window.history.replaceState({}, "", "/admin/users" + (x ? `?show=${x}` : "")); };
  const pages = Math.max(1, Math.ceil((list?.total || 0) / SIZE));

  return (
    <main className="admin container dash">
      <button className="dh-back" onClick={() => navigate("/admin")}>← {d.back}</button>
      <h1>{a.usersTitle} {list && <span className="dh-count">{list.total}</span>}</h1>
      {error && <div className="alert" role="alert">{t.errors[error] || t.errors.badRequest}</div>}
      <div className="dh-filter">
        <input type="search" placeholder={a.search} aria-label={a.search} value={q} onChange={(e) => { setQ(e.target.value); setPage(0); }} />
        <div role="group">{Object.entries(d.show).map(([k, n]) => <button key={k} className={k === show ? "on" : ""} aria-pressed={k === show} onClick={() => pick(k)}>{n}{k === "shared" && mates.length > 0 ? ` · ${mates.length}` : ""}</button>)}</div>
        <label>{d.sortBy} <select value={sort} onChange={(e) => { setSort(e.target.value); setPage(0); }}>{Object.entries(d.sort).map(([k, n]) => <option key={k} value={k}>{n}</option>)}</select></label>
      </div>
      {show === "shared" && mates.length > 0 && <Shared list={mates} d={d} when={when} onPick={(id) => navigate(userPath(id))} />}
      {!list ? <p className="muted">{t.loading}</p> : <div className="table-wrap">
        <table className="users dh-users">
          <thead><tr><th>{a.colEmail}</th><th>{a.colJoined}</th><th>{a.colKey}</th><th>{a.colLastSeen}</th><th>{a.colApp}</th><th>{a.colJobs}</th><th>{a.colData}</th></tr></thead>
          <tbody>
            {list.items.length === 0 && <tr><td colSpan={7} className="muted">{a.noUsers}</td></tr>}
            {list.items.map((u) => (
              <tr key={u.id} onClick={() => navigate(userPath(u.id))}>
                <td data-label={a.colEmail}><a className="dh-who" href={userPath(u.id)} onClick={(e) => { if (e.metaKey || e.ctrlKey || e.shiftKey) return e.stopPropagation(); e.preventDefault(); }}><Avatar email={u.email} /><Who u={u} /></a></td>
                <td data-label={a.colJoined}>{day(u.createdAt)}</td>
                <td data-label={a.colKey}><span className={"pill " + u.key}>{u.key === "active" ? a.keyActive : u.key === "revoked" ? a.keyRevoked : a.keyNone}</span></td>
                <td data-label={a.colLastSeen}>{when(u.lastSeen)}</td>
                <td data-label={a.colApp}>{u.platform ? `${u.platform} ${u.appVersion || ""}` : "—"}{u.devices > 1 ? ` (+${u.devices - 1})` : ""}{u.sharedWith > 0 && <span className="dh-badge">{d.sharedBadge(u.sharedWith)}</span>}</td>
                <td data-label={a.colJobs} className="mono">{u.jobs30d}</td>
                <td data-label={a.colData} className="mono">{fmtBytes(u.downloadBytes30d)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>}
      {pages > 1 && <div className="pager"><button className="btn btn-ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>{a.prev}</button><span className="muted">{a.page} {page + 1} {a.of} {pages}</span><button className="btn btn-ghost" disabled={page + 1 >= pages} onClick={() => setPage(page + 1)}>{a.next}</button></div>}
    </main>
  );
}
