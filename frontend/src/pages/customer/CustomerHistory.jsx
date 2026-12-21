import { useEffect, useState } from 'react'
import { api } from '../../api'
import { useAuth } from '../../AuthContext'
import { Alert, Pager, TxnTable, pageInfo } from '../../components/ui'

const PAGE_SIZE = 10

export default function CustomerHistory() {
  const { user } = useAuth()
  const [accounts, setAccounts] = useState([])
  const [accountId, setAccountId] = useState('')
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [accountsError, setAccountsError] = useState('')
  const [accountsLoaded, setAccountsLoaded] = useState(false)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    api(`/api/accounts/customer/${user.customerId}`)
      .then((customerAccounts) => { setAccounts(customerAccounts); setAccountsLoaded(true) })
      .catch((e) => { setAccountsError(e.message); setAccountsLoaded(true) })
  }, [user.customerId])

  useEffect(() => {
    if (!accountId && !accountsLoaded) return
    let current = true
    setLoading(true)
    setData(null)
    setError('')
    const request = accountId
      ? api(`/api/transactions/account/${encodeURIComponent(accountId)}`, {
          params: { page, size: PAGE_SIZE, sortBy: 'createdAt', direction: 'desc' },
        })
      : Promise.all(accounts.map((account) =>
          api(`/api/transactions/account/${encodeURIComponent(account.accountId)}`, {
            params: { page: 0, size: (page + 1) * PAGE_SIZE + 1, sortBy: 'createdAt', direction: 'desc' },
          })
        )).then((results) => {
          const unique = new Map()
          results.forEach((result) => pageInfo(result).rows.forEach((transaction) => {
            unique.set(transaction.transactionId, transaction)
          }))
          const ordered = [...unique.values()].sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp))
          const start = page * PAGE_SIZE
          const hasMore = ordered.length > start + PAGE_SIZE
          return {
            content: ordered.slice(start, start + PAGE_SIZE),
            totalPages: page + (hasMore ? 2 : 1),
            totalElements: ordered.length,
          }
        })
    request
      .then((d) => { if (current) setData(d) })
      .catch((e) => { if (current) setError(e.message) })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [accountId, accounts, accountsLoaded, page])

  const { rows, totalPages } = pageInfo(data)

  return (
    <div className="customer-page history-page">
      <header className="customer-page-heading">
        <div><p className="dashboard-kicker">YOUR ACTIVITY</p><h1>Transaction history</h1><p className="dashboard-subtitle">Review activity across your accounts. Transfers between your accounts appear once.</p></div>
      </header>
      <div className="history-filter-panel">
        <label htmlFor="history-account">Account</label>
        <div className="history-select-wrap">
          <span className="filter-icon" aria-hidden="true">FILTER</span>
          <select id="history-account" value={accountId} onChange={(e) => { setAccountId(e.target.value); setPage(0) }}>
            <option value="">All my accounts</option>
            {accounts.map((a) => <option key={a.accountId} value={a.accountId}>{a.accountId}</option>)}
          </select>
        </div>
      </div>
      {/* Keep transaction data inside a scrollable card on narrow screens. */}
      <div className="history-results">
      <div className="history-results-heading"><h2>Activity</h2>{data && !loading && <span>{data.totalElements ?? rows.length} transaction(s)</span>}</div>
      <Alert>{error || accountsError}</Alert>
      <div className="activity-card">
        {loading
          ? <p className="muted activity-loading">Loading transaction history…</p>
          : error
            ? <p className="muted activity-loading">Could not load transaction history.</p>
            : <TxnTable rows={rows} />}
      </div>
      <Pager page={page} totalPages={totalPages} onChange={setPage} />
      </div>
    </div>
  )
}
