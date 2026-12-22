import React, { createContext, useContext, useEffect, useState } from "react";

// Chhota apna router (koi library nahi): History API par chalta hai.
const RouterCtx = createContext(null);

export function RouterProvider({ children }) {
  const [path, setPath] = useState(window.location.pathname);
  useEffect(() => {
    const on = () => setPath(window.location.pathname);
    window.addEventListener("popstate", on);
    return () => window.removeEventListener("popstate", on);
  }, []);
  const navigate = (to) => {
    // `path` me sirf pathname rahe: ?query ya #hash saath aaya to page ka naam mel nahi khata aur Home khul jata tha.
    const url = new URL(to, window.location.origin);
    const { pathname, search, hash } = window.location;
    if (url.pathname + url.search + url.hash === pathname + search + hash) return;
    window.history.pushState({}, "", url.pathname + url.search + url.hash);
    setPath(url.pathname);
    window.scrollTo(0, 0);
  };
  return <RouterCtx.Provider value={{ path, navigate }}>{children}</RouterCtx.Provider>;
}

export const useRouter = () => useContext(RouterCtx);

export function Link({ to, children, className, ...rest }) {
  const { navigate } = useRouter();
  return (
    <a href={to} className={className} {...rest}
       onClick={(e) => {
         if (e.metaKey || e.ctrlKey || e.shiftKey || e.button !== 0) return;
         e.preventDefault();
         navigate(to);
       }}>
      {children}
    </a>
  );
}
