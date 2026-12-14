import { useEffect, useState } from 'react'
import { api } from '../api.js'
import Severity from '../components/Severity.jsx'
import { fmtTime } from '../components/format.js'

export default function ResidentAlerts() {
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  const [page, setPage] = useState(0)
  const pageSize = 50
  useEffect(() => { api(`/resident/alerts?page=${page}&size=${pageSize}`).then(setRows).catch((e) => setError(e.message)) }, [page])
  if (error) return <div className="banner err">{error}</div>
  if (!rows) return <p className="muted">Loading…</p>
  return (
    <>
      <h2>Alerts for your barangay</h2>
      {rows.total === 0 ? <div className="card"><p className="muted">No alerts yet. You will see them here and on Telegram when heavy rain is forecast.</p></div> : rows.items.map((a) => (
        <div className="card" key={a.alertId}>
          <p><Severity value={a.severity} /> <span className="muted small">{fmtTime(a.triggeredAt)} · {a.receivedOnTelegram ? 'Sent to your Telegram' : 'Not sent to your Telegram'}</span></p>
          <pre className="msg">{a.message}</pre>
        </div>
      ))}
      {rows.total > pageSize && <div className="actions">
        <button className="btn ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
        <span className="muted">Page {page + 1} · {rows.total} alerts from the last 30 days</span>
        <button className="btn ghost" disabled={(page + 1) * pageSize >= rows.total} onClick={() => setPage(page + 1)}>Next</button>
      </div>}
    </>
  )
}
