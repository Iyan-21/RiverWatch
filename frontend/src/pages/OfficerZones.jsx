import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import Field from '../components/Field.jsx'
import { cap } from '../components/format.js'

const EMPTY = { name: '', riskLevel: 'MODERATE' }

export default function OfficerZones() {
  const [list, setList] = useState(null)
  const [form, setForm] = useState(EMPTY)
  const [editId, setEditId] = useState(null)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [ok, setOk] = useState('')
  const [busy, setBusy] = useState(false)
  const [action, setAction] = useState('')

  const load = useCallback(() => api('/officer/zones').then(setList).catch((e) => setMessage(e.message)), [])
  useEffect(() => { load() }, [load])

  async function submit(e) {
    e.preventDefault()
    if (!form.name.trim()) { setErrors({ name: 'Zone name is required.' }); return }
    setErrors({}); setMessage(''); setOk(''); setBusy(true)
    try {
      if (editId) await api(`/officer/zones/${editId}`, { method: 'PUT', body: form })
      else await api('/officer/zones', { method: 'POST', body: form })
      setForm(EMPTY); setEditId(null); setOk(editId ? 'Zone updated.' : 'Zone added.'); load()
    } catch (err) { setErrors(err.fieldErrors || {}); setMessage(err.message) } finally { setBusy(false) }
  }

  async function remove(z) {
    if (!window.confirm(`Delete zone "${z.name}"?`)) return
    setMessage(''); setOk(''); setAction(String(z.zoneId))
    try { await api(`/officer/zones/${z.zoneId}`, { method: 'DELETE' }); setOk('Zone deleted.'); load() } catch (err) { setMessage(err.message) } finally { setAction('') }
  }

  if (!list) return message ? <div className="banner err">{message}</div> : <p className="muted">Loading…</p>
  return (
    <>
      <h2>Flood zones</h2>
      <p className="muted">Residents choose one of these zones when they register their household.</p>
      {ok && <div className="banner ok" role="status">{ok}</div>}
      {message && <div className="banner err" role="alert">{message}</div>}
      <div className="card">
        <table>
          <thead><tr><th>Zone</th><th>Flood risk</th><th /></tr></thead>
          <tbody>{list.map((z) => (
            <tr key={z.zoneId}><td>{z.name}</td><td>{cap(z.riskLevel)}</td>
              <td className="actions">
                <button className="btn ghost" disabled={busy || !!action} onClick={() => { setEditId(z.zoneId); setForm({ name: z.name, riskLevel: z.riskLevel }) }}>Edit</button>
                <button className="btn danger" disabled={busy || !!action} onClick={() => remove(z)}>{action === String(z.zoneId) ? 'Deleting…' : 'Delete'}</button>
              </td></tr>
          ))}</tbody>
        </table>
      </div>
      <h3>{editId ? 'Edit zone' : 'Add a zone'}</h3>
      <form className="card form-card" onSubmit={submit} noValidate>
        <Field label="Zone name" name="zname" error={errors.name}>
          <input id="zname" maxLength={100} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        </Field>
        <Field label="Flood risk" name="risk" error={errors.riskLevel}>
          <select id="risk" value={form.riskLevel} onChange={(e) => setForm({ ...form, riskLevel: e.target.value })}>
            <option value="LOW">Low</option><option value="MODERATE">Moderate</option><option value="HIGH">High</option>
          </select>
        </Field>
        <div className="actions">
          <button className="btn primary" disabled={busy || !!action}>{busy ? 'Saving…' : editId ? 'Save changes' : 'Add zone'}</button>
          {editId && <button type="button" className="btn ghost" disabled={busy || !!action} onClick={() => { setEditId(null); setForm(EMPTY) }}>Cancel</button>}
        </div>
      </form>
    </>
  )
}
