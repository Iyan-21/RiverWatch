import { useCallback, useEffect, useState } from 'react'
import { api } from '../api.js'
import Field from '../components/Field.jsx'

const EMPTY = { householdName: '', addressDescription: '', zoneId: '', memberCount: '', contactNumber: '', notifyEnabled: true }

export default function ResidentHousehold() {
  const [zones, setZones] = useState([])
  const [household, setHousehold] = useState(null)
  const [form, setForm] = useState(EMPTY)
  const [loaded, setLoaded] = useState(false)
  const [errors, setErrors] = useState({})
  const [message, setMessage] = useState('')
  const [ok, setOk] = useState('')
  const [busy, setBusy] = useState(false)
  const [linkBusy, setLinkBusy] = useState(false)
  const [link, setLink] = useState(null)

  const fill = (h) => setForm({ householdName: h.householdName, addressDescription: h.addressDescription, zoneId: String(h.zoneId),
    memberCount: String(h.memberCount), contactNumber: h.contactNumber, notifyEnabled: h.notifyEnabled })

  const load = useCallback(async () => {
    try {
      setZones(await api('/resident/zones'))
      try { const h = await api('/resident/household'); setHousehold(h); fill(h) } catch (e) { if (e.status !== 404) throw e }
    } catch (e) { setMessage(e.message) } finally { setLoaded(true) }
  }, [])
  useEffect(() => { load() }, [load])

  // While a link code is showing, check every 4 seconds whether Telegram has confirmed it.
  useEffect(() => {
    if (!link || household?.telegramLinked) return undefined
    const t = setInterval(() => api('/resident/household').then((h) => { setHousehold(h); if (h.telegramLinked) setLink(null) }).catch(() => {}), 4000)
    return () => clearInterval(t)
  }, [link, household])

  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  async function submit(e) {
    e.preventDefault()
    const fe = {}
    if (!form.householdName.trim()) fe.householdName = 'Household name is required.'
    if (!form.addressDescription.trim()) fe.addressDescription = 'Address description is required.'
    if (!form.zoneId) fe.zoneId = 'Choose your flood zone.'
    const n = Number(form.memberCount)
    if (!Number.isInteger(n) || n < 1 || n > 50) fe.memberCount = 'Enter a whole number from 1 to 50.'
    if (!/^(\+63|0)9\d{9}$/.test(form.contactNumber.trim())) fe.contactNumber = 'Use a Philippine mobile number like 09171234567.'
    setErrors(fe); setMessage(''); setOk('')
    if (Object.keys(fe).length) return
    setBusy(true)
    try {
      const h = await api('/resident/household', { method: 'PUT', body: { ...form, zoneId: Number(form.zoneId), memberCount: n } })
      setHousehold(h); fill(h); setOk('Household saved.')
    } catch (err) { setErrors(err.fieldErrors || {}); setMessage(err.message) } finally { setBusy(false) }
  }

  async function startLink() {
    setMessage(''); setLinkBusy(true)
    try { setLink(await api('/resident/household/telegram-link', { method: 'POST' })) } catch (err) { setMessage(err.message) } finally { setLinkBusy(false) }
  }

  async function unlink() {
    if (!window.confirm('Stop receiving alerts on Telegram?')) return
    setLinkBusy(true)
    try { setHousehold(await api('/resident/household/telegram-link', { method: 'DELETE' })); setLink(null) } catch (err) { setMessage(err.message) } finally { setLinkBusy(false) }
  }

  if (!loaded) return <p className="muted">Loading…</p>
  return (
    <>
      <h2>My household</h2>
      <p className="muted">Tell your barangay where you live so you can be warned before flooding.</p>
      {ok && <div className="banner ok" role="status">{ok}</div>}
      {message && <div className="banner err" role="alert">{message}</div>}
      <form className="card form-card" onSubmit={submit} noValidate>
        <Field label="Household name" name="householdName" error={errors.householdName}>
          <input id="householdName" maxLength={120} value={form.householdName} onChange={set('householdName')} placeholder="e.g. Abesia family" />
        </Field>
        <Field label="Address / landmark" name="addressDescription" error={errors.addressDescription}>
          <input id="addressDescription" maxLength={255} value={form.addressDescription} onChange={set('addressDescription')} placeholder="Street, purok or nearest landmark" />
        </Field>
        <Field label="Flood zone" name="zoneId" error={errors.zoneId}>
          <select id="zoneId" value={form.zoneId} onChange={set('zoneId')}>
            <option value="">Choose a zone…</option>
            {zones.map((z) => <option key={z.zoneId} value={z.zoneId}>{z.name} ({z.riskLevel.toLowerCase()} risk)</option>)}
          </select>
        </Field>
        <div className="two">
          <Field label="Members in household" name="memberCount" error={errors.memberCount}>
            <input id="memberCount" inputMode="numeric" value={form.memberCount} onChange={set('memberCount')} />
          </Field>
          <Field label="Contact number" name="contactNumber" error={errors.contactNumber}>
            <input id="contactNumber" inputMode="tel" value={form.contactNumber} onChange={set('contactNumber')} placeholder="09171234567" />
          </Field>
        </div>
        <label className="check"><input type="checkbox" checked={form.notifyEnabled} onChange={(e) => setForm({ ...form, notifyEnabled: e.target.checked })} /> Send me alerts</label>
        <button className="btn primary" disabled={busy}>{busy ? 'Saving…' : household ? 'Save changes' : 'Register household'}</button>
      </form>

      {household && household.verificationStatus !== 'VERIFIED' && (
        <div className={`banner ${household.verificationStatus === 'REJECTED' ? 'err' : 'info'}`}>
          {household.verificationStatus === 'REJECTED'
            ? 'Your barangay officer rejected this registration. Please correct your details or contact the barangay.'
            : 'Waiting for your barangay officer to verify your household. You receive alerts after it is verified.'}
        </div>
      )}
      {household && (
        <div className="card">
          <h3>Telegram alerts</h3>
          {household.telegramLinked ? (
            <>
              <p>Telegram is linked. {household.notifyEnabled ? 'You will receive alerts there.' : 'Alerts are switched off above.'}</p>
              <button className="btn danger" disabled={linkBusy} onClick={unlink}>{linkBusy ? 'Unlinking…' : 'Unlink Telegram'}</button>
            </>
          ) : (
            <>
              <p className="muted">Link your Telegram account to receive flood alerts as messages.</p>
              {!link && <button className="btn primary" disabled={linkBusy} onClick={startLink}>{linkBusy ? 'Linking…' : 'Link Telegram'}</button>}
              {link && !link.telegramConfigured && <div className="banner info">Telegram alerts are not switched on for this system yet. Ask your administrator to set the bot token.</div>}
              {link && link.telegramConfigured && (
                <div className="banner info">
                  {link.deepLink
                    ? <p>Open <a href={link.deepLink} target="_blank" rel="noreferrer">this link</a> in Telegram and press <b>Start</b>.</p>
                    : <p>Open Telegram, search for the RiverWatch bot and send: <b>/start {link.code}</b></p>}
                  <p className="small">Code <b>{link.code}</b> is valid for 10 minutes. This page updates when linking succeeds.</p>
                </div>
              )}
            </>
          )}
        </div>
      )}
    </>
  )
}
