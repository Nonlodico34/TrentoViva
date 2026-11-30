import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { spacesApi } from '../../api/spaces.api'
import type { SpaceResponse } from '../../api/types'
import { ConfirmModal } from '../../components/common/ConfirmModal'
import { SpaceStatusBadge } from '../../components/common/StatusBadge'
import { SidebarLayout } from '../../components/layout/SidebarLayout'
import { useAuth, useToast } from '../../context/context-defs'
import { LANDLORD_NAV_ITEMS } from './landlord-nav'

export function LandlordSpacesPage() {
  const { user } = useAuth()
  const { showToast } = useToast()

  const [spaces, setSpaces] = useState<SpaceResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [deleteTarget, setDeleteTarget] = useState<SpaceResponse | null>(null)
  const [deleting, setDeleting] = useState(false)

  useEffect(() => {
    spacesApi
      .listPublicSpaces()
      .then((list) => {
        setSpaces(user ? list.filter((s) => s.landlordId === user.id) : list)
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [user, showToast])

  const handleDelete = async () => {
    if (!deleteTarget) return
    setDeleting(true)
    try {
      await spacesApi.deleteSpace(deleteTarget.id)
      setSpaces((prev) => prev.filter((s) => s.id !== deleteTarget.id))
      showToast('Locale eliminato correttamente.', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setDeleting(false)
      setDeleteTarget(null)
    }
  }

  return (
    <SidebarLayout
      title="I miei Locali"
      navItems={LANDLORD_NAV_ITEMS}
      headerRight={
        <Link to="/landlord/spaces/new" className="btn btn-primary btn-sm">
          <i className="bi bi-plus-lg me-1" /> Nuovo Locale
        </Link>
      }
    >
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : spaces.length === 0 ? (
        <div className="tv-card p-5 text-center">
          <p className="text-secondary mb-3">Non hai ancora inserito alcun locale commerciale.</p>
          <Link to="/landlord/spaces/new" className="btn btn-primary">
            Inserisci il tuo primo locale
          </Link>
        </div>
      ) : (
        <div className="row g-4">
          {spaces.map((sp) => (
            <div className="col-md-6" key={sp.id}>
              <div className="tv-card p-4 h-100 d-flex flex-column">
                <div className="d-flex justify-content-between align-items-start gap-2 mb-2">
                  <div>
                    <h2 className="h5 fw-bold mb-1">{sp.title}</h2>
                    <p className="text-secondary small mb-0">{sp.address}</p>
                  </div>
                  <SpaceStatusBadge status={sp.status} />
                </div>

                {sp.status === 'REJECTED' && sp.rejectionReason && (
                  <div className="alert alert-danger py-2 small my-2">
                    <strong>Motivazione rifiuto Admin:</strong> {sp.rejectionReason}
                  </div>
                )}

                <div className="d-flex gap-3 text-secondary small my-3">
                  <span>
                    <i className="bi bi-rulers me-1" /> {sp.areaSqm} mq
                  </span>
                  <span>
                    <i className="bi bi-tag me-1" /> Cat. {sp.category}
                  </span>
                  <span className="fw-semibold text-primary">
                    &euro;{sp.dailyPrice.toFixed(2)} / giorno
                  </span>
                </div>

                <div className="mt-auto pt-3 border-top d-flex gap-2">
                  <Link
                    to={`/landlord/spaces/${sp.id}/edit`}
                    className="btn btn-outline-primary btn-sm"
                  >
                    <i className="bi bi-pencil me-1" /> Modifica
                  </Link>
                  <Link to={`/spaces/${sp.id}`} className="btn btn-outline-secondary btn-sm">
                    Anteprima
                  </Link>
                  <button
                    type="button"
                    className="btn btn-outline-danger btn-sm ms-auto"
                    onClick={() => setDeleteTarget(sp)}
                  >
                    <i className="bi bi-trash" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      <ConfirmModal
        show={Boolean(deleteTarget)}
        title="Elimina locale"
        message={`Vuoi eliminare "${deleteTarget?.title}"? L'operazione non è consentita se esistono prenotazioni future già pagate.`}
        confirmLabel="Elimina"
        confirmVariant="danger"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </SidebarLayout>
  )
}