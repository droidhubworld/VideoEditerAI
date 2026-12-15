import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { STRINGS, initialLang } from "../i18n/strings.js";
import { api } from "../api/client.js";

const Ctx = createContext(null);
export const useApp = () => useContext(Ctx);

/** Bhasha aur login ki haalat poore ऐप me. `user` = null (login nahi) ya {email, plan, csrf, key}. */
export function AppProvider({ children }) {
  const [lang, setLangState] = useState(initialLang);
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);

  const setLang = useCallback((l) => { localStorage.setItem("vm_lang", l); setLangState(l); }, []);
  useEffect(() => { document.documentElement.lang = lang; }, [lang]);

  const refresh = useCallback(async () => {
    try { setUser(await api.me()); } catch { setUser(null); } finally { setReady(true); }
  }, []);
  useEffect(() => { refresh(); }, [refresh]);

  const value = useMemo(() => ({ lang, setLang, t: STRINGS[lang], user, setUser, ready, refresh }), [lang, setLang, user, ready, refresh]);
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}
