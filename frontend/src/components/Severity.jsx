import { cap } from './format.js'

export default function Severity({ value }) {
  return <span className={`sev ${String(value).toLowerCase()}`}>{cap(value)}</span>
}
