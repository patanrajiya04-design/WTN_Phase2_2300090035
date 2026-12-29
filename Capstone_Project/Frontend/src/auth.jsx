import { createContext, useContext, useState } from "react";
import { api, session } from "./api.js";

const AuthContext = createContext(null);
export const useAuth = () => useContext(AuthContext);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(session.get());

  // mode is "login" or "register"
  async function signIn(mode, form) {
    const result = await api("/auth/" + mode, { method: "POST", body: form });
    session.set(result);
    setUser(result);
  }

  function logout() {
    session.clear();
    setUser(null);
  }

  return <AuthContext.Provider value={{ user, signIn, logout }}>{children}</AuthContext.Provider>;
}
