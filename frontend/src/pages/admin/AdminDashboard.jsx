import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../../api'
import { Alert, Stat, TxnTable, money, pageInfo } from '../../components/ui'

// Transactions at or above this amount are flagged as "large".
const LARGE_TXN = 100000

const pad = (n) => String(n).padStart(2, '0')

function todayRange() {
  const d = new Date()
  const day = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  return { start: `${day}T00:00:00`, end: `${day}T23:59:59` }
}

// Pulls every account page so balances and status counts are complete.
async function fetchAllAccounts() {
  let page = 0
  let totalPages = 1
  let all = []
  while (page < totalPages && page < 50) {
    const info = pageInfo(await api('/api/accounts', { params: { page, size: 200 } }))
    all = all.concat(info.rows)
    totalPages = info.totalPages || 1
    page++
  }
  return all
}

const statusCount = (status) =>
  api('/api/transactions/filter', { params: { status, size: 1 } })

export default function AdminDashboard() {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    const { start, end } = todayRange()

    Promise.all([
      api('/api/customers'),
      fetchAllAccounts(),
      api('/api/transactions', { params: { size: 8, sortBy: 'createdAt', direction: 'desc' } }),
      api('/api/transactions/filter', {
        params: { startDate: start, endDate: end, size: 200, sortBy: 'createdAt', direction: 'desc' },
      }),
      statusCount('FAILED'),
      statusCount('REJECTED'),
      statusCount('PROCESSING'),
    ])
      .then(([customers, accounts, latest, today, failed, rejected, processing]) => {
        const totalBalance = accounts.reduce((s, a) => s + Number(a.balance), 0)
        const active = accounts.filter((a) => a.status === 'ACTIVE').length
        const blocked = accounts.filter((a) => a.status === 'BLOCKED').length
        const inactive = accounts.filter((a) => a.status === 'INACTIVE').length

        const todayInfo = pageInfo(today)
        const todayRows = todayInfo.rows
        const todayVolume = todayRows
          .filter((t) => t.status === 'SUCCESS')
          .reduce((s, t) => s + Number(t.amount), 0)
        const byType = { DEPOSIT: 0, WITHDRAWAL: 0, TRANSFER: 0 }
        todayRows.forEach((t) => { if (byType[t.type] !== undefined) byType[t.type]++ })
        const large = todayRows.filter((t) => Number(t.amount) >= LARGE_TXN)

        const owners = new Set(accounts.map((a) => a.customerId))
        const noAccount = customers.filter((c) => !owners.has(c.customerId)).length

        const failedN = pageInfo(failed).total
        const rejectedN = pageInfo(rejected).total
        const processingN = pageInfo(processing).total

        const attention = []
        if (blocked) attention.push({ level: 'danger', text: `${blocked} blocked account(s)`, to: '/admin/accounts' })
        if (inactive > 0)
          attention.push({ level: 'warn', text: `${inactive} inactive account(s)`, to: '/admin/accounts' })
        if (failedN) attention.push({ level: 'danger', text: `${failedN} failed transaction(s)`, to: '/admin/transactions' })
        if (rejectedN) attention.push({ level: 'warn', text: `${rejectedN} rejected transaction(s)`, to: '/admin/transactions' })
        if (processingN)
          attention.push({ level: 'warn', text: `${processingN} transaction(s) stuck in PROCESSING`, to: '/admin/transactions' })
        if (large.length)
          attention.push({ level: 'warn', text: `${large.length} large transaction(s) today (≥ ${money(LARGE_TXN)})`, to: '/admin/transactions' })
        if (noAccount)
          attention.push({ level: 'info', text: `${noAccount} customer(s) have no account yet`, to: '/admin/accounts' })

        setData({
          customers: customers.length,
          accounts: accounts.length,
          active, inactive, blocked,
          totalBalance,
          todayCount: todayInfo.total,
          todayVolume,
          byType,
          large,
          failedN, rejectedN, processingN,
          successfulN: todayRows.filter((t) => t.status === 'SUCCESS').length,
          attention,
          latest: pageInfo(latest).rows,
        })
      })
      .catch((e) => setError(e.message))
  }, [])

  if (!data) return <>{error ? <Alert>{error}</Alert> : <p className="muted">Loading dashboard…</p>}</>

  return (
    <>
      <h2>Admin Dashboard</h2>
      <Alert>{error}</Alert>

      <div className="grid">
        <Stat label="Total bank balance" value={money(data.totalBalance)} hint="Across customer accounts" tone="accent" />
        <Stat label="Active customers" value={data.customers} hint="Returned by the customer API" />
        <Stat
          label="Total accounts" value={data.accounts}
          hint={`${data.active} active · ${data.inactive} inactive · ${data.blocked} blocked`}
        />
        <Stat label="Inactive accounts" value={data.inactive} hint="Accounts marked inactive" />
        <Stat label="Blocked accounts" value={data.blocked} hint="Accounts marked blocked" />
        <Stat
          label="Today's transactions" value={data.todayCount}
          hint={`Volume ${money(data.todayVolume)}`}
        />
      </div>

      <div className="two-col">
        <div className="card">
          <h3>Needs attention</h3>
          {data.attention.length === 0 ? (
            <p className="muted">✅ All clear. Nothing needs your attention right now.</p>
          ) : (
            <ul className="attention">
              {data.attention.map((a, i) => (
                <li key={i}>
                  <span className={`dot ${a.level}`} />
                  <span>{a.text}</span>
                  <Link to={a.to}>Review →</Link>
                </li>
              ))}
            </ul>
          )}
        </div>

        <div className="card">
          <h3>Transaction health</h3>
          <div className="health">
            <div><strong>{data.successfulN}</strong><span>Successful today</span></div>
            <div><strong className={data.failedN ? 'bad' : ''}>{data.failedN}</strong><span>Failed</span></div>
            <div><strong className={data.rejectedN ? 'warn' : ''}>{data.rejectedN}</strong><span>Rejected</span></div>
            <div><strong className={data.processingN ? 'warn' : ''}>{data.processingN}</strong><span>Processing</span></div>
          </div>
          <p className="muted small">
            Today: {data.byType.DEPOSIT} deposits · {data.byType.WITHDRAWAL} withdrawals · {data.byType.TRANSFER} transfers
          </p>
          <p className="muted small">
            Failed-attempt details are not available because the backend does not expose failure-recording records. Counts come from the transactions table. Attempts that were rolled back (for example insufficient
            balance) are stored separately in the failed-transactions table, which the backend doesn't expose yet.
          </p>
        </div>
      </div>

      <h3>Large transactions today</h3>
      <div className="card">
        {data.large.length ? <TxnTable rows={data.large} /> : <p className="muted">None today.</p>}
      </div>

      <h3>Latest transactions</h3>
      <div className="card"><TxnTable rows={data.latest} /></div>
    </>
  )
}
