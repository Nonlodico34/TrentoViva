import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { LogoTrentoViva } from '../../components/common/LogoTrentoViva'

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setSent(true)
  }

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3">
      <div className="tv-card p-4 p-md-5 w-100" style={{ maxWidth: 440 }}>
        <div className="text-center mb-4">
          <Link to="/">
            <LogoTrentoViva size={48} />
          </Link>
          <h2 className="h4 fw-bold mt-3">Recupero Password</h2>
        </div>

        {sent ? (
          <div className="alert alert-success small">
            Se l&apos;indirizzo <strong>{email}</strong> è registrato, riceverai a breve le
            istruzioni per reimpostare la password.
          </div>
        ) : (
          <form onSubmit={handleSubmit}>
            <p className="text-secondary small mb-3">
              Inserisci l&apos;indirizzo e-mail associato al tuo profilo Trento Viva.
            </p>
            <div className="mb-3">
              <label htmlFor="forgotEmail" className="form-label fw-medium">
                Email
              </label>
              <input
                id="forgotEmail"
                type="email"
                className="form-control"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <button type="submit" className="btn btn-primary w-100">
              Invia link di recupero
            </button>
          </form>
        )}

        <div className="text-center mt-4">
          <Link to="/login" className="small text-decoration-none">
            <i className="bi bi-arrow-left me-1" /> Torna al login
          </Link>
        </div>
      </div>
    </div>
  )
}