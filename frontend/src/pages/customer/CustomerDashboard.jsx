import { useEffect, useState } from 'react'
import { api } from '../../api'
import { useAuth } from '../../AuthContext'
import { Alert, Stat, TxnTable, money, pageInfo } from '../../components/ui'

export default function CustomerDashboard() {
  const { user } = useAuth()
  const [summary, setSummary] = useState(null)
  const [recent, setRecent] = useState(null)
  const [accounts, setAccounts] = useState(null)
  const [errors, setErrors] = useState({})

  useEffect(() => {
    const id = user.customerId
    let current = true
    const load = (key, request, save) => request
      .then((value) => { if (current) save(value) })
      .catch((err) => { if (current) setErrors((old) => ({ ...old, [key]: err.message })) })

    load('summary', api(`/api/dashboard/summary/${id}`), setSummary)
    api(`/api/accounts/customer/${id}`)
      .then(async (customerAccounts) => {
        if (!current) return
        setAccounts(customerAccounts)
        if (!customerAccounts.length) {
          setRecent([])
          return
        }

        const results = await Promise.allSettled(customerAccounts.map((account) =>
          api(`/api/transactions/account/${encodeURIComponent(account.accountId)}`, {
            params: { page: 0, size: 6, sortBy: 'createdAt', direction: 'desc' },
          })
        ))
        if (!current) return
        const successful = results.filter((result) => result.status === 'fulfilled')
        const failed = results.filter((result) => result.status === 'rejected')
        const unique = new Map()
        successful.forEach((result) => pageInfo(result.value).rows.forEach((transaction) => {
          unique.set(transaction.transactionId, transaction)
        }))
        setRecent([...unique.values()]
          .sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp))
          .slice(0, 5))
        if (failed.length) {
          setErrors((old) => ({
            ...old,
            transactions: successful.length
              ? `${failed.length} account history request(s) failed.`
              : failed[0].reason.message,
          }))
        }
      })
      .catch((err) => {
        if (current) setErrors((old) => ({ ...old, accounts: err.message }))
      })
    return () => { current = false }
  }, [user.customerId])

  const error = Object.entries(errors).map(([key, message]) => `${key}: ${message}`).join(' · ')
  const totalBalance = accounts?.reduce((sum, account) => sum + Number(account.balance || 0), 0)

  return (
    <div className="customer-dashboard">
      <div className="dashboard-heading">
        <div>
          <p className="dashboard-kicker">YOUR BANKING, AT A GLANCE</p>
          <h1>Welcome back</h1>
          <p className="dashboard-subtitle">Here’s your account activity and balance summary.</p>
        </div>
      </div>
      {/* <Alert>{error}</Alert> */}
      <section className="balance-panel">
        <div className="balance-panel-copy">
          <span className="balance-label">Total available balance</span>
          <strong>{accounts ? money(totalBalance) : errors.accounts ? 'Unavailable' : 'Loading…'}</strong>
          <span className="balance-caption">
            {accounts
              ? `Across ${accounts.length} account${accounts.length === 1 ? '' : 's'}`
              : errors.accounts ? errors.accounts : 'Loading your account balances'}
          </span>
        </div>
        {accounts?.some((account) => account.status === 'ACTIVE')
          ? <a className="balance-action" href="/customer/transact">Make a transaction <span aria-hidden="true">↗</span></a>
          : <span className="balance-action unavailable">No active accounts</span>}
        <span className="balance-decoration" aria-hidden="true" />
      </section>
      {summary && (
        <div className="customer-stat-grid">
          <Stat label="Deposits" value={summary.totalDeposits} />
          <Stat label="Withdrawals" value={summary.totalWithdrawals} />
          <Stat label="Transfers" value={summary.totalTransfers} />
          <Stat label="Failed attempts" value={summary.failedTransactions} />
        </div>
      )}

      <section className="dashboard-section">
        <div className="section-heading">
          <div><p className="dashboard-kicker">YOUR MONEY</p><h2>My accounts</h2></div>
          <a className="section-link" href="/customer/accounts">View all accounts <span aria-hidden="true">→</span></a>
        </div>
      {accounts?.length ? (
        <div className="customer-account-grid">
          {accounts.map((account) => (
            <div className="account-card customer-account" key={account.accountId}>
              <div className="account-card-top">
                <span className="account-card-label">BANK ACCOUNT</span>
                <span className={`badge ${String(account.status).toLowerCase()}`}>{account.status}</span>
              </div>
              <span className="account-number">{account.accountId}</span>
              <span className="account-balance-label">Available balance</span>
              <h3>{money(account.balance)}</h3>
              {account.status === 'ACTIVE'
                ? <a className="account-action" href="/customer/transact">Use this account <span aria-hidden="true">→</span></a>
                : <span className="account-inactive-note">Transactions unavailable while inactive</span>}
            </div>
          ))}
        </div>
      ) : accounts ? <p className="muted">No accounts available.</p>
        : <p className="muted">{errors.accounts ? `Accounts unavailable: ${errors.accounts}` : 'Loading accounts…'}</p>}
      </section>

      <section className="dashboard-section activity-section">
        <div className="section-heading">
          <div><p className="dashboard-kicker">LATEST ACTIVITY</p><h2>Recent transactions</h2></div>
          <a className="section-link" href="/customer/history">Full history <span aria-hidden="true">→</span></a>
        </div>
        <div className="activity-card">
          {recent ? <TxnTable rows={recent} /> : <p className="muted activity-loading">{errors.transactions ? `Recent transactions unavailable: ${errors.transactions}` : 'Loading recent transactions…'}</p>}
        </div>
      </section>
    </div>
  )
}
