import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api'
import { ErrorMessage, Loading, ProgressBar, TaskTable } from '../components/ui'
import { fmtDate, fmtMinutes } from '../format'

export default function Dashboard() {
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)

  const load = useCallback(() => {
    api.dashboard().then(setData).catch(setError)
  }, [])
  useEffect(load, [load])

  const complete = async (task) => {
    try {
      await api.completeTask(task.id)
      load()
    } catch (err) {
      setError(err)
    }
  }

  if (error && !data) return <ErrorMessage error={error} />
  if (!data) return <Loading />

  return (
    <>
      <ErrorMessage error={error} />
      <section>
        <div className="section-head">
          <h2>Obiective active</h2>
          <Link className="btn primary" to="/goals?new=1">+ Obiectiv</Link>
        </div>
        {data.activeGoals.length === 0 ? (
          <p className="muted">Nu ai obiective active. Creează primul obiectiv!</p>
        ) : (
          <div className="grid">
            {data.activeGoals.map((g) => (
              <Link key={g.id} to={`/goals/${g.id}`} className="card goal-card">
                <div className="goal-card-head">
                  <strong>{g.title}</strong>
                  {g.overdue && <span className="badge late">Termen depășit</span>}
                </div>
                <ProgressBar value={g.progress} />
                <div className="muted small">
                  {g.doneCount}/{g.taskCount} task-uri · {fmtMinutes(g.minutesWorked)} lucrate · termen {fmtDate(g.dueDate)}
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>

      <section>
        <h2>Task-uri pentru azi</h2>
        <TaskTable tasks={data.todayTasks} showGoal onComplete={complete} emptyText="Nimic programat pentru azi." />
      </section>

      {data.inProgressTasks.length > 0 && (
        <section>
          <h2>În lucru</h2>
          <TaskTable tasks={data.inProgressTasks} showGoal onComplete={complete} />
        </section>
      )}

      <section>
        <h2 className={data.overdueTasks.length ? 'text-late' : ''}>Întârziate ({data.overdueTasks.length})</h2>
        <TaskTable tasks={data.overdueTasks} showGoal onComplete={complete} emptyText="Niciun task întârziat. 👍" />
      </section>
    </>
  )
}
