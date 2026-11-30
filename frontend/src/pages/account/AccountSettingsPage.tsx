import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { authApi } from '../../api/auth.api'
import { extractApiError } from '../../api/client'
import type { UserRole } from '../../api/types'
import { ConfirmModal } from '../../components/common/ConfirmModal'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useAuth, useToast } from '../../context/context-defs'

export function AccountSettingsPage() {
  const { user, hasRole, enableRole, refreshProfile, deleteAccount } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState(user?.fullName ?? '')
  const [phone, setPhone] = useState(user?.phone ?? '')
  const [bio, setBio] = useState(user?.bio ?? '')
  const [taxCodeOrVat, setTaxCodeOrVat] = useState(user?.taxCodeOrVat ?? '')
  const [saving, setSaving] = useState(false)

  const [roleTaxCode, setRoleTaxCode] = useState(user?.taxCodeOrVat ?? '')
  const [enablingRole, setEnablingRole] = useState<UserRole | null>(null)

  const [showGdprModal, setShowGdprModal] = useState(false)
  const [deleting, setDeleting] = useState(false)

  if (!user) return null

  const activeRoles = user.roles && user.roles.length > 0 ? user.roles : [user.role]
  const canExtendRoles = !hasRole('ADMIN') && !hasRole('PUBLIC_ENTITY')

  const handleSave = async (e: FormEvent) => {
    e.preventDefault()
    setSaving(true)
    try {
      await authApi.updateMe({
        fullName,
        phone: phone || undefined,
        bio: bio || undefined,
        taxCodeOrVat: taxCodeOrVat || undefined,
      })
      await refreshProfile()
      showToast('Profilo aggiornato con successo.', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSaving(false)
    }
  }

  const handleEnableRole = async (targetRole: 'CREATOR' | 'LANDLORD') => {
    const cf = roleTaxCode.trim() || taxCodeOrVat.trim()
    if (!cf) {
      showToast(
        'Inserisci il tuo Codice Fiscale o Partita IVA per attivare il profilo contrattuale.',
        'warning',
      )
      return
    }
    setEnablingRole(targetRole)
    try {
      const updated = await enableRole({ role: targetRole, taxCodeOrVat: cf })
      setTaxCodeOrVat(updated.taxCodeOrVat ?? cf)
      showToast(
        targetRole === 'CREATOR'
          ? 'Profilo Creatore attivato! Ora puoi affittare locali temporanei.'
          : 'Profilo Proprietario attivato! Ora puoi pubblicare i tuoi locali sfitti.',
        'success',
      )
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setEnablingRole(null)
    }
  }

  const handleConfirmGdprDelete = async () => {
    setDeleting(true)
    try {
      await deleteAccount()
      showToast('Account eliminato e dati anonimizzati secondo normativa GDPR.', 'info')
      navigate('/')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setDeleting(false)
      setShowGdprModal(false)
    }
  }

  return (
    <StandardLayout>
      <div className="row justify-content-center">
        <div className="col-lg-8">
          {/* Role Extension Card */}
          {canExtendRoles && (
            <div className="tv-card p-4 mb-4" id="roles">
              <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-3">
                <div>
                  <h2 className="h4 fw-bold mb-1">Abilitazioni Account</h2>
                  <p className="text-secondary small mb-0">
                    Con un unico account Trento Viva puoi esplorare eventi, affittare spazi come
                    Creatore e mettere a reddito i tuoi locali come Proprietario.
                  </p>
                </div>
                <div className="d-flex flex-wrap gap-1">
                  {activeRoles.map((r) => (
                    <span key={r} className="badge bg-primary-subtle text-primary px-2 py-1">
                      {r}
                    </span>
                  ))}
                </div>
              </div>

              {(!hasRole('CREATOR') || !hasRole('LANDLORD')) && (
                <div className="mb-3">
                  <label className="form-label small fw-medium">
                    Codice Fiscale o Partita IVA (richiesto per stipulare contratti flash)
                  </label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="Es. RSSMRA85M01L378X oppure 01234567890"
                    value={roleTaxCode}
                    onChange={(e) => setRoleTaxCode(e.target.value)}
                  />
                </div>
              )}

              <div className="row g-3">
                <div className="col-md-6">
                  <div className="border rounded-3 p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                      <div className="d-flex align-items-center justify-content-between mb-1">
                        <span className="fw-bold">
                          <i className="bi bi-shop-window text-primary me-2" />
                          Profilo Creatore
                        </span>
                        {hasRole('CREATOR') && (
                          <span className="badge bg-success-subtle text-success">Attivo</span>
                        )}
                      </div>
                      <p className="text-secondary small mb-3">
                        Affitta locali sfitti da 1 a 30 giorni e pubblica i tuoi pop-up store o
                        eventi sulla mappa.
                      </p>
                    </div>
                    {hasRole('CREATOR') ? (
                      <Link to="/creator/bookings" className="btn btn-outline-primary btn-sm">
                        Vai alle mie prenotazioni
                      </Link>
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={enablingRole !== null}
                        onClick={() => handleEnableRole('CREATOR')}
                      >
                        {enablingRole === 'CREATOR'
                          ? 'Attivazione...'
                          : 'Attiva profilo Creatore'}
                      </button>
                    )}
                  </div>
                </div>

                <div className="col-md-6">
                  <div className="border rounded-3 p-3 h-100 d-flex flex-column justify-content-between">
                    <div>
                      <div className="d-flex align-items-center justify-content-between mb-1">
                        <span className="fw-bold">
                          <i className="bi bi-building text-primary me-2" />
                          Profilo Proprietario
                        </span>
                        {hasRole('LANDLORD') && (
                          <span className="badge bg-success-subtle text-success">Attivo</span>
                        )}
                      </div>
                      <p className="text-secondary small mb-3">
                        Pubblica i tuoi immobili commerciali sfitti a Trento, gestisci le
                        prenotazioni e scarica i report IMU/TARI.
                      </p>
                    </div>
                    {hasRole('LANDLORD') ? (
                      <Link to="/landlord/dashboard" className="btn btn-outline-primary btn-sm">
                        Vai ai miei locali
                      </Link>
                    ) : (
                      <button
                        type="button"
                        className="btn btn-primary btn-sm"
                        disabled={enablingRole !== null}
                        onClick={() => handleEnableRole('LANDLORD')}
                      >
                        {enablingRole === 'LANDLORD'
                          ? 'Attivazione...'
                          : 'Attiva profilo Proprietario'}
                      </button>
                    )}
                  </div>
                </div>
              </div>
            </div>
          )}

          {/* Profile Details Card */}
          <div className="tv-card p-4 mb-4">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <div>
                <h2 className="h4 fw-bold mb-1">Impostazioni Profilo</h2>
                <p className="text-secondary small mb-0">{user.email}</p>
              </div>
            </div>

            <form onSubmit={handleSave}>
              <div className="mb-3">
                <label className="form-label fw-medium">Nome completo / Ragione sociale</label>
                <input
                  type="text"
                  className="form-control"
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                />
              </div>

              <div className="row g-3 mb-3">
                <div className="col-md-6">
                  <label className="form-label fw-medium">Telefono</label>
                  <input
                    type="tel"
                    className="form-control"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                  />
                </div>
                <div className="col-md-6">
                  <label className="form-label fw-medium">Codice Fiscale / P.IVA</label>
                  <input
                    type="text"
                    className="form-control"
                    value={taxCodeOrVat}
                    onChange={(e) => {
                      setTaxCodeOrVat(e.target.value)
                      setRoleTaxCode(e.target.value)
                    }}
                  />
                </div>
              </div>

              <div className="mb-4">
                <label className="form-label fw-medium">Biografia / Descrizione attività</label>
                <textarea
                  className="form-control"
                  rows={3}
                  value={bio}
                  onChange={(e) => setBio(e.target.value)}
                />
              </div>

              <button type="submit" className="btn btn-primary px-4" disabled={saving}>
                {saving ? 'Salvataggio...' : 'Salva modifiche'}
              </button>
            </form>
          </div>

          {/* GDPR Card */}
          <div className="tv-card p-4 border border-danger border-opacity-25">
            <h3 className="h5 fw-bold text-danger mb-2">
              <i className="bi bi-shield-exclamation me-2" />
              Privacy &amp; Diritto all&apos;Oblio (GDPR)
            </h3>
            <p className="text-secondary small mb-3">
              Puoi richiedere in qualsiasi momento la cancellazione definitiva del tuo account. I
              dati personali identificativi verranno rimossi e gli eventuali contratti storici
              saranno anonimizzati nel rispetto degli obblighi fiscali.
            </p>
            <button
              type="button"
              className="btn btn-outline-danger btn-sm"
              onClick={() => setShowGdprModal(true)}
            >
              Elimina account definitivamente
            </button>
          </div>
        </div>
      </div>

      <ConfirmModal
        show={showGdprModal}
        title="Conferma eliminazione account (GDPR)"
        message="Questa azione è irreversibile: il tuo profilo personale verrà disattivato e i tuoi dati identificativi saranno anonimizzati. Confermi di voler procedere?"
        confirmLabel="Sì, elimina il mio account"
        confirmVariant="danger"
        loading={deleting}
        onConfirm={handleConfirmGdprDelete}
        onCancel={() => setShowGdprModal(false)}
      />
    </StandardLayout>
  )
}