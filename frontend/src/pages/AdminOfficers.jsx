import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'

export default function AdminOfficers() {
  const [list, setList] = useState(null)
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState(null)
  const [page, setPage] = useState(0)
  const pageSize = 25
  const load = useCallback(() => api(`/admin/officers/pending?page=${page}&size=${pageSize}`).then(setList).catch((e) => setError(e.message)), [page])
  useEffect(() => { load() }, [load])

  async function decide(id, action) {
    setError(''); setBusyId(id)
    try {
      await api(`/admin/officers/${id}/${action}`, { method: 'POST' })
      if (list.items.length === 1 && page > 0) { setList(null); setPage(page - 1) } else await load()
    } catch (e) { setError(e.message); load() } finally { setBusyId(null) }
  }

  if (!list) return error ? <div className="banner err">{error}</div> : <p className="muted">Loading…</p>
  return (
    <>
      <h2>Officer approvals</h2>
      {error && <div className="banner err">{error}</div>}
      <div className="card">
        {list.total === 0 ? <p className="muted">No officer accounts are waiting for approval.</p> : list.items.length === 0 ? (
          <p className="muted">No officers on this page.</p>
        ) : (
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Mobile</th><th>Barangay</th><th></th></tr></thead>
            <tbody>
              {list.items.map((o) => (
                <tr key={o.userId}>
                  <td>{o.fullName}</td><td>{o.email}</td><td>{o.phoneNumber}</td>
                  <td>{o.barangay?.name}, {o.barangay?.cityMunicipality}</td>
                  <td className="actions">
                    <button className="btn primary" disabled={busyId !== null} onClick={() => decide(o.userId, 'approve')}>{busyId === o.userId ? 'Saving…' : 'Approve'}</button>
                    <button className="btn danger" disabled={busyId !== null} onClick={() => decide(o.userId, 'reject')}>{busyId === o.userId ? 'Saving…' : 'Reject'}</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
        {list.total > pageSize && <div className="actions">
          <button className="btn ghost" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span className="muted">Page {page + 1} · {list.total} pending</span>
          <button className="btn ghost" disabled={(page + 1) * pageSize >= list.total} onClick={() => setPage(page + 1)}>Next</button>
        </div>}
      </div>
    </>
  )
}
