import { Link, useNavigate } from "react-router-dom";
import { clearAuth } from "../api/client";

export default function Layout({ children }: { children: React.ReactNode }) {
  const navigate = useNavigate();
  const username = localStorage.getItem("username");
  return (
    <div className="app">
      <header className="header">
        <Link to="/" className="brand">Менеджер задач</Link>
        <div className="header-right">
          <span className="muted">{username}</span>
          <button className="btn ghost" onClick={() => { clearAuth(); navigate("/login"); }}>Выйти</button>
        </div>
      </header>
      <main className="main">{children}</main>
    </div>
  );
}