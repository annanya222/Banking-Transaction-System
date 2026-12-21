import { useState } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../AuthContext'
import { Alert } from '../components/ui'

export default function Signup() {
  const { user, signup } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ email: '', password: '', confirm: '' })
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  if (user) return <Navigate to={user.role === 'ADMIN' ? '/admin' : '/customer'} replace />

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    if (form.password.length < 8) return setError('Password must be at least 8 characters.')
    if (form.password !== form.confirm) return setError('Passwords do not match.')

    setLoading(true)
    try {
      const u = await signup(form.email.trim(), form.password)
      navigate(u.role === 'ADMIN' ? '/admin' : '/customer', { replace: true })
    } catch (err) {
      setError(
        err.message.includes('Customer not found')
          ? 'No customer profile exists for this email yet. Please ask the bank to create your customer profile first, then sign up with the same email.'
          : err.message
      )
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-wrap">
      <div className="auth-side">
        <h1>🏦 MyBank</h1>
        <p>Create your online banking login using the email registered with the bank.</p>
      </div>
      <form className="auth-card" onSubmit={submit}>
        <h2>Create account</h2>
        <p className="muted">Use the email your bank has on file</p>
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
        <label>Confirm password</label>
        <input
          type="password" required value={form.confirm}
          onChange={(e) => setForm({ ...form, confirm: e.target.value })}
        />
        <button className="btn primary" disabled={loading}>
          {loading ? 'Creating…' : 'Sign up'}
        </button>
        <p className="muted center">
          Already registered? <Link to="/login">Log in</Link>
        </p>
      </form>
    </div>
  )
}