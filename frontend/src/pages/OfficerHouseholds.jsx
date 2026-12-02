import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

export default function OfficerHouseholds() {
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  const load = useCallback(() => api('/officer/households').then(setRows).catch((e) => setError(e.message)), [])
  useEffect(() => { load() }, [load])

  async function verify(r, status) {
    setError('')
    try { await api(`/officer/households/${r.householdId}/verification`, { method: 'PUT', body: { status } }); load() } catch (e) { setError(e.message) }
  }
  if (!rows && error) return <div className="banner err">{error}</div>
  if (!rows) return <p className="muted">Loading…</p>
  const linked = rows.filter((r) => r.telegramLinked && r.notifyEnabled && r.verificationStatus === 'VERIFIED').length
  return (
    <>
      <h2>Registered households</h2>
      {error && <div className="banner err" role="alert">{error}</div>}
      <p className="muted">{rows.length} household(s) · {linked} will receive Telegram alerts (verified, linked, alerts on)</p>
      <div className="card">
        {rows.length === 0 ? <p className="muted">No household has been registered yet.</p> : (
          <table>
            <thead><tr><th>Household</th><th>Resident</th><th>Zone</th><th>Members</th><th>Contact</th><th>Telegram</th><th>Verification</th></tr></thead>
            <tbody>{rows.map((r) => (
              <tr key={r.householdId}>
                <td>{r.householdName}<div className="muted small">{r.addressDescription}</div></td>
                <td>{r.residentName}</td><td>{r.zoneName}</td><td>{r.memberCount}</td><td>{r.contactNumber}</td>
                <td>{!r.telegramLinked ? <span className="muted">Not linked</span> : r.notifyEnabled ? 'Linked' : 'Linked (alerts off)'}</td>
                <td>
                  <div>{r.verificationStatus === 'VERIFIED' ? 'Verified' : r.verificationStatus === 'REJECTED' ? 'Rejected' : 'Pending'}</div>
                  <div className="actions">
                    {r.verificationStatus !== 'VERIFIED' && <button className="btn ghost" onClick={() => verify(r, 'VERIFIED')}>Verify</button>}
                    {r.verificationStatus !== 'REJECTED' && <button className="btn danger" onClick={() => verify(r, 'REJECTED')}>Reject</button>}
                  </div>
                </td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </div>
    </>
  )
}
