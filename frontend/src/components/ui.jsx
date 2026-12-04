import { Link } from 'react-router-dom'
import { PRIORITY, TASK_STATUS, fmtDate, fmtMinutes } from '../format'

export function ProgressBar({ value }) {
  return (
    <div className="progress" role="progressbar" aria-valuenow={value} aria-valuemin={0} aria-valuemax={100}>
      <div className="progress-fill" style={{ width: `${value}%` }} />
      <span className="progress-label">{value}%</span>
    </div>
  )
}

export function ErrorMessage({ error }) {
  if (!error) return null
  return <div className="alert error">{error.message || String(error)}</div>
}

export function FieldError({ error, name }) {
  const msg = error?.fieldErrors?.[name]
  return msg ? <span className="field-error">{msg}</span> : null
}

export function StatusBadge({ status }) {
  return <span className={`badge status-${status}`}>{TASK_STATUS[status] ?? status}</span>
}

export function PriorityBadge({ priority }) {
  return <span className={`badge prio-${priority}`}>{PRIORITY[priority] ?? priority}</span>
}

export function Loading() {
  return <p className="muted">Se încarcă…</p>
}

/** Tabel de task-uri folosit în mai multe pagini. */
export function TaskTable({ tasks, showGoal = false, onComplete, emptyText = 'Nu există task-uri.' }) {
  if (tasks.length === 0) return <p className="muted">{emptyText}</p>
  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>Titlu</th>
            {showGoal && <th>Obiectiv</th>}
            <th>Prioritate</th>
            <th className="num">Estimat</th>
            <th className="num">Real</th>
            <th>Status</th>
            <th>Termen</th>
            {onComplete && <th />}
          </tr>
        </thead>
        <tbody>
          {tasks.map((t) => (
            <tr key={t.id} className={t.overdue ? 'overdue' : ''}>
              <td>
                <Link to={`/tasks/${t.id}`}>{t.title}</Link>
                {t.timerStartedAt && <span className="pulse" title="Cronometru pornit"> ●</span>}
              </td>
              {showGoal && <td><Link to={`/goals/${t.goalId}`} className="muted">{t.goalTitle}</Link></td>}
              <td><PriorityBadge priority={t.priority} /></td>
              <td className="num">{fmtMinutes(t.estimatedMinutes)}</td>
              <td className="num">{fmtMinutes(t.actualMinutes)}</td>
              <td><StatusBadge status={t.status} /></td>
              <td>
                {fmtDate(t.dueDate)}
                {t.overdue && <span className="badge late">Întârziat</span>}
              </td>
              {onComplete && (
                <td className="actions">
                  {t.status !== 'DONE' && (
                    <button className="btn small" onClick={() => onComplete(t)}>✓ Finalizează</button>
                  )}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
