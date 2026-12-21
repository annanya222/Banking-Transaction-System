import { useEffect, useState } from 'react'
import { api } from '../../api'
import { useAuth } from '../../AuthContext'
import { Alert, Badge, money, fmtDate } from '../../components/ui'

export default function CustomerAccounts() {
  const { user } = useAuth()
  const [accounts, setAccounts] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api(`/api/accounts/customer/${user.customerId}`)
      .then(setAccounts)
      .catch((e) => setError(e.message))
      .finally(() => setLoading(false))
  }, [user.customerId])

  return (
    <div className="customer-page customer-accounts-page">
      <header className="customer-page-heading">
        <div><p className="dashboard-kicker">YOUR BANKING</p><h1>My accounts</h1><p className="dashboard-subtitle">Balances and status for your bank accounts.</p></div>
      </header>
      <Alert>{error}</Alert>
      <div className="customer-info-note"><span className="note-mark">i</span><p>New account and account closure requests are unavailable in online banking. Contact the bank to request either action.</p></div>
      {loading && <p className="muted">Loading accounts…</p>}
      {!loading && !accounts.length && !error && <div className="customer-empty-state"><span className="empty-state-mark">—</span><h2>No accounts yet</h2><p>Contact the bank to open your first account.</p></div>}
      {!loading && accounts.length > 0 && <div className="customer-account-grid">
        {accounts.map((a) => (
          <div className="account-card customer-account" key={a.accountId}>
            <div className="account-card-top"><span className="account-card-label">BANK ACCOUNT</span><Badge value={a.status} /></div>
            <span className="account-number">{a.accountId}</span>
            <span className="account-balance-label">Current balance</span>
            <h3>{money(a.balance)}</h3>
            <div className="account-meta-row"><span>Opened</span><span>{fmtDate(a.createdAt)}</span></div>
            {a.status !== 'ACTIVE' && <p className="muted small account-status-note">This account is not active. Contact the bank for help.</p>}
          </div>
        ))}
      </div>}
    </div>
  )
}
