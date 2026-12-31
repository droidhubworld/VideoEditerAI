// Cloud server ke JSON API. Cookie same-origin hai; badlaav wale call me X-CSRF jata hai.
async function call(path, { method = "GET", body, csrf } = {}) {
  const res = await fetch(path, {
    method,
    credentials: "same-origin",
    headers: {
      ...(body ? { "Content-Type": "application/json" } : {}),
      ...(csrf ? { "X-CSRF": csrf } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  let data = null;
  const contentType = res.headers.get("content-type") || "";
  if (contentType.includes("application/json")) {
    try { data = await res.json(); } catch { /* khali jawab */ }
  } else if (res.ok && contentType.includes("text/html")) {
    const err = new Error("network");
    err.code = "network";
    err.status = 503;
    throw err;
  }
  if (!res.ok) {
    const err = new Error(data?.error || "badRequest");
    err.code = data?.error || "badRequest";
    err.status = res.status;
    err.detail = data?.detail;
    throw err;
  }
  return data;
}

export const adminApi = {
  login: (email, password) => call("/api/admin/login", { method: "POST", body: { email, password } }),
  logout: (csrf) => call("/api/admin/logout", { method: "POST", csrf }),
  me: () => call("/api/admin/me"),
  stats: () => call("/api/admin/stats"),
  looks: () => call("/api/admin/looks"),
  setLooks: (body, csrf) => call("/api/admin/looks", { method: "PUT", body, csrf }),
  clearLooks: (csrf) => call("/api/admin/looks", { method: "DELETE", csrf }),
  users: (q, page, size, show = "", sort = "") => call(`/api/admin/users?q=${encodeURIComponent(q || "")}&page=${page}&size=${size}&show=${show}&sort=${sort}`),
  sharedDevices: () => call("/api/admin/shared-devices"),
  user: (id) => call(`/api/admin/users/${encodeURIComponent(id)}`),
  revokeUser: (id, csrf) => call(`/api/admin/users/${encodeURIComponent(id)}/revoke`, { method: "POST", csrf }),
  unblockUser: (id, csrf) => call(`/api/admin/users/${encodeURIComponent(id)}/unblock`, { method: "POST", csrf }),
  mail: () => call("/api/admin/mail"),
  mailTest: (to, csrf) => call("/api/admin/mail-test", { method: "POST", body: { to }, csrf }),
  sendNotice: (title, body, email, csrf) => call("/api/admin/notices", { method: "POST", body: { title, body, email: email || undefined }, csrf }),
  notices: () => call("/api/admin/notices"),
  crashSettings: () => call("/api/admin/crash-settings"),
  setCrashSettings: (retentionDays, csrf) => call("/api/admin/crash-settings", { method: "PUT", body: { retentionDays }, csrf }),
  adSettings: () => call("/api/admin/ad-settings"),
  setAdSettings: (enabled, waitSec, csrf) => call("/api/admin/ad-settings", { method: "PUT", body: { enabled, waitSec }, csrf }),
  scripts: () => call("/api/admin/scripts"),
  guide: () => call("/api/admin/guide"),
  guidePut: async (id, kind, file, csrf) => {
    const res = await fetch(`/api/admin/guide/media/${id}/${kind}`, { method: "PUT", credentials: "same-origin", headers: { "X-CSRF": csrf, "Content-Type": "application/octet-stream" }, body: file });
    if (!res.ok) { const e = new Error("upload"); e.status = res.status; throw e; }
  },
  guideDelete: (id, kind, csrf) => call(`/api/admin/guide/media/${id}/${kind}`, { method: "DELETE", csrf }),
  roadmap: () => call("/api/admin/roadmap"),
  roadmapSave: (id, body, csrf) => call(`/api/admin/roadmap/${id}`, { method: "PUT", body, csrf }),
  roadmapAdd: (body, csrf) => call("/api/admin/roadmap", { method: "POST", body, csrf }),
  roadmapDelete: (id, csrf) => call(`/api/admin/roadmap/${id}`, { method: "DELETE", csrf }),
  tests: () => call("/api/admin/tests"),
  testSave: (id, body, csrf) => call(`/api/admin/tests/${id}`, { method: "PUT", body, csrf }),
  testPic: async (id, file, csrf) => {
    const res = await fetch(`/api/admin/tests/${id}/pics`, { method: "POST", credentials: "same-origin", headers: { "X-CSRF": csrf, "Content-Type": "application/octet-stream" }, body: file });
    if (!res.ok) { const e = new Error("upload"); e.status = res.status; throw e; }
    return res.json();
  },
  reportAdd: (body, csrf) => call("/api/admin/tests/reports", { method: "POST", body, csrf }),
  reportSave: (id, body, csrf) => call(`/api/admin/tests/reports/${id}`, { method: "PUT", body, csrf }),
  reportDelete: (id, csrf) => call(`/api/admin/tests/reports/${id}`, { method: "DELETE", csrf }),
  testPicDelete: (name, csrf) => call(`/api/admin/tests/pics/${name}`, { method: "DELETE", csrf }),
  editorLogs: () => call("/api/admin/editor-logs"),
  editorLog: (id) => call(`/api/admin/editor-logs/${encodeURIComponent(id)}`),
  updateEditorLog: (id, status, note, csrf) => call(`/api/admin/editor-logs/${encodeURIComponent(id)}`, { method: "PUT", body: { status, note }, csrf }),
  deleteEditorLog: (id, csrf) => call(`/api/admin/editor-logs/${encodeURIComponent(id)}`, { method: "DELETE", csrf }),
  crashes: () => call("/api/admin/crashes"),
  crash: (id) => call(`/api/admin/crashes/${encodeURIComponent(id)}`),
  deleteCrash: (id, csrf) => call(`/api/admin/crashes/${encodeURIComponent(id)}`, { method: "DELETE", csrf }),
};

export const api = {
  me: () => call("/api/auth/me"),
  signup: (email, password, name = "") => call("/api/auth/signup", { method: "POST", body: { email, password, name } }),
  login: (email, password) => call("/api/auth/login", { method: "POST", body: { email, password } }),
  logout: (csrf) => call("/api/auth/logout", { method: "POST", csrf }),
  features: () => call("/api/auth/features"),
  forgot: (email) => call("/api/auth/forgot", { method: "POST", body: { email } }),
  reset: (token, password) => call("/api/auth/reset", { method: "POST", body: { token, password } }),
  changePassword: (current, password, csrf) => call("/api/auth/password", { method: "POST", body: { current, password }, csrf }),
  deleteAccount: (password, csrf) => call("/api/auth/delete", { method: "POST", body: { password }, csrf }),
  devices: () => call("/api/devices"),
  removeDevice: (id, csrf) => call(`/api/devices/${encodeURIComponent(id)}`, { method: "DELETE", csrf }),
};
