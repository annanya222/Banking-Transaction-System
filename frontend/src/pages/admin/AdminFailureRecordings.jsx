import { useEffect, useState } from 'react'
import { api } from '../../api'
import { Alert, Badge, Pager, Stat, fmtDate, pageInfo } from '../../components/ui'

const EMPTY_FILTERS = {
  search: '', transactionId: '', accountId: '',
  outcome: '',
}

export default function AdminFailureRecordings() {
  const [draft, setDraft] = useState(EMPTY_FILTERS)
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [stats, setStats] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let current = true
    setLoading(true)
    setError('')
    Promise.all([
      api('/api/admin/failed-transactions', {
        params: { ...filters, page, size: 20 },
      }),
      api('/api/admin/failed-transactions/stats'),
    ])
      .then(([records, statistics]) => {
        if (!current) return
        setData(records)
        setStats(statistics)
      })
      .catch((err) => {
        if (!current) return
        setData(null)
        setError(err.message || 'Could not load failure recordings.')
      })
      .finally(() => { if (current) setLoading(false) })
    return () => { current = false }
  }, [filters, page])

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

  const { rows, total, totalPages } = pageInfo(data)

  return (
    <>
      <div className="page-head">
        <h2>Failure Recordings</h2>
        <button className="btn ghost small-btn" disabled={loading} onClick={() => setFilters({ ...filters })}>
          {loading ? 'Refreshing...' : 'Refresh'}
        </button>
      </div>

      <Alert>{error}</Alert>

      {stats && (
        <div className="grid">
          <Stat label="Failure records" value={stats.totalRecords} hint="All recorded outcomes" />
          <Stat label="Today's records" value={stats.todayRecords} hint="Recorded since local midnight" />
          <Stat label="Failed transactions" value={stats.totalFailures} tone="accent" />
          <Stat label="Failed today" value={stats.todayFailures} tone="accent" />
          <Stat label="Rejected" value={stats.totalRejected} />
          <Stat label="Rejected today" value={stats.todayRejected} />
        </div>
      )}

      <form className="card" onSubmit={applyFilters}>
        <div className="inline-form">
          <input aria-label="Search failure recordings" placeholder="Search records" value={draft.search}
            onChange={(e) => setDraft({ ...draft, search: e.target.value })} />
          <input placeholder="Transaction ID" value={draft.transactionId}
            onChange={(e) => setDraft({ ...draft, transactionId: e.target.value })} />
          <input placeholder="Account ID" value={draft.accountId}
            onChange={(e) => setDraft({ ...draft, accountId: e.target.value })} />
          <select aria-label="Outcome" value={draft.outcome}
            onChange={(e) => setDraft({ ...draft, outcome: e.target.value })}>
            <option value="">Any outcome</option>
            <option value="FAILED">FAILED</option>
            <option value="REJECTED">REJECTED</option>
          </select>
          <button className="btn primary" type="submit">Apply filters</button>
          <button className="btn ghost" type="button" onClick={resetFilters}>Reset</button>
        </div>
      </form>

      <p className="muted" style={{ margin: '0 0 12px' }}>{total} matching record(s)</p>

      <div className="card table-wrap">
        {loading ? <p className="muted" role="status">Loading failure recordings...</p> : (
          rows.length ? (
            <table>
              <thead><tr>
                <th>Failure ID</th><th>Transaction ID</th><th>Outcome</th><th>Reason</th>
                <th>Source account</th><th>Destination account</th><th>Failed at</th>
              </tr></thead>
              <tbody>{rows.map((record) => (
                <tr key={record.failureId}>
                  <td>{record.failureId}</td>
                  <td className="mono">{record.transactionId}</td>
                  <td><Badge value={record.outcome} /></td>
                  <td title={record.failureReason || ''}>{record.failureReason || '-'}</td>
                  <td>{record.sourceAccountId || '-'}</td>
                  <td>{record.destinationAccountId || '-'}</td>
                  <td>{fmtDate(record.failedAt)}</td>
                </tr>
              ))}</tbody>
            </table>
          ) : <p className="muted">{error ? 'Failure recordings could not be loaded.' : 'No failure recordings match these filters.'}</p>
        )}
      </div>

      <Pager page={page} totalPages={totalPages} onChange={setPage} />

    </>
  )
}
