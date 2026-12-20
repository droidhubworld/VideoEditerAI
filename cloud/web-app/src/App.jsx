import React from "react";
import { AppProvider } from "./components/AppContext.jsx";
import { RouterProvider, useRouter } from "./components/Router.jsx";
import { ConfirmProvider } from "./components/Confirm.jsx";
import Header from "./components/Header.jsx";
import Footer from "./components/Footer.jsx";
import Home from "./pages/Home.jsx";
import Login from "./pages/Login.jsx";
import Signup from "./pages/Signup.jsx";
import Account from "./pages/Account.jsx";
import Forgot from "./pages/Forgot.jsx";
import Reset from "./pages/Reset.jsx";
import AdminLogin from "./pages/AdminLogin.jsx";
import AdminDashboard from "./pages/AdminDashboard.jsx";
import AdminBugs from "./pages/AdminBugs.jsx";
import AdminAds from "./pages/AdminAds.jsx";
import AdminEditorLogs from "./pages/AdminEditorLogs.jsx";
import AdminTestDocs from "./pages/AdminTestDocs.jsx";
import Legal from "./pages/Legal.jsx";
import DeleteAccount from "./pages/DeleteAccount.jsx";

const PAGES = { "/": Home, "/login": Login, "/signup": Signup, "/account": Account, "/forgot": Forgot, "/reset": Reset, "/admin": AdminDashboard, "/admin/bugs": AdminBugs, "/admin/editor-logs": AdminEditorLogs, "/admin/test-docs": AdminTestDocs, "/admin/ads": AdminAds, "/admin/login": AdminLogin,
  "/privacy": () => <Legal page="privacy" />, "/terms": () => <Legal page="terms" />, "/delete-account": DeleteAccount };

function Pages() {
  const { path } = useRouter();
  const Page = PAGES[path.replace(/\/+$/, "") || "/"] || Home;
  return (<><Header /><Page /><Footer /></>);
}

export default function App() {
  return (<AppProvider><ConfirmProvider><RouterProvider><Pages /></RouterProvider></ConfirmProvider></AppProvider>);
}
