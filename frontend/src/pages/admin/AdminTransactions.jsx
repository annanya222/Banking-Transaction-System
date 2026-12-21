import { memo, useCallback, useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, TxnTable } from '../../components/ui'

const ENDPOINT = '/api/admin/transactions'
const SIZE = 25
const isFailure = (status) => status === 'FAILED' || status === 'REJECTED'
const EMPTY = { transactionId: '', type: '', status: '', accountId: '' }
const Table = memo(TxnTable)

function Results({ filters }) {
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  const [retry, setRetry] = useState(0)
  const [count, setCount] = useState(null)
  const [counting, setCounting] = useState(false)
  const [countError, setCountError] = useState('')

  useEffect(() => {
    let current = true
    // Defer dispatch so StrictMode's setup/cleanup cycle sends only one request.
    const timer = setTimeout(() => {
      api(ENDPOINT, { params: { ...filters, page, size: SIZE } })
        .then((result) => { if (current) setData(result) })
        .catch((err) => { if (current) setError(err.message) })
    }, 0)
    return () => { current = false; clearTimeout(timer) }
  }, [filters, page, retry])

  const showTotal = async () => {
    setCounting(true)
    setCountError('')
    try {
      setCount(await api(ENDPOINT + '/count', { params: filters }))
    } catch (err) {
      setCountError(err.message)
    } finally {
      setCounting(false)
    }
  }

  const changePage = (next) => {
    setData(null)
    setError('')
    setPage(next)
  }

  if (error) return (
    <>
      <Alert>{error}</Alert>
      <button className="btn ghost" onClick={() => { setError(''); setRetry(retry + 1) }}>Retry</button>
    </>
  )
  if (!data) return <div className="card muted" role="status">Loading transactions...</div>

  const rows = data.content
  const total = data.hasNext || (!rows.length && page > 0) ? count : page * SIZE + rows.length
  return (
    <>
      <div className="row">
        <p className="muted" aria-live="polite">
          {total !== null ? total.toLocaleString() + ' transaction(s)' :
            rows.length ? `Showing ${page * SIZE + 1} - ${page * SIZE + rows.length}` : 'No more transactions'}
        </p>
        {total === null && (
          <button className="btn ghost small-btn" disabled={counting} onClick={showTotal}>
            {counting ? 'Counting...' : 'Show total'}
          </button>
        )}
      </div>
      <Alert>{countError}</Alert>
      <div className="card"><Table rows={rows} /></div>
      {(page > 0 || data.hasNext) && (
        <div className="pager">
          <button className="btn ghost" disabled={!page} onClick={() => changePage(page - 1)}>Previous</button>
          <span>Page {page + 1}{total !== null && ` of ${Math.ceil(total / SIZE)}`}</span>
          <button className="btn ghost" disabled={!data.hasNext} onClick={() => changePage(page + 1)}>Next</button>
        </div>
      )}
    </>
  )
}

const TransactionResults = memo(Results)

export default function AdminTransactions() {
  const [draft, setDraft] = useState(EMPTY)
  const [filters, setFilters] = useState(EMPTY)
  const [typing, setTyping] = useState(false)

  const [reset, setReset] = useState(0)
  const apply = useCallback(() => {
    setTyping(false)
    const next = { ...draft, transactionId: draft.transactionId.trim(), accountId: draft.accountId.trim() }
    setFilters((prev) => Object.keys(next).every((key) => prev[key] === next[key]) ? prev : next)
  }, [draft])

  useEffect(() => {
    if (!typing) return
    const timer = setTimeout(apply, 350)
    return () => clearTimeout(timer)
  }, [apply, typing])

  return (
    <>
      <h2>All Transactions</h2>
      <form className="card inline-form" onSubmit={(e) => { e.preventDefault(); apply() }}>
        <input aria-label="Transaction ID" placeholder="Transaction ID" value={draft.transactionId}
          onChange={(e) => { setDraft({ ...draft, transactionId: e.target.value }); setTyping(true) }} />
        <select aria-label="Type" disabled={isFailure(draft.status)} value={draft.type}
          onChange={(e) => setDraft({ ...draft, type: e.target.value })}>
          <option value="">Any type</option>
          <option>DEPOSIT</option><option>WITHDRAWAL</option><option>TRANSFER</option>
        </select>
        <select aria-label="Status" value={draft.status} onChange={(e) => {
          const status = e.target.value
          setDraft({ ...draft, status, type: isFailure(status) ? '' : draft.type })
        }}>
          <option value="">Any status</option>
          <option>SUCCESS</option><option>PROCESSING</option><option>FAILED</option><option>REJECTED</option>
        </select>
        <input aria-label="Account ID" placeholder="Account ID" value={draft.accountId}
          onChange={(e) => { setDraft({ ...draft, accountId: e.target.value }); setTyping(true) }} />
        <button className="btn primary">Apply</button>
        <button type="button" className="btn ghost"
          onClick={() => { setTyping(false); setDraft(EMPTY); setFilters(EMPTY); setReset(reset + 1) }}>Reset</button>
      </form>
      {isFailure(filters.status) && (
        <p className="muted">Failed and rejected attempts have no recorded type or amount. Each attempt is listed separately.</p>
      )}
      <TransactionResults key={reset + JSON.stringify(filters)} filters={filters} />
    </>
  )
}
