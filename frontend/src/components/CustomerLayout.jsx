import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext'

export default function CustomerLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <div className="customer-shell">
      <header className="topbar">
        <div className="brand">🏦 MyBank</div>
        <nav>
          <NavLink to="/customer" end>Overview</NavLink>
          <NavLink to="/customer/accounts">My Accounts</NavLink>
          <NavLink to="/customer/transact">New Transaction</NavLink>
          <NavLink to="/customer/history">History</NavLink>
          <NavLink to="/customer/profile">My Profile</NavLink>
        </nav>
        <div className="topbar-user">
          <span>{user.email}</span>
          <button
            className="btn ghost"
            onClick={() => { logout(); navigate('/login') }}
          >
            Logout
          </button>
        </div>
      </header>
      <main className="page"><Outlet /></main>
    </div>
  )
}
