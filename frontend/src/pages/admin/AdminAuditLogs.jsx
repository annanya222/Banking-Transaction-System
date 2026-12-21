import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, Badge, Modal, Stat, fmtDate } from '../../components/ui'

const EMPTY_FILTERS = {
  search: '', transactionType: '', sortBy: 'auditId',
}

export default function AdminAuditLogs() {
  const [selected, setSelected] = useState(null)
  const [draft, setDraft] = useState(EMPTY_FILTERS)
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [refresh, setRefresh] = useState(0)
  const [statsError, setStatsError] = useState('')
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let current = true
    setLoading(true)
    setError('')
    api('/api/admin/audit-logs/browse', { params: { ...filters, page, size: 20 } })
      .then((records) => { if (current) setData(records) })
      .catch((err) => {
        if (!current) return
        setData(null)
        setError(err.message || 'Could not load audit logs.')
      })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [filters, page, refresh])

  useEffect(() => {
    let current = true
    setStatsError('')
    setStats(null)
    api('/api/admin/audit-logs/stats')
      .then((result) => { if (current) setStats(result) })
      .catch((err) => {
        if (current) setStatsError(err.message || 'Could not load audit statistics.')
      })
    return () => { current = false }
  }, [refresh])

  const applyFilters = (event) => {
    event.preventDefault()
    setPage(0)
    setFilters(Object.fromEntries(Object.entries(draft).map(([key, value]) => [key, value.trim()])))
  }

  const resetFilters = () => {
    setDraft(EMPTY_FILTERS)
    setFilters(EMPTY_FILTERS)
    setPage(0)
  }

  const rows = data?.content ?? []

  return (
    <>
      <div className="page-head">
        <h2>Audit Logs</h2>
        <button className="btn ghost small-btn" disabled={loading} onClick={() => setRefresh((value) => value + 1)}>
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <Alert>{error}</Alert>

      <Alert>{statsError}</Alert>
      {!stats && !statsError && <p className="muted" role="status">Loading statistics...</p>}
      {stats && (
        <div className="grid">
          <Stat label="Total audit records" value={stats.totalRecords} hint="All transactions" />
          <Stat label="Today's records" value={stats.todayRecords} hint="Recorded since server midnight" />
        </div>
      )}

      <form className="card" onSubmit={applyFilters}>
        <div className="inline-form">
          <input aria-label="Search audit logs" placeholder="ID, action, details or thread" value={draft.search}
            onChange={(e) => setDraft({ ...draft, search: e.target.value })} />
          <select aria-label="Transaction type" value={draft.transactionType}
            onChange={(e) => setDraft({ ...draft, transactionType: e.target.value })}>
            <option value="">All transaction types</option>
            <option value="DEPOSIT">Deposit</option>
            <option value="WITHDRAWAL">Withdrawal</option>
            <option value="TRANSFER">Transfer</option>
          </select>
          <select aria-label="Sort by" value={draft.sortBy}
            onChange={(e) => setDraft({ ...draft, sortBy: e.target.value })}>
            <option value="createdAt">Recorded at</option>
            <option value="auditId">Audit ID</option>
            <option value="transactionId">Transaction ID</option>
            <option value="transactionType">Transaction type</option>
            <option value="action">Action</option>
            <option value="durationMs">Duration</option>
            <option value="threadName">Thread</option>
          </select>
          <button className="btn primary" type="submit">Apply filters</button>
          <button className="btn ghost" type="button" onClick={resetFilters}>Reset</button>
        </div>
      </form>

      {loading ? <p role="status">Loading audit logs...</p> : !error && (
        <>

          <div className="card table-wrap">
            {rows.length ? (
              <table>
                <thead><tr>
                  <th>Audit ID</th><th>Transaction ID</th><th>Type</th><th>Action</th>
                  <th>Recorded at</th><th>Duration (ms)</th>
                </tr></thead>
                <tbody>{rows.map((record) => (
                  <tr key={record.auditId}>
                    <td><button className="btn ghost small-btn" onClick={() => setSelected(record)}
                      aria-label={`View audit record ${record.auditId}`}>{record.auditId}</button></td>
                    <td className="mono">{record.transactionId}</td>
                    <td>{record.transactionType}</td>
                    <td><Badge value={record.action} /></td>
                    <td>{fmtDate(record.createdAt)}</td>
                    <td>{record.durationMs ?? '-'}</td>
                  </tr>
                ))}</tbody>
              </table>
            ) : <p className="muted">No audit logs match these filters.</p>}
          </div>
          {(page > 0 || data?.hasNext) && (
            <div className="pager">
              <button className="btn ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
              <span>Page {page + 1}</span>
              <button className="btn ghost" disabled={!data?.hasNext} onClick={() => setPage(page + 1)}>Next</button>
            </div>
          )}
        </>
      )}

      {selected && (
        <Modal title={`Audit record #${selected.auditId}`} onClose={() => setSelected(null)}>
          <dl style={{ overflowWrap: 'anywhere' }}>
            <dt>Transaction ID</dt><dd className="mono">{selected.transactionId}</dd>
            <dt>Transaction type</dt><dd>{selected.transactionType}</dd>
            <dt>Action</dt><dd><Badge value={selected.action} /></dd>
            <dt>Recorded at</dt><dd>{fmtDate(selected.createdAt)}</dd>
            <dt>Duration (ms)</dt><dd>{selected.durationMs ?? '-'}</dd>
            <dt>Thread</dt><dd>{selected.threadName || '-'}</dd>
            <dt>Details</dt><dd>{selected.details || '-'}</dd>
          </dl>
        </Modal>
      )}
    </>
  )
}
