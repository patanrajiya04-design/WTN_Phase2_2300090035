import { useState } from "react";
import { useAuth } from "../auth.jsx";
import Notice from "../components/Notice.jsx";

const REGISTER_FIELDS = [
  ["fullName", "Full name", { required: true }],
  ["email", "Email", { type: "email", required: true }],
  ["phone", "Phone (10 digits)", { pattern: "\\d{10}", required: true }],
];

export default function Login() {
  const { signIn } = useAuth();
  const [mode, setMode] = useState("login");
  const [error, setError] = useState("");
  const register = mode === "register";

  async function submit(event) {
    event.preventDefault();
    setError("");
    try {
      await signIn(mode, Object.fromEntries(new FormData(event.target)));
    } catch (e) {
      setError(e.message);
    }
  }

  return (
    <main className="narrow">
      <h1>WTN Bank</h1>
      <form className="card" onSubmit={submit}>
        <h2>{register ? "Open your login" : "Sign in"}</h2>
        <label>Username<input name="username" autoComplete="username" required /></label>
        <label>
          Password
          <input name="password" type="password" required minLength={register ? 8 : undefined}
            autoComplete={register ? "new-password" : "current-password"} />
        </label>
        {register && REGISTER_FIELDS.map(([name, label, props]) => (
          <label key={name}>{label}<input name={name} {...props} /></label>
        ))}
        <Notice error={error} />
        <button>{register ? "Register" : "Sign in"}</button>
        <button type="button" className="link" onClick={() => { setMode(register ? "login" : "register"); setError(""); }}>
          {register ? "I already have a login" : "New customer? Register"}
        </button>
      </form>
    </main>
  );
}
