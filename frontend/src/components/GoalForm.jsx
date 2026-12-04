import { useState } from 'react'
import { GOAL_STATUS } from '../format'
import { ErrorMessage, FieldError } from './ui'

export default function GoalForm({ initial, onSubmit, onCancel, submitLabel = 'Salvează', showStatus = false }) {
  const [form, setForm] = useState({
    title: initial?.title ?? '',
    description: initial?.description ?? '',
    dueDate: initial?.dueDate ?? '',
    status: initial?.status ?? 'ACTIVE',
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
        description: form.description || null,
        dueDate: form.dueDate || null,
        status: showStatus ? form.status : undefined,
      })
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
      <label>
        Descriere
        <textarea value={form.description} onChange={set('description')} rows={3} maxLength={2000} />
        <FieldError error={error} name="description" />
      </label>
      <div className="row">
        <label>
          Termen
          <input type="date" value={form.dueDate} onChange={set('dueDate')} />
        </label>
        {showStatus && (
          <label>
            Status
            <select value={form.status} onChange={set('status')}>
              {Object.entries(GOAL_STATUS).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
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
