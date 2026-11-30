import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { authApi } from '../../api/auth.api'
import { extractApiError } from '../../api/client'
import { ConfirmModal } from '../../components/common/ConfirmModal'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useAuth, useToast } from '../../context/context-defs'

export function AccountSettingsPage() {
  const { user, refreshProfile, deleteAccount } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [fullName, setFullName] = useState(user?.fullName ?? '')
  const [phone, setPhone] = useState(user?.phone ?? '')
  const [bio, setBio] = useState(user?.bio ?? '')
  const [taxCodeOrVat, setTaxCodeOrVat] = useState(user?.taxCodeOrVat ?? '')
  const [saving, setSaving] = useState(false)

  const [showGdprModal, setShowGdprModal] = useState(false)
  const [deleting, setDeleting] = useState(false)

  if (!user) return null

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
          <div className="tv-card p-4 mb-4">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <div>
                <h2 className="h4 fw-bold mb-1">Impostazioni Profilo</h2>
                <p className="text-secondary small mb-0">{user.email}</p>
              </div>
              <span className="badge bg-primary-subtle text-primary px-3 py-2">{user.role}</span>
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
                    onChange={(e) => setTaxCodeOrVat(e.target.value)}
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

          <div className="tv-card p-4 border border-danger border-opacity-25">
            <h3 className="h5 fw-bold text-danger mb-2">
              <i className="bi bi-shield-exclamation me-2" />
              Privacy & Diritto all&apos;Oblio (GDPR)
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