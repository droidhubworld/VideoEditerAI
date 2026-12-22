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
  users: (q, page, size) => call(`/api/admin/users?q=${encodeURIComponent(q || "")}&page=${page}&size=${size}`),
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
  signup: (email, password) => call("/api/auth/signup", { method: "POST", body: { email, password } }),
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
