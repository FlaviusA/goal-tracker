import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'
import { ErrorMessage, FieldError } from '../components/ui'

export default function Login() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      await login(email, password)
      navigate('/')
    } catch (err) {
      setError(err)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth-page">
      <form className="card auth-card form" onSubmit={submit} noValidate>
        <h1 className="brand-title">◎ Goal Tracker</h1>
        <p className="muted">Autentifică-te pentru a-ți vedea obiectivele.</p>
        <ErrorMessage error={error} />
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoFocus autoComplete="email" />
          <FieldError error={error} name="email" />
        </label>
        <label>
          Parolă
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="current-password" />
          <FieldError error={error} name="password" />
        </label>
        <button className="btn primary block" disabled={busy}>{busy ? 'Se verifică…' : 'Autentificare'}</button>
        <p className="muted small">
          Nu ai cont? <Link to="/register">Înregistrează-te</Link>
        </p>
        <p className="muted small hint">Cont demonstrativ: demo@goaltracker.ro / demo1234</p>
      </form>
    </div>
  )
}
