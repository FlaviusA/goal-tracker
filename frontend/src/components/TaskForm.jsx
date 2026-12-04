import { useState } from 'react'
import { PRIORITY, TASK_STATUS } from '../format'
import { ErrorMessage, FieldError } from './ui'

/* Form pentru crearea Taskurilor */
export default function TaskForm({ initial, onSubmit, onCancel, submitLabel = 'Salvează', showStatus = false }) {
  const [form, setForm] = useState({
    title: initial?.title ?? '',
    priority: initial?.priority ?? 'MEDIUM',
    estimatedMinutes: initial?.estimatedMinutes ?? '',
    dueDate: initial?.dueDate ?? '',
    status: initial?.status ?? 'TODO',
  })
  const [error, setError] = useState(null)
  const [saving, setSaving] = useState(false)
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setSaving(true)
    setError(null)
    try {
      await onSubmit({
        title: form.title,
        priority: form.priority,
        estimatedMinutes: form.estimatedMinutes === '' ? null : Number(form.estimatedMinutes),
        dueDate: form.dueDate || null,
        status: showStatus ? form.status : undefined,
      })
      if (!initial) setForm({ ...form, title: '', estimatedMinutes: '', dueDate: '' })
    } catch (err) {
      setError(err)
    } finally {
      setSaving(false)
    }
  }

  return (
    <form className="card form" onSubmit={submit} noValidate>
      <ErrorMessage error={error} />
      <label>
        Titlu *
        <input value={form.title} onChange={set('title')} maxLength={200} autoFocus />
        <FieldError error={error} name="title" />
      </label>
      <div className="row">
        <label>
          Prioritate
          <select value={form.priority} onChange={set('priority')}>
            {Object.entries(PRIORITY).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
        </label>
        <label>
          Durată estimată (minute)
          <input type="number" min={1} value={form.estimatedMinutes} onChange={set('estimatedMinutes')} />
          <FieldError error={error} name="estimatedMinutes" />
        </label>
        <label>
          Termen
          <input type="date" value={form.dueDate} onChange={set('dueDate')} />
        </label>
        {showStatus && (
          <label>
            Status
            <select value={form.status} onChange={set('status')}>
              {Object.entries(TASK_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </select>
          </label>
        )}
      </div>
      <div className="form-actions">
        <button className="btn primary" disabled={saving}>{saving ? 'Se salvează…' : submitLabel}</button>
        {onCancel && <button type="button" className="btn ghost" onClick={onCancel}>Renunță</button>}
      </div>
    </form>
  )
}
