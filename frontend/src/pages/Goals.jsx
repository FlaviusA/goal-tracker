import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { api } from '../api'
import GoalForm from '../components/GoalForm'
import { ErrorMessage, Loading, ProgressBar } from '../components/ui'
import { GOAL_STATUS, fmtDate, fmtMinutes } from '../format'

export default function Goals() {
  const [params, setParams] = useSearchParams()
  const navigate = useNavigate()
  const [goals, setGoals] = useState(null)
  const [status, setStatus] = useState('')
  const [error, setError] = useState(null)
  const showForm = params.get('new') === '1'

  useEffect(() => {
    api.goals(status || undefined).then(setGoals).catch(setError)
  }, [status])

  const create = async (data) => {
    const goal = await api.createGoal(data)
    navigate(`/goals/${goal.id}`)
  }

  return (
    <>
      <div className="section-head">
        <h1>Obiective</h1>
        <div className="row-inline">
          <select value={status} onChange={(e) => setStatus(e.target.value)} aria-label="Filtru status">
            <option value="">Toate</option>
            {Object.entries(GOAL_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
          {!showForm && <button className="btn primary" onClick={() => setParams({ new: '1' })}>+ Obiectiv nou</button>}
        </div>
      </div>

      {showForm && <GoalForm onSubmit={create} onCancel={() => setParams({})} submitLabel="Creează obiectivul" />}

      <ErrorMessage error={error} />
      {!goals ? <Loading /> : goals.length === 0 ? (
        <p className="muted">Nu există obiective{status ? ' cu acest status' : ''}.</p>
      ) : (
        <div className="grid">
          {goals.map((g) => (
            <Link key={g.id} to={`/goals/${g.id}`} className="card goal-card">
              <div className="goal-card-head">
                <strong>{g.title}</strong>
                <span className={`badge goal-${g.status}`}>{GOAL_STATUS[g.status]}</span>
              </div>
              {g.description && <p className="muted small clamp">{g.description}</p>}
              <ProgressBar value={g.progress} />
              <div className="muted small">
                {g.doneCount}/{g.taskCount} task-uri · {fmtMinutes(g.minutesWorked)} lucrate · termen {fmtDate(g.dueDate)}
                {g.overdue && <span className="badge late">Termen depășit</span>}
              </div>
            </Link>
          ))}
        </div>
      )}
    </>
  )
}
