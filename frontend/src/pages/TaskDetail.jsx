import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api'
import TaskForm from '../components/TaskForm'
import { ErrorMessage, FieldError, Loading, PriorityBadge, StatusBadge } from '../components/ui'
import { fmtClock, fmtDate, fmtDateTime, fmtMinutes } from '../format'

function Timer({ startedAt }) {
  const [now, setNow] = useState(Date.now())
  useEffect(() => {
    setNow(Date.now())
    if (!startedAt) return
    const t = setInterval(() => setNow(Date.now()), 250)
    return () => clearInterval(t)
  }, [startedAt])
  const elapsed = startedAt ? (now - new Date(startedAt).getTime()) / 1000 : 0
  return <div className={`clock ${startedAt ? 'running' : ''}`}>{fmtClock(elapsed)}</div>
}

function ManualTimeForm({ onSubmit }) {
  const [minutes, setMinutes] = useState('')
  const [startedAt, setStartedAt] = useState('')
  const [error, setError] = useState(null)

  const submit = async (e) => {
    e.preventDefault()
    setError(null)
    try {
      await onSubmit({
        minutes: minutes === '' ? null : Number(minutes),
        startedAt: startedAt ? `${startedAt}:00` : null,
      })
      setMinutes('')
      setStartedAt('')
    } catch (err) {
      setError(err)
    }
  }

  return (
    <form className="inline-form" onSubmit={submit} noValidate>
      <label>
        Minute
        <input type="number" min={1} max={1440} value={minutes} onChange={(e) => setMinutes(e.target.value)} />
        <FieldError error={error} name="minutes" />
      </label>
      <label>
        Început (opțional)
        <input type="datetime-local" value={startedAt} onChange={(e) => setStartedAt(e.target.value)} />
        <FieldError error={error} name="startedAt" />
      </label>
      <button className="btn">+ Adaugă timp</button>
      {error && !Object.keys(error.fieldErrors || {}).length && <ErrorMessage error={error} />}
    </form>
  )
}

export default function TaskDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [task, setTask] = useState(null)
  const [entries, setEntries] = useState([])
  const [error, setError] = useState(null)
  const [editing, setEditing] = useState(false)

  const load = useCallback(() => {
    Promise.all([api.task(id), api.timeEntries(id)])
      .then(([t, e]) => { setTask(t); setEntries(e) })
      .catch(setError)
  }, [id])
  useEffect(load, [load])

  const run = (fn) => async () => {
    setError(null)
    try {
      await fn()
      load()
    } catch (err) {
      setError(err)
    }
  }

  const update = async (data) => {
    await api.updateTask(id, data)
    setEditing(false)
    load()
  }

  const remove = async () => {
    if (!confirm(`Ștergi task-ul „${task.title}”?`)) return
    try {
      await api.deleteTask(id)
      navigate(`/goals/${task.goalId}`)
    } catch (err) {
      setError(err)
    }
  }

  if (error && !task) return <ErrorMessage error={error} />
  if (!task) return <Loading />

  const running = Boolean(task.timerStartedAt)
  const done = task.status === 'DONE'
  const ratio = task.estimatedMinutes ? Math.round((task.actualMinutes / task.estimatedMinutes) * 100) : null

  return (
    <>
      <Link to={`/goals/${task.goalId}`} className="back">‹ {task.goalTitle}</Link>
      <ErrorMessage error={error} />

      {editing ? (
        <TaskForm initial={task} onSubmit={update} onCancel={() => setEditing(false)} showStatus />
      ) : (
        <div className="card">
          <div className="section-head">
            <h1>{task.title}</h1>
            <div className="row-inline">
              <button className="btn" onClick={() => setEditing(true)}>Editează</button>
              <button className="btn danger" onClick={remove}>Șterge</button>
            </div>
          </div>
          <div className="meta">
            <span>Status: <StatusBadge status={task.status} /></span>
            <span>Prioritate: <PriorityBadge priority={task.priority} /></span>
            <span>Termen: <strong>{fmtDate(task.dueDate)}</strong>{task.overdue && <span className="badge late">Întârziat</span>}</span>
            <span>Estimat: <strong>{fmtMinutes(task.estimatedMinutes)}</strong></span>
            <span>Real: <strong>{fmtMinutes(task.actualMinutes)}</strong>{ratio !== null && <span className="muted"> ({ratio}% din estimare)</span>}</span>
            {done && <span>Finalizat la: <strong>{fmtDateTime(task.completedAt)}</strong></span>}
          </div>

          <div className="timer-box">
            <Timer startedAt={task.timerStartedAt} />
            <div className="row-inline">
              {!done && !running && <button className="btn primary" onClick={run(() => api.startTimer(id))}>▶ Start</button>}
              {running && <button className="btn warn" onClick={run(() => api.stopTimer(id))}>■ Stop</button>}
              {!done && <button className="btn success" onClick={run(() => api.completeTask(id))}>✓ Finalizează</button>}
              {done && (
                <button className="btn" onClick={run(() => api.updateTask(id, {
                  title: task.title, priority: task.priority, estimatedMinutes: task.estimatedMinutes,
                  dueDate: task.dueDate, status: 'TODO',
                }))}>
                  ↺ Redeschide
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      <section>
        <h2>Sesiuni de lucru</h2>
        <ManualTimeForm onSubmit={async (data) => { await api.addTime(id, data); load() }} />
        {entries.length === 0 ? <p className="muted">Nicio sesiune înregistrată.</p> : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr><th>Început</th><th>Sfârșit</th><th className="num">Durată</th><th>Tip</th><th /></tr>
              </thead>
              <tbody>
                {entries.map((e) => (
                  <tr key={e.id}>
                    <td>{fmtDateTime(e.startedAt)}</td>
                    <td>{e.running ? <span className="pulse">în desfășurare</span> : fmtDateTime(e.endedAt)}</td>
                    <td className="num">{e.running ? '—' : fmtMinutes(e.durationMinutes)}</td>
                    <td className="muted">{e.manual ? 'manual' : 'cronometru'}</td>
                    <td className="actions">
                      {!e.running && (
                        <button className="btn ghost small" title="Șterge sesiunea"
                          onClick={run(() => api.deleteTimeEntry(e.id))}>✕</button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </>
  )
}
