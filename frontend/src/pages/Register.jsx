import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth'
import { ErrorMessage, FieldError } from '../components/ui'

export default function Register() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [confirm, setConfirm] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    if (password !== confirm) {
      setError({ message: 'Parolele nu coincid', fieldErrors: { confirm: 'Parolele nu coincid' } })
      return
    }
    setBusy(true)
    setError(null)
    try {
      await register(email, password)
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
        <h1 className="brand-title">Cont nou</h1>
        <ErrorMessage error={error} />
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} autoFocus autoComplete="email" />
          <FieldError error={error} name="email" />
        </label>
        <label>
          Parolă (minim 8 caractere)
          <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} autoComplete="new-password" />
          <FieldError error={error} name="password" />
        </label>
        <label>
          Confirmă parola
          <input type="password" value={confirm} onChange={(e) => setConfirm(e.target.value)} autoComplete="new-password" />
          <FieldError error={error} name="confirm" />
        </label>
        <button className="btn primary block" disabled={busy}>{busy ? 'Se creează…' : 'Creează cont'}</button>
        <p className="muted small">
          Ai deja cont? <Link to="/login">Autentifică-te</Link>
        </p>
      </form>
    </div>
  )
}
