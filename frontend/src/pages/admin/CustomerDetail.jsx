import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, Badge, Modal, Pager, TxnTable, fmtDate, money, pageInfo } from '../../components/ui'

const PAGE_SIZE = 10
const MAX_ALL = 25 // above this many accounts, "All accounts" is not offered (too many queries)

// Fetches the latest 100 transactions of each account (10 requests at a time) and merges them.
async function fetchMerged(accts) {
  const BATCH = 10
  let all = []
  let truncated = false

  for (let i = 0; i < accts.length; i += BATCH) {
    const results = await Promise.all(
      accts.slice(i, i + BATCH).map((a) =>
        api('/api/transactions/filter', {
          params: { accountId: a.accountId, page: 0, size: 100, sortBy: 'createdAt', direction: 'desc' },
        })
      )
    )
    results.forEach((r) => {
      const info = pageInfo(r)
      if (info.total > info.rows.length) truncated = true
      all = all.concat(info.rows)
    })
  }

  // A transfer between two of the customer's own accounts appears twice, so de-duplicate.
  const seen = new Set()
  const rows = []
  all.forEach((t) => {
    if (!seen.has(t.transactionId)) {
      seen.add(t.transactionId)
      rows.push(t)
    }
  })
  rows.sort((a, b) => new Date(b.timestamp) - new Date(a.timestamp))
  return { rows, truncated }
}

export default function CustomerDetail({ customer, active, accounts, onClose }) {
  const [tab, setTab] = useState('profile')

  const canAll = accounts.length > 0 && accounts.length <= MAX_ALL
  const [sel, setSel] = useState(canAll ? '' : accounts[0]?.accountId || '')
  const [page, setPage] = useState(0)
  const [single, setSingle] = useState(null)
  const [merged, setMerged] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const totalBalance = accounts.reduce((s, a) => s + Number(a.balance), 0)
  const activeAccounts = accounts.filter((a) => a.status === 'ACTIVE').length

  // One account selected: the server pages through its full history.
  useEffect(() => {
    if (tab !== 'transactions' || !sel) return
    let off = false
    setLoading(true)
    setError('')
    api('/api/transactions/filter', {
      params: { accountId: sel, page, size: PAGE_SIZE, sortBy: 'createdAt', direction: 'desc' },
    })
      .then((d) => { if (!off) setSingle(pageInfo(d)) })
      .catch((e) => { if (!off) setError(e.message) })
      .finally(() => { if (!off) setLoading(false) })
    return () => { off = true }
  }, [tab, sel, page])

  // "All accounts" selected: merge every account's recent history, then page it here.
  useEffect(() => {
    if (tab !== 'transactions' || sel || !canAll) return
    let off = false
    setLoading(true)
    setError('')
    fetchMerged(accounts)
      .then((r) => { if (!off) setMerged(r) })
      .catch((e) => { if (!off) setError(e.message) })
      .finally(() => { if (!off) setLoading(false) })
    return () => { off = true }
  }, [tab, sel])

  const changeAccount = (value) => {
    setSel(value)
    setPage(0)
    setSingle(null)
  }

  let rows = []
  let totalPages = 0
  let total = 0
  if (sel) {
    rows = single?.rows ?? []
    totalPages = single?.totalPages ?? 0
    total = single?.total ?? 0
  } else if (merged) {
    total = merged.rows.length
    totalPages = Math.ceil(total / PAGE_SIZE)
    rows = merged.rows.slice(page * PAGE_SIZE, (page + 1) * PAGE_SIZE)
  }

  return (
    <Modal title={`${customer.fullName} · Customer #${customer.customerId}`} onClose={onClose} wide>
      <div className="tabs">
        {[
          ['profile', 'Profile'],
          ['accounts', `Accounts (${accounts.length})`],
          ['transactions', 'Transactions'],
        ].map(([key, label]) => (
          <button key={key} type="button" className={tab === key ? 'active' : ''} onClick={() => setTab(key)}>
            {label}
          </button>
        ))}
      </div>

      {tab === 'profile' && (
        <dl className="profile-grid">
          <dt>Customer ID</dt><dd>{customer.customerId}</dd>
          <dt>Full name</dt><dd>{customer.fullName}</dd>
          <dt>Email</dt><dd>{customer.email ?? '-'}</dd>
          <dt>Phone</dt><dd>{customer.phone ?? '-'}</dd>
          <dt>Customer since</dt><dd>{fmtDate(customer.createdAt)}</dd>
          <dt>Status</dt>
          <dd><Badge value={active ? 'ACTIVE' : 'INACTIVE'} /> {active ? '' : 'Deactivated'}</dd>
          <dt>Accounts</dt><dd>{accounts.length} total · {activeAccounts} active</dd>
          <dt>Total balance</dt><dd><strong>{money(totalBalance)}</strong></dd>
        </dl>
      )}

      {tab === 'accounts' && (
        accounts.length ? (
          <div className="scroll-y">
            <table>
              <thead><tr><th>Account No.</th><th>Balance</th><th>Status</th><th>Opened</th></tr></thead>
              <tbody>
                {accounts.map((a) => (
                  <tr key={a.accountId}>
                    <td className="mono">{a.accountId}</td>
                    <td>{money(a.balance)}</td>
                    <td><Badge value={a.status} /></td>
                    <td>{fmtDate(a.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <p className="muted">This customer has no accounts.</p>
        )
      )}

      {tab === 'transactions' && (
        !accounts.length ? (
          <p className="muted">No accounts, so no transactions.</p>
        ) : (
          <>
            <div className="toolbar">
              <select value={sel} onChange={(e) => changeAccount(e.target.value)}>
                {canAll && <option value="">All accounts</option>}
                {accounts.map((a) => (
                  <option key={a.accountId} value={a.accountId}>{a.accountId}</option>
                ))}
              </select>
            </div>

            {!canAll && (
              <p className="muted small">
                This customer has {accounts.length} accounts. Pick one account to view its complete history.
              </p>
            )}
            {!sel && merged?.truncated && (
              <p className="muted small">
                Showing up to the latest 100 transactions per account. Pick a single account to page through
                its complete history.
              </p>
            )}

            <Alert>{error}</Alert>
            {loading ? <p className="muted">Loading…</p> : <TxnTable rows={rows} />}
            {!loading && total > 0 && <p className="muted small">{total} transaction(s)</p>}
            <Pager page={page} totalPages={totalPages} onChange={setPage} />
          </>
        )
      )}
    </Modal>
  )
}