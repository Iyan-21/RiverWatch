import { useEffect, useState } from 'react'
import { api } from '../api.js'
import Severity from '../components/Severity.jsx'
import { fmtTime } from '../components/format.js'

export default function ResidentAlerts() {
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => { api('/resident/alerts').then(setRows).catch((e) => setError(e.message)) }, [])
  if (error) return <div className="banner err">{error}</div>
  if (!rows) return <p className="muted">Loading…</p>
  return (
    <>
      <h2>Alerts for your barangay</h2>
      {rows.length === 0 ? <div className="card"><p className="muted">No alerts yet. You will see them here and on Telegram when heavy rain is forecast.</p></div> : rows.map((a) => (
        <div className="card" key={a.alertId}>
          <p><Severity value={a.severity} /> <span className="muted small">{fmtTime(a.triggeredAt)} · {a.receivedOnTelegram ? 'Sent to your Telegram' : 'Not sent to your Telegram'}</span></p>
          <pre className="msg">{a.message}</pre>
        </div>
      ))}
    </>
  )
}
