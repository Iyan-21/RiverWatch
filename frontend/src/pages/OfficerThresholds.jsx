import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import Field from '../components/Field.jsx'
import Severity from '../components/Severity.jsx'

const EMPTY = { name: '', rainfallMm: '', windowHours: '6', severity: 'WARNING', active: true }

export default function OfficerThresholds() {
  const [list, setList] = useState(null)
  const [form, setForm] = useState(EMPTY)
  const [editId, setEditId] = useState(null)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [ok, setOk] = useState('')
  const [busy, setBusy] = useState(false)
  const [busyAction, setBusyAction] = useState('')

  const load = useCallback(() => api('/officer/thresholds').then(setList).catch((e) => setMessage(e.message)), [])
  useEffect(() => { load() }, [load])
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  function validate() {
    const fe = {}
    if (!form.name.trim()) fe.name = 'Name is required.'
    const mm = Number(form.rainfallMm)
    if (form.rainfallMm === '' || Number.isNaN(mm)) fe.rainfallMm = 'Enter the rainfall in mm.'
    else if (mm <= 0 || mm > 500) fe.rainfallMm = 'Rainfall must be more than 0 and at most 500 mm.'
    const h = Number(form.windowHours)
    if (!Number.isInteger(h) || h < 1 || h > 72) fe.windowHours = 'Window must be a whole number from 1 to 72 hours.'
    return fe
  }

  async function submit(e) {
    e.preventDefault()
    const fe = validate()
    setErrors(fe); setMessage(''); setOk('')
    if (Object.keys(fe).length) return
    setBusy(true)
    try {
      const body = { ...form, rainfallMm: Number(form.rainfallMm), windowHours: Number(form.windowHours) }
      if (editId) await api(`/officer/thresholds/${editId}`, { method: 'PUT', body })
      else await api('/officer/thresholds', { method: 'POST', body })
      setOk(editId ? 'Threshold updated.' : 'Threshold added.')
      setForm(EMPTY); setEditId(null); load()
    } catch (err) { setErrors(err.fieldErrors || {}); setMessage(err.message) } finally { setBusy(false) }
  }

  function edit(t) {
    setEditId(t.thresholdId); setOk(''); setMessage(''); setErrors({})
    setForm({ name: t.name, rainfallMm: String(t.rainfallMm), windowHours: String(t.windowHours), severity: t.severity, active: t.active })
  }

  async function toggle(t) {
    setMessage(''); setOk(''); setBusyAction(`toggle-${t.thresholdId}`)
    try {
      await api(`/officer/thresholds/${t.thresholdId}`, { method: 'PUT', body: { name: t.name, rainfallMm: t.rainfallMm, windowHours: t.windowHours, severity: t.severity, active: !t.active } })
      setOk(`Threshold ${t.active ? 'deactivated' : 'activated'}.`)
      load()
    } catch (err) { setMessage(err.message) } finally { setBusyAction('') }
  }

  async function remove(t) {
    if (!window.confirm(`Delete "${t.name}"? Past alerts keep their own record.`)) return
    setMessage(''); setOk(''); setBusyAction(`delete-${t.thresholdId}`)
    try { await api(`/officer/thresholds/${t.thresholdId}`, { method: 'DELETE' }); setOk('Threshold deleted.'); load() } catch (err) { setMessage(err.message) } finally { setBusyAction('') }
  }

  async function suggested() {
    setMessage(''); setOk(''); setBusyAction('suggested')
    try { await api('/officer/thresholds/suggested', { method: 'POST' }); setOk('Suggested thresholds added.'); load() } catch (err) { setMessage(err.message) } finally { setBusyAction('') }
  }

  if (!list) return message ? <div className="banner err">{message}</div> : <p className="muted">Loading…</p>
  return (
    <>
      <h2>Rainfall thresholds</h2>
      <p className="muted">An alert is sent when the forecast total rain over the window reaches a threshold. The forecast is checked every 30 minutes.</p>
      {ok && <div className="banner ok" role="status">{ok}</div>}
      {message && <div className="banner err" role="alert">{message}</div>}
      <div className="card">
        {list.length === 0 ? (
          <>
            <p className="muted">You have no thresholds yet, so no alerts will be sent.</p>
            <button className="btn primary" disabled={!!busyAction} onClick={suggested}>{busyAction === 'suggested' ? 'Adding…' : 'Add suggested thresholds (30 / 60 / 100 mm in 6 h)'}</button>
          </>
        ) : (
          <table>
            <thead><tr><th>Name</th><th>Rain</th><th>Window</th><th>Severity</th><th>Status</th><th /></tr></thead>
            <tbody>{list.map((t) => (
              <tr key={t.thresholdId}>
                <td>{t.name}</td><td>{t.rainfallMm} mm</td><td>{t.windowHours} h</td><td><Severity value={t.severity} /></td>
                <td>{t.active ? 'Active' : <span className="muted">Inactive</span>}</td>
                <td className="actions">
                  <button className="btn ghost" disabled={busy || !!busyAction} onClick={() => edit(t)}>Edit</button>
                  <button className="btn ghost" disabled={busy || !!busyAction} onClick={() => toggle(t)}>{busyAction === `toggle-${t.thresholdId}` ? 'Saving…' : t.active ? 'Deactivate' : 'Activate'}</button>
                  <button className="btn danger" disabled={busy || !!busyAction} onClick={() => remove(t)}>{busyAction === `delete-${t.thresholdId}` ? 'Deleting…' : 'Delete'}</button>
                </td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </div>
      <h3>{editId ? 'Edit threshold' : 'Add a threshold'}</h3>
      <form className="card form-card" onSubmit={submit} noValidate>
        <Field label="Name" name="name" error={errors.name}>
          <input id="name" maxLength={100} value={form.name} onChange={set('name')} placeholder="e.g. Heavy rain" />
        </Field>
        <div className="two">
          <Field label="Rainfall (mm)" name="rainfallMm" error={errors.rainfallMm}>
            <input id="rainfallMm" inputMode="decimal" value={form.rainfallMm} onChange={set('rainfallMm')} />
          </Field>
          <Field label="Window (hours, 1-72)" name="windowHours" error={errors.windowHours}>
            <input id="windowHours" inputMode="numeric" value={form.windowHours} onChange={set('windowHours')} />
          </Field>
        </div>
        <Field label="Severity" name="severity" error={errors.severity}>
          <select id="severity" value={form.severity} onChange={set('severity')}>
            <option value="ADVISORY">Advisory</option><option value="WARNING">Warning</option><option value="CRITICAL">Critical</option>
          </select>
        </Field>
        <div className="actions">
          <button className="btn primary" disabled={busy}>{busy ? 'Saving…' : editId ? 'Save changes' : 'Add threshold'}</button>
          {editId && <button type="button" className="btn ghost" onClick={() => { setEditId(null); setForm(EMPTY); setErrors({}) }}>Cancel</button>}
        </div>
      </form>
    </>
  )
}
