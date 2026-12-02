export const fmtTime = (iso) => (iso ? new Date(iso).toLocaleString([], { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' }) : '-')
export const fmtHour = (iso) => new Date(iso).toLocaleTimeString([], { hour: 'numeric' })
export const cap = (s) => (s ? s.charAt(0) + s.slice(1).toLowerCase() : '')
