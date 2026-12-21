import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, Pager, money, pageInfo } from '../../components/ui'

const STATUSES = ['ACTIVE', 'INACTIVE', 'BLOCKED']

export default function AdminAccounts() {
  const [data, setData] = useState(null)
  const [page, setPage] = useState(0)
  const [form, setForm] = useState({ accountId: '', customerId: '', initialBalance: '' })
  const [error, setError] = useState('')
  const [msg, setMsg] = useState('')

  const load = () =>
    api('/api/accounts', { params: { page, size: 10 } })
      .then(setData)
      .catch((e) => setError(e.message))

  useEffect(() => { load() }, [page])

  const create = async (e) => {
    e.preventDefault()
    setError(''); setMsg('')
    try {
      await api('/api/accounts', {
        method: 'POST',
        body: {
          accountId: form.accountId.trim(),
          customerId: Number(form.customerId),
          initialBalance: Number(form.initialBalance),
        },
      })
      setMsg('Account created.')
      setForm({ accountId: '', customerId: '', initialBalance: '' })
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  const changeStatus = async (id, status) => {
    setError('')
    try {
      await api(`/api/accounts/${id}/status`, { method: 'PATCH', body: { status } })
      load()
    } catch (err) {
      setError(err.message)
    }
  }

  const { rows, totalPages } = pageInfo(data)

  return (
    <>
      <h2>Accounts</h2>
      <Alert>{error}</Alert>
      <Alert type="success">{msg}</Alert>

      <form className="card inline-form" onSubmit={create}>
        <input placeholder="Account ID (e.g. ACC1001)" required value={form.accountId}
          onChange={(e) => setForm({ ...form, accountId: e.target.value })} />
        <input type="number" placeholder="Customer ID" required value={form.customerId}
          onChange={(e) => setForm({ ...form, customerId: e.target.value })} />
        <input placeholder="Initial balance" required value={form.initialBalance}
          onChange={(e) => setForm({ ...form, initialBalance: e.target.value })} />
        <button className="btn primary">Create account</button>
      </form>

      <div className="card table-wrap">
        <table>
          <thead><tr><th>Account</th><th>Customer</th><th>Balance</th><th>Status</th></tr></thead>
          <tbody>
            {rows.map((a) => (
              <tr key={a.accountId}>
                <td className="mono">{a.accountId}</td>
                <td>{a.customerName} (#{a.customerId})</td>
                <td>{money(a.balance)}</td>
                <td>
                  <select value={a.status} onChange={(e) => changeStatus(a.accountId, e.target.value)}>
                    {STATUSES.map((s) => <option key={s}>{s}</option>)}
                  </select>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <Pager page={page} totalPages={totalPages} onChange={setPage} />
    </>
  )
}