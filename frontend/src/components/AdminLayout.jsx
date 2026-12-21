import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext'

const panels = [
  ['', 'Dashboard', 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z'],
  ['/customers', 'Customers', 'M13 8a4 4 0 1 1-8 0 4 4 0 1 1 8 0 M2 21v-2a5 5 0 0 1 5-5h4a5 5 0 0 1 5 5v2 M17 5a4 4 0 0 1 0 7 M18 15q4 1 4 6'],
  ['/accounts', 'Accounts', 'M3 5h18v14H3z M3 10h18 M6 15h4'],
  ['/transactions', 'Transactions', 'M3 7h17l-4-4 M21 17H4l4 4'],
  ['/failures', 'Failure Recordings', 'M12 3 2 21h20z M12 10v4 M12 17v.5'],
  ['/audit-logs', 'Audit Logs', 'M5 3h14v18H5z M9 8h6 M9 12h6 M9 16h4'],
]

export default function AdminLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <div className="admin-shell">
      <aside className="sidebar">
        <div className="brand">
          <svg aria-hidden="true" width="34" height="34" viewBox="0 0 32 32" fill="currentColor">
            <path d="M16 2 2 10v2h28v-2zM5 14h4v10H5zm9 0h4v10h-4zm9 0h4v10h-4z" />
            <path fill="#ff7881" d="M2 26h28v3H2z" />
          </svg>
          Bank Admin
        </div>
        <nav aria-label="Administration">
          {panels.map(([path, label, icon]) => (
            <NavLink key={path} to={`/admin${path}`} end={!path}>
              <svg aria-hidden="true" width="19" height="19" viewBox="0 0 24 24" fill="none"
                stroke="currentColor" strokeWidth="1.8" strokeLinejoin="round" strokeLinecap="round">
                <path d={icon} />
              </svg>
              {label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <small>{user.email}</small>
          <button onClick={() => { logout(); navigate('/login') }}>Logout</button>
        </div>
      </aside>
      <main className="page"><Outlet /></main>
    </div>
  )
}
