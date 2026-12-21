import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, Modal, fmtDate, pageInfo } from '../../components/ui'
import CustomerDetail from './CustomerDetail'

const EMPTY = {
  fullName: '', email: '', phone: '',
  accountId: '', initialBalance: '0',
  createLogin: true, password: '',
}

const accountsLabel = (n) => (n === 1 ? '1 account' : `${n} accounts`)

function generatePassword() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789@#$%'
  const bytes = crypto.getRandomValues(new Uint32Array(12))
  return Array.from(bytes, (n) => chars[n % chars.length]).join('')
}

// Loads every account page so each customer's accounts are complete.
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

export default function AdminCustomers() {
  const [customers, setCustomers] = useState([])
  const [deactivatedCustomers, setDeactivatedCustomers] = useState([])
  const [accountsByCustomer, setAccountsByCustomer] = useState({})
  const [error, setError] = useState('')
  const [msg, setMsg] = useState('')
  const [loaded, setLoaded] = useState(false)
  const [query, setQuery] = useState('')
  const [viewing, setViewing] = useState(null) // { customer, active }

  const [open, setOpen] = useState(false)
  const [form, setForm] = useState(EMPTY)
  const [done, setDone] = useState({ customer: null, account: null })
  const [showPw, setShowPw] = useState(false)
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)
  const [statusBusy, setStatusBusy] = useState(null)

  const load = () => {
    Promise.all([api('/api/customers'), api('/api/customers/deactivated'), fetchAllAccounts()])
      .then(([customerList, deactivatedList, accountList]) => {
        setCustomers(customerList)
        setDeactivatedCustomers(deactivatedList)
        const grouped = {}
        accountList.forEach((a) => {
          ;(grouped[a.customerId] = grouped[a.customerId] || []).push(a)
        })
        setAccountsByCustomer(grouped)
        setLoaded(true)
      })
      .catch((e) => setError(e.message))
  }
  useEffect(() => { load() }, [])

  const openModal = () => {
    setForm(EMPTY)
    setDone({ customer: null, account: null })
    setFormError('')
    setShowPw(false)
    setOpen(true)
  }

  const closeModal = () => {
    setOpen(false)
    if (done.customer) load() // something may have been created even if a later step failed
  }

  const set = (field) => (e) =>
    setForm({ ...form, [field]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setFormError('')

    const fullName = form.fullName.trim()
    const email = form.email.trim()
    const phone = form.phone.trim()
    const accountId = form.accountId.trim()
    const balance = form.initialBalance.trim()

    if (!fullName) return setFormError('Full name is required.')
    if (!/^\+?[0-9]{10,15}$/.test(phone))
      return setFormError('Enter a valid phone number (10â€“15 digits, optional leading +).')
    if (!/^[A-Za-z0-9_-]{3,30}$/.test(accountId))
      return setFormError('Account number must be 3â€“30 characters: letters, digits, _ or -.')
    if (!/^\d+(\.\d{1,2})?$/.test(balance))
      return setFormError('Enter a valid opening balance (0 or more, max 2 decimals).')
    if (form.createLogin && form.password.length < 8)
      return setFormError('Password must be at least 8 characters.')

    setBusy(true)
    let stage = 'customer'
    let customer = done.customer
    let account = done.account

    try {
      if (!customer) {
        customer = await api('/api/customers', { method: 'POST', body: { fullName, email, phone } })
        setDone((d) => ({ ...d, customer }))
      }

      stage = 'account'
      if (!account) {
        account = await api('/api/accounts', {
          method: 'POST',
          body: { accountId, customerId: customer.customerId, initialBalance: Number(balance) },
        })
        setDone((d) => ({ ...d, account }))
      }

      stage = 'login'
      if (form.createLogin) {
        // The returned token is ignored on purpose so the admin stays logged in.
        await api('/api/auth/register', { method: 'POST', body: { email, password: form.password } })
      }

      setOpen(false)
      setMsg(
        `Customer #${customer.customerId} (${customer.fullName}) created with account ${account.accountId}. ` +
        (form.createLogin
          ? `They can log in with ${customer.email} and the password you set.`
          : `They can sign up themselves using ${customer.email}.`)
      )
      load()
    } catch (err) {
      if (stage === 'customer') {
        setFormError(err.message)
      } else {
        const what = stage === 'account' ? 'creating the account' : 'registering the login'
        const created = account
          ? `Customer #${customer.customerId} and account ${account.accountId} were created`
          : `Customer #${customer.customerId} was created`
        setFormError(`${created}, but ${what} failed: ${err.message} Fix it and press Retry. Nothing will be created twice.`)
      }
    } finally {
      setBusy(false)
    }
  }

  const deactivate = async (customer) => {
    if (!window.confirm(`Deactivate ${customer.fullName} (#${customer.customerId})? Their active accounts will be deactivated with them.`)) return
    setMsg('')
    setError('')
    setStatusBusy(customer.customerId)
    try {
      await api(`/api/customers/${customer.customerId}`, { method: 'DELETE' })
      setMsg(`${customer.fullName} was deactivated. Their active accounts were deactivated with them.`)
    } catch (err) {
      setError(`Could not finish deactivating ${customer.fullName}: ${err.message}`)
    } finally {
      setStatusBusy(null)
      load()
    }
  }

  const activate = async (customer) => {
    if (!window.confirm(`Reactivate ${customer.fullName} (#${customer.customerId})? Accounts deactivated with this customer will be restored.`)) return
    setMsg('')
    setError('')
    setStatusBusy(customer.customerId)
    try {
      await api(`/api/customers/${customer.customerId}/reactivate`, { method: 'PATCH' })
      setMsg(`${customer.fullName} was reactivated.`)
    } catch (err) {
      setError(`Could not reactivate ${customer.fullName}: ${err.message}`)
    } finally {
      setStatusBusy(null)
      load()
    }
  }
  // ----- search: by customer ID (exact), name or email -----
  const q = query.trim().toLowerCase()
  const matches = (c) =>
    !q ||
    String(c.customerId) === q ||
    (c.fullName || '').toLowerCase().includes(q) ||
    (c.email || '').toLowerCase().includes(q)

  const shownCustomers = customers.filter(matches)
  const shownDeactivatedCustomers = deactivatedCustomers.filter(matches)
  const renderRows = (rows, active) => rows.map((c) => {
    const accts = accountsByCustomer[c.customerId] || []
    return (
      <tr key={c.customerId}>
        <td>{c.customerId}</td><td>{c.fullName}</td><td>{c.email}</td><td>{c.phone}</td>
        <td>{accountsLabel(accts.length)}</td><td>{fmtDate(c.createdAt)}</td>
        <td><div className="row-actions">
          <button className="btn ghost small-btn" onClick={() => setViewing({ customer: c, active })}>View</button>
          {active ? (
            <button className="btn danger" disabled={statusBusy === c.customerId} onClick={() => deactivate(c)}>
              {statusBusy === c.customerId ? 'Updating...' : 'Deactivate'}
            </button>
          ) : (
            <button className="btn primary" disabled={statusBusy === c.customerId} onClick={() => activate(c)}>
              {statusBusy === c.customerId ? 'Updating...' : 'Activate'}
            </button>
          )}
        </div></td>
      </tr>
    )
  })

  const renderSection = (title, rows, active, empty) => (
    <section className="card table-wrap" style={{ marginBottom: 20 }}>
      <h3 style={{ margin: '0 0 14px' }}>{title} <span className="muted small">({rows.length})</span></h3>
      <table className="customers-table">
        <thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Accounts</th><th>Created</th><th>Actions</th></tr></thead>
        <tbody>{renderRows(rows, active)}</tbody>
      </table>
      {!rows.length && <p className="muted">{empty}</p>}
    </section>
  )

  return (
    <>
      <div className="page-head">
        <h2>Customers</h2>
        <button className="btn primary" onClick={openModal}>+ Add customer</button>
      </div>

      <Alert>{error}</Alert>
      <Alert type="success">{msg}</Alert>

      <div className="search-bar">
        <input
          type="search"
          placeholder="Search by customer ID, name or email"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
        {loaded && (
          <span className="muted small">
            {customers.length} active / {deactivatedCustomers.length} deactivated
            {q && ` - ${shownCustomers.length + shownDeactivatedCustomers.length} match(es)`}
          </span>
        )}
      </div>

      {renderSection('Active customers', shownCustomers, true, q ? 'No active customers match your search.' : 'No active customers.')}
      {renderSection('Deactivated customers', shownDeactivatedCustomers, false, q ? 'No deactivated customers match your search.' : 'No deactivated customers.')}

      {viewing && (
        <CustomerDetail
          customer={viewing.customer}
          active={viewing.active}
          accounts={accountsByCustomer[viewing.customer.customerId] || []}
          onClose={() => setViewing(null)}
        />
      )}

      {open && (
        <Modal title="Add new customer" onClose={closeModal}>
          <form onSubmit={submit}>
            <Alert>{formError}</Alert>

            <label>Full name</label>
            <input value={form.fullName} onChange={set('fullName')} disabled={!!done.customer} autoFocus />

            <label>Email</label>
            <input type="email" value={form.email} onChange={set('email')} disabled={!!done.customer} required />

            <label>Phone</label>
            <input value={form.phone} onChange={set('phone')} disabled={!!done.customer} placeholder="9876500004" />

            <label>Account number</label>
            <input
              value={form.accountId} onChange={set('accountId')}
              disabled={!!done.account} placeholder="e.g. ACC1010"
            />

            <label>Opening balance</label>
            <input
              inputMode="decimal" value={form.initialBalance} onChange={set('initialBalance')}
              disabled={!!done.account} placeholder="0.00"
            />

            <label className="check">
              <input type="checkbox" checked={form.createLogin} onChange={set('createLogin')} />
              Also register their online banking login
            </label>

            {form.createLogin && (
              <>
                <label>Initial password</label>
                <div className="pw-row">
                  <input
                    type={showPw ? 'text' : 'password'}
                    value={form.password}
                    onChange={set('password')}
                    placeholder="At least 8 characters"
                  />
                  <button type="button" className="btn ghost" onClick={() => setShowPw(!showPw)}>
                    {showPw ? 'Hide' : 'Show'}
                  </button>
                  <button
                    type="button" className="btn ghost"
                    onClick={() => { setForm({ ...form, password: generatePassword() }); setShowPw(true) }}
                  >
                    Generate
                  </button>
                </div>
                <p className="muted small">Share this password with the customer securely.</p>
              </>
            )}

            <div className="modal-actions">
              <button type="button" className="btn ghost" onClick={closeModal}>Cancel</button>
              <button className="btn primary" disabled={busy}>
                {busy ? 'Savingâ€¦' : done.customer ? 'Retry' : 'Create customer'}
              </button>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
