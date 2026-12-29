import { Navigate, NavLink, Route, Routes } from "react-router-dom";
import { useAuth } from "./auth.jsx";
import { Laurel } from "./components/Ornaments.jsx";
import Login from "./pages/Login.jsx";
import Accounts from "./pages/Accounts.jsx";
import Transfer from "./pages/Transfer.jsx";
import Beneficiaries from "./pages/Beneficiaries.jsx";
import History from "./pages/History.jsx";
import Notifications from "./pages/Notifications.jsx";
import Profile from "./pages/Profile.jsx";
import Admin from "./pages/Admin.jsx";

const CUSTOMER_PAGES = [
  ["/", "Accounts", Accounts],
  ["/transfer", "Transfer", Transfer],
  ["/beneficiaries", "Beneficiaries", Beneficiaries],
  ["/history", "History", History],
  ["/notifications", "Notifications", Notifications],
  ["/profile", "Profile", Profile],
];
const ADMIN_PAGES = [["/", "Dashboard", Admin]];

export default function App() {
  const { user, logout } = useAuth();

  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  // role-based UI: the menu and the routes depend on the role (the server checks it again)
  const pages = user.role === "ADMIN" ? ADMIN_PAGES : CUSTOMER_PAGES;
  return (
    <>
      <header>
        <strong className="brand"><Laurel size={40} />WTN Bank</strong>
        <nav>
          {pages.map(([path, name]) => <NavLink key={path} to={path} end>{name}</NavLink>)}
        </nav>
        <span>{user.username} ({user.role.toLowerCase()})</span>
        <button className="secondary" onClick={logout}>Log out</button>
      </header>
      <main>
        <Routes>
          {pages.map(([path, , Page]) => <Route key={path} path={path} element={<Page />} />)}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
