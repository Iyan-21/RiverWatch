import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import Severity from './Severity.jsx'
import { fmtHour, fmtTime } from './format.js'

const OUTCOME = {
  ALERT_CREATED: 'A threshold was reached - an alert was created.',
  BELOW_THRESHOLD: 'Forecast checked. No threshold is reached.',
  COOLDOWN: 'A threshold is reached, but a recent alert covers it (3-hour cooldown).',
  NO_ACTIVE_THRESHOLDS: 'No active thresholds. Add one first.',
}

export default function ForecastPanel() {
  const [data, setData] = useState(null)
  const [msg, setMsg] = useState('')
  const [err, setErr] = useState('')
  const [busy, setBusy] = useState(false)

  const load = useCallback(() => api('/officer/forecast').then(setData).catch((e) => setErr(e.message)), [])
  useEffect(() => { load() }, [load])

  async function check() {
    setBusy(true); setMsg(''); setErr('')
    try {
      const r = await api('/officer/forecast/check', { method: 'POST' })
      setMsg(OUTCOME[r.outcome] || r.outcome)
      load()
    } catch (e) { setErr(e.message) } finally { setBusy(false) }
  }

  if (!data) return err ? <div className="banner err">{err}</div> : <p className="muted">Loading forecast…</p>
  const f = data.forecast
  const max = Math.max(2, ...f.next24Hours.map((h) => h.mm || 0))
  return (
    <div className="card">
      <div className="row-between">
        <h3>Rainfall forecast (next 24 hours)</h3>
        <button className="btn primary" onClick={check} disabled={busy}>{busy ? 'Checking…' : 'Check now'}</button>
      </div>
      {msg && <div className="banner ok" role="status">{msg}</div>}
      {err && <div className="banner err" role="alert">{err}</div>}
      {!f.available ? <p className="muted">No forecast has been fetched yet. Press “Check now”, or wait for the automatic check (every 30 minutes, once you have an active threshold).</p> : (
        <>
          {f.stale && <div className="banner err">This forecast is more than 2 hours old and may be out of date.</div>}
          <p className="muted small">Updated {fmtTime(f.fetchedAt)} · {data.recipients} household(s) will receive Telegram alerts</p>
          <div className="bars" aria-label="Hourly rainfall in millimetres">
            {f.next24Hours.map((h) => (
              <div key={h.time} className="bar" title={`${fmtHour(h.time)}: ${h.mm ?? 0} mm`}>
                <span style={{ height: `${((h.mm || 0) / max) * 100}%` }} />
              </div>
            ))}
          </div>
          <p className="muted small">Tallest bar = {max.toFixed(1)} mm in one hour.</p>
        </>
      )}
      {f.rules.length > 0 && (
        <table>
          <thead><tr><th>Threshold</th><th>Severity</th><th>Level</th><th>Forecast</th><th /></tr></thead>
          <tbody>{f.rules.map((r) => (
            <tr key={r.thresholdId} className={r.active ? '' : 'muted'}>
              <td>{r.name}{!r.active && ' (inactive)'}</td><td><Severity value={r.severity} /></td>
              <td>{r.rainfallMm} mm / {r.windowHours} h</td>
              <td>{r.forecastMm == null ? '-' : `${r.forecastMm} mm`}</td>
              <td>{r.active && r.reached ? <b className="reached">Reached</b> : ''}</td>
            </tr>
          ))}</tbody>
        </table>
      )}
    </div>
  )
}
