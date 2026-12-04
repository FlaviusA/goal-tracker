export const TASK_STATUS = { TODO: 'De făcut', IN_PROGRESS: 'În lucru', DONE: 'Finalizat' }
export const PRIORITY = { LOW: 'Scăzută', MEDIUM: 'Medie', HIGH: 'Înaltă' }
export const GOAL_STATUS = { ACTIVE: 'Activ', COMPLETED: 'Finalizat', ARCHIVED: 'Arhivat' }
export const MONTHS = ['Ian', 'Feb', 'Mar', 'Apr', 'Mai', 'Iun', 'Iul', 'Aug', 'Sep', 'Oct', 'Noi', 'Dec']
export const MONTHS_LONG = [
  'ianuarie', 'februarie', 'martie', 'aprilie', 'mai', 'iunie',
  'iulie', 'august', 'septembrie', 'octombrie', 'noiembrie', 'decembrie',
]

/** 130 → "2h 10m" */
export function fmtMinutes(min) {
  if (min === null || min === undefined) return '—'
  const h = Math.floor(min / 60)
  const m = min % 60
  if (h === 0) return `${m}m`
  return m === 0 ? `${h}h` : `${h}h ${m}m`
}

/** "2026-12-04" → "04.12.2026" */
export function fmtDate(iso) {
  if (!iso) return '—'
  const [y, m, d] = iso.slice(0, 10).split('-')
  return `${d}.${m}.${y}`
}

/** "2026-12-04T18:05:00" → "04.12.2026 18:05" */
export function fmtDateTime(iso) {
  if (!iso) return '—'
  return `${fmtDate(iso)} ${iso.slice(11, 16)}`
}

/** 3725 secunde → "01:02:05" */
export function fmtClock(totalSeconds) {
  const s = Math.max(0, Math.floor(totalSeconds))
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(Math.floor(s / 3600))}:${pad(Math.floor((s % 3600) / 60))}:${pad(s % 60)}`
}

export function todayIso() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
