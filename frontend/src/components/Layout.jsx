import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'

export default function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <NavLink to="/" className="brand">◎ Goal Tracker</NavLink>
          <nav>
            <NavLink to="/" end>Dashboard</NavLink>
            <NavLink to="/goals">Obiective</NavLink>
            <NavLink to="/tasks">Task-uri</NavLink>
            <NavLink to="/stats">Statistici</NavLink>
          </nav>
          <div className="user">
            <span className="muted email">{user.email}</span>
            <button className="btn ghost small" onClick={() => { logout(); navigate('/login') }}>
              Ieșire
            </button>
          </div>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  )
}
