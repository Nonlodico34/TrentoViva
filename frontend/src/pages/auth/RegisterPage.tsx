import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import type { UserRole } from '../../api/types'
import { LogoTrentoViva } from '../../components/common/LogoTrentoViva'
import { useAuth, useToast } from '../../context/context-defs'

const SELECTABLE_ROLES: Array<{ value: UserRole; label: string; desc: string }> = [
  {
    value: 'CITIZEN',
    label: 'Cittadino / Studente',
    desc: 'Esplora la mappa di Trento, salva gli eventi preferiti e ricevi suggerimenti personalizzati.',
  },
  {
    value: 'CREATOR',
    label: 'Creatore (Startup / Artigiano / Associazione)',
    desc: 'Prenota spazi sfitti per 1–30 giorni e apri il tuo pop-up store.',
  },
  {
    value: 'LANDLORD',
    label: 'Proprietario Immobiliare',
    desc: 'Metti a reddito i tuoi locali inattivi e ottieni i report per incentivi IMU/TARI.',
  },
]

export function RegisterPage() {
  const { register, getDefaultRouteForRole } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [role, setRole] = useState<UserRole>('CITIZEN')
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [phone, setPhone] = useState('')
  const [taxCodeOrVat, setTaxCodeOrVat] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  const needsFiscalId = role === 'CREATOR' || role === 'LANDLORD'

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const user = await register({
        role,
        fullName,
        email,
        password,
        phone: phone || undefined,
        taxCodeOrVat: needsFiscalId && taxCodeOrVat ? taxCodeOrVat : undefined,
      })
      showToast('Registrazione completata!', 'success')
      navigate(getDefaultRouteForRole(user.role))
    } catch (err) {
      setError(extractApiError(err))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="min-vh-100 d-flex align-items-center justify-content-center p-3">
      <div className="tv-card p-4 p-md-5 w-100" style={{ maxWidth: 540 }}>
        <div className="text-center mb-4">
          <Link to="/">
            <LogoTrentoViva size={48} />
          </Link>
          <h2 className="h4 fw-bold mt-3 mb-1">Crea il tuo account</h2>
          <p className="text-secondary small mb-0">
            Scegli il ruolo iniziale (potrai estenderlo in qualsiasi momento dal profilo)
          </p>
        </div>

        {error && (
          <div className="alert alert-danger py-2 small" role="alert">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label className="form-label fw-medium">Tipo di profilo</label>
            <div className="d-flex flex-column gap-2">
              {SELECTABLE_ROLES.map((item) => (
                <label
                  key={item.value}
                  className={`border rounded-3 p-3 ${
                    role === item.value ? 'border-primary bg-light' : ''
                  }`}
                  style={{ cursor: 'pointer' }}
                >
                  <div className="form-check mb-0">
                    <input
                      className="form-check-input"
                      type="radio"
                      name="role"
                      checked={role === item.value}
                      onChange={() => setRole(item.value)}
                    />
                    <span className="form-check-label fw-semibold d-block">{item.label}</span>
                    <span className="text-secondary small">{item.desc}</span>
                  </div>
                </label>
              ))}
            </div>
          </div>

          <div className="mb-3">
            <label htmlFor="regName" className="form-label fw-medium">
              Nome e Cognome / Ragione Sociale *
            </label>
            <input
              id="regName"
              type="text"
              className="form-control"
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              required
            />
          </div>

          <div className="row g-3 mb-3">
            <div className="col-md-6">
              <label htmlFor="regEmail" className="form-label fw-medium">
                Email *
              </label>
              <input
                id="regEmail"
                type="email"
                className="form-control"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label htmlFor="regPhone" className="form-label fw-medium">
                Telefono
              </label>
              <input
                id="regPhone"
                type="tel"
                className="form-control"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
              />
            </div>
          </div>

          <div className="mb-3">
            <label htmlFor="regPassword" className="form-label fw-medium">
              Password (minimo 8 caratteri) *
            </label>
            <input
              id="regPassword"
              type="password"
              className="form-control"
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </div>

          {needsFiscalId && (
            <div className="mb-4">
              <label htmlFor="regFiscal" className="form-label fw-medium">
                Codice Fiscale o Partita IVA *
              </label>
              <input
                id="regFiscal"
                type="text"
                className="form-control"
                value={taxCodeOrVat}
                onChange={(e) => setTaxCodeOrVat(e.target.value)}
                required
              />
              <div className="form-text">
                Necessario per la generazione automatica dei contratti di affitto flash e ricevute.
              </div>
            </div>
          )}

          <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={submitting}>
            {submitting ? 'Registrazione...' : 'Completa registrazione'}
          </button>
        </form>

        <div className="text-center mt-4 pt-3 border-top">
          <span className="text-secondary small">Hai già un account? </span>
          <Link to="/login" className="small fw-semibold text-decoration-none">
            Accedi
          </Link>
        </div>
      </div>
    </div>
  )
}