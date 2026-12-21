import { useEffect, useState } from 'react'
import { api } from '../../api'
import { useAuth } from '../../AuthContext'
import { Alert, newTxnId, money } from '../../components/ui'

const ENDPOINT = { DEPOSIT: 'deposit', WITHDRAWAL: 'withdrawal', TRANSFER: 'transfer' }
const OWN_LABEL = { DEPOSIT: 'Deposit into', WITHDRAWAL: 'Withdraw from', TRANSFER: 'From account' }

export default function NewTransaction() {
  const { user } = useAuth()
  const [accounts, setAccounts] = useState([])
  const [type, setType] = useState('DEPOSIT')
  const [own, setOwn] = useState('')
  const [target, setTarget] = useState('')
  const [amount, setAmount] = useState('')
  const [txnId, setTxnId] = useState(newTxnId())
  const [msg, setMsg] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [review, setReview] = useState(false)
  const [accountsLoaded, setAccountsLoaded] = useState(false)

  const loadAccounts = () =>
    api(`/api/accounts/customer/${user.customerId}`)
      .then((all) => {
        const list = all.filter((a) => a.status === 'ACTIVE')
        setAccounts(list)
        setOwn((cur) => (list.some((a) => a.accountId === cur) ? cur : list[0]?.accountId || ''))
      })
      .catch((e) => setError(e.message))
      .finally(() => setAccountsLoaded(true))

  useEffect(() => { loadAccounts() }, [])

  const submit = async (e) => {
    e.preventDefault()
    setMsg('')
    setError('')
    if (!/^\d+(\.\d{1,2})?$/.test(amount) || Number(amount) <= 0) {
      return setError('Enter a valid amount greater than 0 (max 2 decimals).')
    }
    if (type === 'TRANSFER' && !target.trim()) {
      return setError('Enter the destination account ID.')
    }

    if (!review) {
      setReview(true)
      return
    }

    const body = {
      transactionId: txnId,
      type,
      amount: Number(amount),
      sourceAccount: type === 'DEPOSIT' ? null : own,
      destinationAccount: type === 'DEPOSIT' ? own : type === 'TRANSFER' ? target.trim() : null,
    }

    setLoading(true)
    try {
      const r = await api(`/api/transactions/${ENDPOINT[type]}`, { method: 'POST', body })
      setMsg(`${r.message} (Ref: ${r.transactionId}, ${money(r.amount)})`)
      setAmount('')
      setTarget('')
      setReview(false)
      setTxnId(newTxnId())
      loadAccounts()
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="customer-page transaction-page">
      <header className="customer-page-heading">
        <div><p className="dashboard-kicker">MOVE YOUR MONEY</p><h1>New transaction</h1><p className="dashboard-subtitle">Choose a transaction type, review the details, then submit securely.</p></div>
      </header>
      <div className="card transaction-panel">
        {accountsLoaded && error && <Alert>{error}</Alert>}
        {!accountsLoaded && <p className="muted">Loading active accounts…</p>}
        {accountsLoaded && !error && accounts.length === 0 && (
          <div className="transaction-unavailable">
            <strong>No active accounts</strong>
            <p>Your accounts are inactive, so deposits, withdrawals and transfers are unavailable. Contact the bank if you think this is incorrect.</p>
          </div>
        )}
        {accountsLoaded && accounts.length > 0 && <>
        <div className="tabs">
          {Object.keys(ENDPOINT).map((t) => (
            <button
              key={t} type="button"
              className={type === t ? 'active' : ''}
              onClick={() => { setType(t); setReview(false); setMsg(''); setError('') }}
            >
              {t.charAt(0) + t.slice(1).toLowerCase()}
            </button>
          ))}
        </div>

        <form onSubmit={submit}>
          <Alert type="success">{msg}</Alert>

          <label>{OWN_LABEL[type]}</label>
          <select value={own} onChange={(e) => setOwn(e.target.value)} required>
            {accounts.map((a) => (
              <option key={a.accountId} value={a.accountId}>
                {type === 'TRANSFER' ? a.accountId : `${a.accountId} — ${money(a.balance)} (${a.status})`}
              </option>
            ))}
          </select>

          {type === 'TRANSFER' && (
            <>
              <label>To account ID</label>
              <input value={target} onChange={(e) => setTarget(e.target.value)} placeholder="e.g. ACC_SEED_003" />
            </>
          )}

          <label>Amount</label>
          <input
            inputMode="decimal" value={amount} placeholder="0.00"
            onChange={(e) => setAmount(e.target.value)}
          />

          {review && (
            <div className="card transaction-review">
              <strong>Review transaction</strong>
              <p>{type}: {money(amount)}</p>
              <p>From: {type === 'DEPOSIT' ? 'Not applicable' : own}</p>
              <p>To: {type === 'WITHDRAWAL' ? 'Not applicable' : type === 'TRANSFER' ? target : own}</p>
              <p className="muted small">Confirm to submit this request to the bank.</p>
            </div>
          )}
          <div className="row-actions">
            {review && <button type="button" className="btn ghost small-btn" onClick={() => setReview(false)}>Edit</button>}
            <button className="btn primary" disabled={loading || !own}>
              {loading ? 'Processing…' : review ? 'Submit transaction' : 'Review transaction'}
            </button>
          </div>
        </form>
        </>}
      </div>
    </div>
  )
}
