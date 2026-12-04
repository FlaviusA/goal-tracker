import { useCallback, useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { api } from '../api'
import GoalForm from '../components/GoalForm'
import TaskForm from '../components/TaskForm'
import { ErrorMessage, Loading, ProgressBar, TaskTable } from '../components/ui'
import { GOAL_STATUS, fmtDate, fmtMinutes } from '../format'

export default function GoalDetail() {
  const { id } = useParams()
  const navigate = useNavigate()
  const [goal, setGoal] = useState(null)
  const [tasks, setTasks] = useState([])
  const [error, setError] = useState(null)
  const [editing, setEditing] = useState(false)
  const [addingTask, setAddingTask] = useState(false)

  const load = useCallback(() => {
    Promise.all([api.goal(id), api.goalTasks(id)])
      .then(([g, t]) => { setGoal(g); setTasks(t); setError(null) })
      .catch(setError)
  }, [id])
  useEffect(load, [load])

  const update = async (data) => {
    setGoal(await api.updateGoal(id, data))
    setEditing(false)
  }

  const remove = async () => {
    if (!confirm(`Ștergi obiectivul „${goal.title}” și toate cele ${goal.taskCount} task-uri ale lui?`)) return
    try {
      await api.deleteGoal(id)
      navigate('/goals')
    } catch (err) {
      setError(err)
    }
  }

  const addTask = async (data) => {
    await api.createTask(id, data)
    load()
  }

  const complete = async (task) => {
    try {
      await api.completeTask(task.id)
      load()
    } catch (err) {
      setError(err)
    }
  }

  if (error && !goal) return <ErrorMessage error={error} />
  if (!goal) return <Loading />

  return (
    <>
      <Link to="/goals" className="back">‹ Obiective</Link>
      {editing ? (
        <GoalForm initial={goal} onSubmit={update} onCancel={() => setEditing(false)} showStatus />
      ) : (
        <div className="card">
          <div className="section-head">
            <h1>{goal.title} <span className={`badge goal-${goal.status}`}>{GOAL_STATUS[goal.status]}</span></h1>
            <div className="row-inline">
              <button className="btn" onClick={() => setEditing(true)}>Editează</button>
              <button className="btn danger" onClick={remove}>Șterge</button>
            </div>
          </div>
          {goal.description && <p>{goal.description}</p>}
          <div className="meta">
            <span>Termen: <strong>{fmtDate(goal.dueDate)}</strong>{goal.overdue && <span className="badge late">Depășit</span>}</span>
            <span>Task-uri: <strong>{goal.doneCount}/{goal.taskCount}</strong></span>
            <span>Timp lucrat: <strong>{fmtMinutes(goal.minutesWorked)}</strong></span>
          </div>
          <ProgressBar value={goal.progress} />
        </div>
      )}

      <ErrorMessage error={error} />

      <section>
        <div className="section-head">
          <h2>Task-uri</h2>
          {!addingTask && <button className="btn primary" onClick={() => setAddingTask(true)}>+ Task</button>}
        </div>
        {addingTask && <TaskForm onSubmit={addTask} onCancel={() => setAddingTask(false)} submitLabel="Adaugă task" />}
        <TaskTable tasks={tasks} onComplete={complete} emptyText="Obiectivul nu are încă task-uri." />
      </section>
    </>
  )
}
