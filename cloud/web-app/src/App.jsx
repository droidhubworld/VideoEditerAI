import React, { lazy, Suspense, useEffect } from "react";
import { AppProvider, useApp } from "./components/AppContext.jsx";
import { RouterProvider, useRouter } from "./components/Router.jsx";
import { ConfirmProvider } from "./components/Confirm.jsx";
import Header from "./components/Header.jsx";
import Footer from "./components/Footer.jsx";
import AdminNav from "./components/AdminNav.jsx";
import Home from "./pages/Home.jsx";
import Login from "./pages/Login.jsx";
import Signup from "./pages/Signup.jsx";
import Account from "./pages/Account.jsx";
import Forgot from "./pages/Forgot.jsx";
import Reset from "./pages/Reset.jsx";
import Legal from "./pages/Legal.jsx";
import DeleteAccount from "./pages/DeleteAccount.jsx";
import Features from "./pages/Features.jsx";
import Platforms from "./pages/Platforms.jsx";
import Faq from "./pages/Faq.jsx";
import Download from "./pages/Download.jsx";
import NotFound from "./pages/NotFound.jsx";

// Admin ke page alag tukde me: aam visitor ke browser me ye code aur wireframe ka matn nahi utarta.
const AdminLogin = lazy(() => import("./pages/AdminLogin.jsx"));
const AdminDashboard = lazy(() => import("./pages/AdminDashboard.jsx"));
const AdminBugs = lazy(() => import("./pages/AdminBugs.jsx"));
const AdminAds = lazy(() => import("./pages/AdminAds.jsx"));
const AdminEditorLogs = lazy(() => import("./pages/AdminEditorLogs.jsx"));
const AdminUsers = lazy(() => import("./pages/AdminUsers.jsx"));
const AdminUser = lazy(() => import("./pages/AdminUser.jsx"));
const AdminScripts = lazy(() => import("./pages/AdminScripts.jsx"));
const AdminLooks = lazy(() => import("./pages/AdminLooks.jsx"));
const AdminGuide = lazy(() => import("./pages/AdminGuide.jsx"));
const AdminTestDocs = lazy(() => import("./pages/AdminTestDocs.jsx"));
const AdminWireframes = lazy(() => import("./pages/AdminWireframes.jsx"));

const PAGES = {
  "/": Home,
  "/features": Features,
  "/platforms": Platforms,
  "/download": Download,
  "/faq": Faq,
  "/login": Login,
  "/signup": Signup,
  "/account": Account,
  "/forgot": Forgot,
  "/reset": Reset,
  "/admin": AdminDashboard,
  "/admin/bugs": AdminBugs,
  "/admin/editor-logs": AdminEditorLogs,
  "/admin/users": AdminUsers,
  "/admin/looks": AdminLooks,
  "/admin/scripts": AdminScripts,
  "/admin/user": AdminUser,
  "/admin/guide": AdminGuide,
  "/admin/test-docs": AdminTestDocs,
  "/admin/ads": AdminAds,
  "/admin/wireframes": AdminWireframes,
  "/admin/login": AdminLogin,
  "/privacy": () => <Legal page="privacy" />,
  "/terms": () => <Legal page="terms" />,
  "/delete-account": DeleteAccount,
};

const TITLES = {
  "/login": (t) => t.login,
  "/signup": (t) => t.signupTitle,
  "/account": (t) => t.account,
  "/forgot": (t) => t.forgotTitle,
  "/reset": (t) => t.resetTitle,
  "/admin/login": (t) => t.admin.loginTitle,
  "/admin": (t) => t.admin.title,
  "/admin/bugs": (t) => t.admin.bugsLink,
  "/admin/editor-logs": () => "Editor logs",
  "/admin/users": (t) => t.admin.usersTitle,
  "/admin/user": (t) => t.admin.usersTitle,
  "/admin/guide": () => "App guide",
  "/admin/looks": () => "Reel log",
  "/admin/scripts": () => "Scripts",
  "/admin/test-docs": () => "Test docs",
  "/admin/ads": (t) => t.admin.adsTitle,
};

function Pages() {
  const { path } = useRouter();
  const { t } = useApp();
  const route = path.replace(/\/+$/, "") || "/";
  const Page = PAGES[route] || NotFound;
  // Jo page apna tab-sheershak khud nahi likhte, unka yahan (warna pichhle page ka naam reh jata tha).
  const title = PAGES[route] ? TITLES[route]?.(t) : t.nfTitle;
  useEffect(() => { if (title) document.title = `${title} · JugnuClip`; }, [title, route]);
  const loading = <main className="auth-page"><p className="muted">{t.loading}</p></main>;
  return (<><Header />{route.startsWith("/admin") && route !== "/admin/login" && PAGES[route] && <AdminNav route={route} />}<Suspense fallback={loading}><Page /></Suspense><Footer /></>);
}

export default function App() {
  return (<AppProvider><ConfirmProvider><RouterProvider><Pages /></RouterProvider></ConfirmProvider></AppProvider>);
}
