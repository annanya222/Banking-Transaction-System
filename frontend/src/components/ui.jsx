import { useEffect } from 'react'


export function Modal({ title, onClose, wide, children }) {
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [onClose])

  return (
    <div className="modal-overlay" onMouseDown={onClose}>
      <div className={`modal${wide ? ' wide' : ''}`} onMouseDown={(e) => e.stopPropagation()}>
        <div className="modal-head">
          <h3>{title}</h3>
          <button type="button" className="icon-btn" onClick={onClose} aria-label="Close">✕</button>
        </div>
        {children}
      </div>
    </div>
  )
}

export const money = (v) =>
  Number(v ?? 0).toLocaleString('en-IN', { style: 'currency', currency: 'INR' })

export const fmtDate = (v) => (v ? new Date(v).toLocaleString() : '-')

export const pageInfo = (d) => ({
  rows: d?.content ?? [],
  totalPages: d?.totalPages ?? d?.page?.totalPages ?? 0,
  total: d?.totalElements ?? d?.page?.totalElements ?? 0,
})

export const newTxnId = () => 'TXN-' + crypto.randomUUID()

export function Alert({ type = 'error', children }) {
  return children ? <div className={`alert ${type}`}>{children}</div> : null
}

export function Stat({ label, value, hint, tone }) {
  return (
    <div className={`stat ${tone || ''}`}>
      <span>{label}</span>
      <strong>{value}</strong>
      {hint && <small>{hint}</small>}
    </div>
  )
}

export function Badge({ value }) {
  return <span className={`badge ${String(value).toLowerCase()}`}>{value}</span>
}

export function Pager({ page, totalPages, onChange }) {
  if (!totalPages || totalPages <= 1) return null
  return (
    <div className="pager">
      <button className="btn ghost" disabled={page === 0} onClick={() => onChange(page - 1)}>
        Previous
      </button>
      <span>Page {page + 1} of {totalPages}</span>
      <button
        className="btn ghost"
        disabled={page + 1 >= totalPages}
        onClick={() => onChange(page + 1)}
      >
        Next
      </button>
    </div>
  )
}

export function TxnTable({ rows }) {
  if (!rows.length) return <p className="muted">No transactions found.</p>
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th>ID</th><th>Type</th><th>Amount</th><th>Status</th>
            <th>From</th><th>To</th><th>Time</th>
          </tr>
        </thead>
        <tbody>
          {rows.map((t) => (
            <tr key={t.failureId == null ? 'txn-' + t.transactionId : 'attempt-' + t.failureId}>
              <td className="mono">{t.transactionId}</td>
              <td>{t.failureId == null ? t.type : '—'}</td>
              <td>{t.failureId == null ? money(t.amount) : '—'}</td>
              <td><Badge value={t.status} /></td>
              <td>{t.sourceAccount || '-'}</td>
              <td>{t.destinationAccount || '-'}</td>
              <td>{fmtDate(t.timestamp)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
