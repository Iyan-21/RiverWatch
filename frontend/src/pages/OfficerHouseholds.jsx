import { useEffect, useState } from 'react'
import { api } from '../api.js'

export default function OfficerHouseholds() {
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => { api('/officer/households').then(setRows).catch((e) => setError(e.message)) }, [])
  if (error) return <div className="banner err">{error}</div>
  if (!rows) return <p className="muted">Loading…</p>
  const linked = rows.filter((r) => r.telegramLinked && r.notifyEnabled).length
  return (
    <>
      <h2>Registered households</h2>
      <p className="muted">{rows.length} household(s) · {linked} will receive Telegram alerts</p>
      <div className="card">
        {rows.length === 0 ? <p className="muted">No household has been registered yet.</p> : (
          <table>
            <thead><tr><th>Household</th><th>Resident</th><th>Zone</th><th>Members</th><th>Contact</th><th>Telegram</th></tr></thead>
            <tbody>{rows.map((r) => (
              <tr key={r.householdId}>
                <td>{r.householdName}<div className="muted small">{r.addressDescription}</div></td>
                <td>{r.residentName}</td><td>{r.zoneName}</td><td>{r.memberCount}</td><td>{r.contactNumber}</td>
                <td>{!r.telegramLinked ? <span className="muted">Not linked</span> : r.notifyEnabled ? 'Linked' : 'Linked (alerts off)'}</td>
              </tr>
            ))}</tbody>
          </table>
        )}
      </div>
    </>
  )
}
