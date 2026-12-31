import React, { Suspense, useEffect } from "react";
import { AppProvider, useApp } from "./components/AppContext.jsx";
import { RouterProvider, useRouter } from "./components/Router.jsx";
import { ConfirmProvider } from "./components/Confirm.jsx";
import Header from "./components/Header.jsx";
import Footer from "./components/Footer.jsx";
import AdminNav from "./components/AdminNav.jsx";
import PageGuard, { page } from "./components/PageGuard.jsx";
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
const AdminLogin = page(() => import("./pages/AdminLogin.jsx"));
const AdminDashboard = page(() => import("./pages/AdminDashboard.jsx"));
const AdminBugs = page(() => import("./pages/AdminBugs.jsx"));
const AdminAds = page(() => import("./pages/AdminAds.jsx"));
const AdminEditorLogs = page(() => import("./pages/AdminEditorLogs.jsx"));
const AdminUsers = page(() => import("./pages/AdminUsers.jsx"));
const AdminUser = page(() => import("./pages/AdminUser.jsx"));
const AdminScripts = page(() => import("./pages/AdminScripts.jsx"));
const AdminLooks = page(() => import("./pages/AdminLooks.jsx"));
const AdminGuide = page(() => import("./pages/AdminGuide.jsx"));
const AdminRoadmap = page(() => import("./pages/AdminRoadmap.jsx"));
const AdminTestDocs = page(() => import("./pages/AdminTestDocs.jsx"));
const AdminWireframes = page(() => import("./pages/AdminWireframes.jsx"));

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
  "/admin/roadmap": AdminRoadmap,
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
  "/admin/roadmap": () => "Roadmap",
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
  return (<><Header />{route.startsWith("/admin") && route !== "/admin/login" && PAGES[route] && <AdminNav route={route} />}<PageGuard key={route} t={t}><Suspense fallback={loading}><Page /></Suspense></PageGuard><Footer /></>);
}

export default function App() {
  return (<AppProvider><ConfirmProvider><RouterProvider><Pages /></RouterProvider></ConfirmProvider></AppProvider>);
}
