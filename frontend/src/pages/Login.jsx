import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext'
import { Alert } from '../components/ui'

export default function Login() {
  const { user, login, logout } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [role, setRole] = useState('CUSTOMER')

  if (user) return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/customer'} replace />

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const u = await login(form.email.trim(), form.password)
      if (u.role !== role) {
        logout()
        throw new Error(`This account is not a ${role === 'ADMIN' ? 'bank admin' : 'customer'} account.`)
      }
      navigate(u.role === 'ADMIN' ? '/admin' : '/customer', { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-wrap">
      <div className="auth-side">
        <h1>🏦 MyBank</h1>
        <p>Secure banking. Deposits, withdrawals and transfers in seconds.</p>
      </div>
      <form className="auth-card" onSubmit={submit}>
        <h2>Welcome back</h2>
        <p className="muted">Log in to continue</p>
        <div className="tabs" aria-label="Choose login type">
          <button type="button" className={role === 'CUSTOMER' ? 'active' : ''} onClick={() => setRole('CUSTOMER')}>Customer login</button>
          <button type="button" className={role === 'ADMIN' ? 'active' : ''} onClick={() => setRole('ADMIN')}>Admin login</button>
        </div>
        <Alert>{error}</Alert>
        <label>Email</label>
        <input
          type="email" required value={form.email}
          onChange={(e) => setForm({ ...form, email: e.target.value })}
        />
        <label>Password</label>
        <input
          type="password" required value={form.password}
          onChange={(e) => setForm({ ...form, password: e.target.value })}
        />
        <button className="btn primary" disabled={loading}>
          {loading ? 'Logging in…' : 'Log in'}
        </button>
        <p className="muted center">
          New here? <Link to="/signup">Create an account</Link>
        </p>
      </form>
    </div>
  )
}
