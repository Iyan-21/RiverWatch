import { useEffect, useState } from 'react'
import { api } from '../api.js'
import Severity from '../components/Severity.jsx'
import { fmtTime } from '../components/format.js'

export default function OfficerAlerts() {
  const [rows, setRows] = useState(null)
  const [detail, setDetail] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => {
    const load = () => api('/officer/alerts').then(setRows).catch((e) => setError(e.message))
    load()
    const t = setInterval(load, 15000) // keeps delivery counts fresh while messages are being sent
    return () => clearInterval(t)
  }, [])

  async function open(id) {
    setError('')
    try { setDetail(await api(`/officer/alerts/${id}`)) } catch (e) { setError(e.message) }
  }

  if (!rows) return error ? <div className="banner err">{error}</div> : <p className="muted">Loading…</p>
  return (
    <>
      <h2>Alert history</h2>
      {error && <div className="banner err" role="alert">{error}</div>}
      <div className="card">
        {rows.length === 0 ? <p className="muted">No alerts have been sent yet.</p> : (
          <table>
            <thead><tr><th>Time</th><th>Severity</th><th>Forecast</th><th>Threshold</th><th>Delivery</th><th /></tr></thead>
            <tbody>{rows.map((a) => (
              <tr key={a.alertId}>
                <td>{fmtTime(a.triggeredAt)}</td><td><Severity value={a.severity} /></td>
                <td>{a.forecastRainfallMm} mm / {a.windowHours} h</td>
                <td>{a.thresholdName} ({a.thresholdMm} mm)</td>
                <td>{a.sent} sent{a.failed ? `, ${a.failed} failed` : ''}{a.pending ? `, ${a.pending} pending` : ''} of {a.total}</td>
                <td><button className="btn ghost" onClick={() => open(a.alertId)}>Details</button></td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </div>
      {detail && (
        <div className="card">
          <h3>Alert #{detail.alert.alertId} · <Severity value={detail.alert.severity} /> · {detail.alert.status.toLowerCase()}</h3>
          <pre className="msg">{detail.message}</pre>
          {detail.deliveries.length === 0 ? <p className="muted">No household was linked to Telegram when this alert was raised.</p> : (
            <table>
              <thead><tr><th>Household</th><th>Status</th><th>Attempts</th><th>Sent at</th><th>Note</th></tr></thead>
              <tbody>{detail.deliveries.map((d) => (
                <tr key={d.deliveryId}><td>{d.household}</td><td>{d.status.toLowerCase()}</td><td>{d.attempts}</td><td>{fmtTime(d.sentAt)}</td><td className="muted">{d.error || ''}</td></tr>
              ))}</tbody>
            </table>
          )}
          <button className="btn ghost" onClick={() => setDetail(null)}>Close</button>
        </div>
      )}
    </>
  )
}
