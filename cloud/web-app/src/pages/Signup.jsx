import React, { useEffect } from "react";
import AuthForm from "../components/AuthForm.jsx";
import { useApp } from "../components/AppContext.jsx";
import { useRouter } from "../components/Router.jsx";
import { api } from "../api/client.js";

export default function Signup() {
  const { user, setUser } = useApp();
  const { navigate } = useRouter();
  useEffect(() => { if (user) navigate("/account"); }, [user, navigate]);
  return (
    <main className="auth-page">
      <AuthForm mode="signup" onSubmit={async (e, p, n) => { setUser(await api.signup(e, p, n)); navigate("/account"); }} />
    </main>
  );
}
