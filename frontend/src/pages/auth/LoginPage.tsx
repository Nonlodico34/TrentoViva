import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { LogoTrentoViva } from '../../components/common/LogoTrentoViva'
import { useAuth, useToast } from '../../context/context-defs'

export function LoginPage() {
  const { login, getDefaultRouteForRole } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const user = await login({ email, password })
      showToast(`Bentornato, ${user.fullName}!`, 'success')
      navigate(getDefaultRouteForRole(user.role))
    } catch (err) {
      setError(extractApiError(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3">
      <div className="tv-card p-4 p-md-5 w-100" style={{ maxWidth: 440 }}>
        <div className="text-center mb-4">
          <Link to="/">
            <LogoTrentoViva size={52} />
          </Link>
          <p className="text-secondary mt-2 mb-0">Accedi alla piattaforma di rigenerazione urbana</p>
        </div>

        {error && (
          <div className="alert alert-danger py-2 small" role="alert">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label htmlFor="loginEmail" className="form-label fw-medium">
              Email
            </label>
            <input
              id="loginEmail"
              type="email"
              className="form-control"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              autoComplete="email"
            />
          </div>

          <div className="mb-2">
            <label htmlFor="loginPassword" className="form-label fw-medium">
              Password
            </label>
            <input
              id="loginPassword"
              type="password"
              className="form-control"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              autoComplete="current-password"
            />
          </div>

          <div className="text-end mb-4">
            <Link to="/forgot-password" className="small text-decoration-none">
              Password dimenticata?
            </Link>
          </div>

          <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={submitting}>
            {submitting ? 'Accesso in corso...' : 'Accedi'}
          </button>
        </form>

        <div className="text-center mt-4 pt-3 border-top">
          <span className="text-secondary small">Non hai ancora un account? </span>
          <Link to="/register" className="small fw-semibold text-decoration-none">
            Registrati ora
          </Link>
        </div>
      </div>
    </div>
  )
}