import React, { useEffect } from "react";
import AuthForm from "../components/AuthForm.jsx";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { api } from "../api/client.js";

export default function Login() {
  const { user, refresh } = useApp();
  const { navigate } = useRouter();
  useEffect(() => { if (user) navigate("/account"); }, [user, navigate]);
  return (
    <main className="auth-page">
      <AuthForm mode="login" onSubmit={async (e, p) => { await api.login(e, p); await refresh(); navigate("/account"); }} />
    </main>
  );
}
