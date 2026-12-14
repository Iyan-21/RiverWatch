import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

export default function OfficerHouseholds() {
  const [rows, setRows] = useState(null)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)
  const [page, setPage] = useState(0)
  const pageSize = 25
  const load = useCallback(() => api(`/officer/households?page=${page}&size=${pageSize}`).then(setRows).catch((e) => setError(e.message)), [page])
  useEffect(() => { load() }, [load])

  async function verify(r, status) {
    setError(''); setNotice(''); setBusy(true)
    try {
      await api(`/officer/households/${r.householdId}/verification`, { method: 'PUT', body: { status } })
      setNotice(`Household ${status.toLowerCase()}.`); load()
    } catch (e) { setError(e.message) } finally { setBusy(false) }
  }
  if (!rows && error) return <div className="banner err">{error}</div>
  if (!rows) return <p className="muted">Loading…</p>
  return (
    <>
      <h2>Registered households</h2>
      {notice && <div className="banner ok" role="status">{notice}</div>}
      {error && <div className="banner err" role="alert">{error}</div>}
      <p className="muted">{rows.total} household(s) · {rows.telegramRecipients} will receive Telegram alerts (verified, linked, alerts on)</p>
      <div className="card">
        {rows.total === 0 ? <p className="muted">No household has been registered yet.</p> : (
          <table>
            <thead><tr><th>Household</th><th>Resident</th><th>Zone</th><th>Members</th><th>Contact</th><th>Telegram</th><th>Verification</th></tr></thead>
            <tbody>{rows.items.map((r) => (
              <tr key={r.householdId}>
                <td>{r.householdName}<div className="muted small">{r.addressDescription}</div></td>
                <td>{r.residentName}</td><td>{r.zoneName}</td><td>{r.memberCount}</td><td>{r.contactNumber}</td>
                <td>{!r.telegramLinked ? <span className="muted">Not linked</span> : r.notifyEnabled ? 'Linked' : 'Linked (alerts off)'}</td>
                <td>
                  <div>{r.verificationStatus === 'VERIFIED' ? 'Verified' : r.verificationStatus === 'REJECTED' ? 'Rejected' : 'Pending'}</div>
                  <div className="actions">
                    {r.verificationStatus !== 'VERIFIED' && <button className="btn ghost" disabled={busy} onClick={() => verify(r, 'VERIFIED')}>{busy ? 'Saving…' : 'Verify'}</button>}
                    {r.verificationStatus !== 'REJECTED' && <button className="btn danger" disabled={busy} onClick={() => verify(r, 'REJECTED')}>{busy ? 'Saving…' : 'Reject'}</button>}
                  </div>
                </td>
              </tr>
            ))}</tbody>
          </table>
        )}
        {rows.total > pageSize && <div className="actions">
          <button className="btn ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span className="muted">Page {page + 1} · {rows.total} households</span>
          <button className="btn ghost" disabled={(page + 1) * pageSize >= rows.total} onClick={() => setPage(page + 1)}>Next</button>
        </div>}
      </div>
    </>
  )
}
