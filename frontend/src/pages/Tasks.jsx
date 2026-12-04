import { useEffect, useState } from 'react'
import { api } from '../api'
import { ErrorMessage, Loading, TaskTable } from '../components/ui'
import { PRIORITY, TASK_STATUS } from '../format'

const EMPTY = { q: '', status: '', priority: '', goalId: '', from: '', to: '', overdue: false }

export default function Tasks() {
  const [filters, setFilters] = useState(EMPTY)
  const [goals, setGoals] = useState([])
  const [tasks, setTasks] = useState(null)
  const [error, setError] = useState(null)
  const set = (k) => (e) =>
    setFilters({ ...filters, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value })

  useEffect(() => {
    api.goals().then(setGoals).catch(setError)
  }, [])

  useEffect(() => {
    // mică întârziere ca să nu trimitem o cerere la fiecare tastă
    const t = setTimeout(() => {
      api.searchTasks(filters)
        .then((r) => { setTasks(r); setError(null) })
        .catch(setError)
    }, 250)
    return () => clearTimeout(t)
  }, [filters])

  const complete = async (task) => {
    try {
      await api.completeTask(task.id)
      setFilters({ ...filters })
    } catch (err) {
      setError(err)
    }
  }

  return (
    <>
      <h1>Task-uri</h1>
      <div className="card filters">
        <input placeholder="Caută după titlu…" value={filters.q} onChange={set('q')} />
        <select value={filters.status} onChange={set('status')} aria-label="Status">
          <option value="">Orice status</option>
          {Object.entries(TASK_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        <select value={filters.priority} onChange={set('priority')} aria-label="Prioritate">
          <option value="">Orice prioritate</option>
          {Object.entries(PRIORITY).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
        </select>
        <select value={filters.goalId} onChange={set('goalId')} aria-label="Obiectiv">
          <option value="">Toate obiectivele</option>
          {goals.map((g) => <option key={g.id} value={g.id}>{g.title}</option>)}
        </select>
        <label className="inline">Termen de la <input type="date" value={filters.from} onChange={set('from')} /></label>
        <label className="inline">până la <input type="date" value={filters.to} onChange={set('to')} /></label>
        <label className="inline check"><input type="checkbox" checked={filters.overdue} onChange={set('overdue')} /> Doar întârziate</label>
        <button className="btn ghost small" onClick={() => setFilters(EMPTY)}>Resetează</button>
      </div>
      <ErrorMessage error={error} />
      {!tasks ? <Loading /> : (
        <>
          <p className="muted small">{tasks.length} rezultate</p>
          <TaskTable tasks={tasks} showGoal onComplete={complete} emptyText="Niciun task nu corespunde filtrelor." />
        </>
      )}
    </>
  )
}
