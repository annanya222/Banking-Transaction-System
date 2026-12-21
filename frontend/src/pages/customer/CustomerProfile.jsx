import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, fmtDate } from '../../components/ui'

export default function CustomerProfile() {
  const [profile, setProfile] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    api('/api/auth/me')
      .then((current) => Promise.all([
        Promise.resolve(current),
        current.customerId
          ? api(`/api/accounts/customer/${current.customerId}`)
          : Promise.resolve([]),
      ]))
      .then(([current, accounts]) => setProfile({
        ...current,
        fullName: accounts[0]?.customerName ?? null,
        accounts,
      }))
      .catch((err) => setError(err.message))
  }, [])

  return (
    <div className="customer-page profile-page">
      <header className="customer-page-heading">
        <div><p className="dashboard-kicker">PERSONAL DETAILS</p><h1>My profile</h1><p className="dashboard-subtitle">Your customer information linked to online banking.</p></div>
      </header>
      <Alert>{error}</Alert>
      {!profile && !error && <p className="muted">Loading profile…</p>}
      {profile && (
        <div className="profile-card">
          <div className="profile-card-heading"><span className="profile-avatar">{profile.fullName?.trim()?.[0]?.toUpperCase() || 'C'}</span><div><span className="profile-overline">CUSTOMER PROFILE</span><h2>{profile.fullName ?? 'Customer details'}</h2><span className="profile-email">{profile.email}</span></div></div>
          <dl className="profile-grid">
            <dt>Full name</dt><dd>{profile.fullName ?? 'Unavailable from customer APIs'}</dd>
            <dt>Customer ID</dt><dd>{profile.customerId ?? 'Not linked'}</dd>
            <dt>Email</dt><dd>{profile.email}</dd>
          </dl>
          <p className="muted small profile-note">Account dates are the dates each account was opened. The backend does not expose phone number or customer registration date to customer accounts, and does not support customer profile edits.</p>
        </div>
      )}
    </div>
  )
}
