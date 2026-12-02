import { useEffect, useState } from 'react'
import { adminApi } from '../../api/admin.api'
import { extractApiError } from '../../api/client'
import type { SpaceResponse } from '../../api/types'
import { useToast } from '../../context/context-defs'

export function AdminSpaceValidationPage() {
  const { showToast } = useToast()
  const [pending, setPending] = useState<SpaceResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [rejectingId, setRejectingId] = useState<number | null>(null)
  const [rejectionReason, setRejectionReason] = useState('')
  const [processingId, setProcessingId] = useState<number | null>(null)

  useEffect(() => {
    adminApi
      .getPendingSpaces()
      .then(setPending)
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [showToast])

  const handleApprove = async (spaceId: number) => {
    setProcessingId(spaceId)
    try {
      await adminApi.validateSpace(spaceId, true)
      setPending((prev) => prev.filter((s) => s.id !== spaceId))
      showToast('Locale approvato e pubblicato sulla mappa!', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setProcessingId(null)
    }
  }

  const handleReject = async (spaceId: number) => {
    if (!rejectionReason.trim()) {
      showToast('Inserisci una motivazione per il rifiuto.', 'warning')
      return
    }
    setProcessingId(spaceId)
    try {
      await adminApi.validateSpace(spaceId, false, rejectionReason.trim())
      setPending((prev) => prev.filter((s) => s.id !== spaceId))
      setRejectingId(null)
      setRejectionReason('')
      showToast('Locale rifiutato e proprietario notificato.', 'info')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setProcessingId(null)
    }
  }

  return (
    <>
      <h1 className="h3 fw-bold mb-4">Coda Validazione Locali</h1>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : pending.length === 0 ? (
        <div className="tv-card p-5 text-center text-secondary">
          <i className="bi bi-check-circle fs-1 text-success d-block mb-2" />
          Nessun nuovo locale in attesa di validazione.
        </div>
      ) : (
        <div className="row g-4">
          {pending.map((sp) => {
            const photos = sp.media?.filter((m) => m.mediaType === 'PHOTO') ?? []
            const docs = sp.media?.filter((m) => m.mediaType === 'FLOORPLAN_DOC') ?? []
            return (
              <div className="col-lg-6" key={sp.id}>
                <div className="tv-card p-4 h-100 d-flex flex-column">
                  <div className="d-flex justify-content-between align-items-start mb-2">
                    <div>
                      <span className="badge bg-warning-subtle text-warning-emphasis mb-1">
                        In attesa di validazione
                      </span>
                      <h2 className="h5 fw-bold mb-1">{sp.title}</h2>
                      <p className="text-secondary small mb-0">{sp.address}</p>
                    </div>
                    <span className="fw-bold text-primary">&euro;{sp.dailyPrice}/gg</span>
                  </div>

                  <p className="small text-secondary my-2">{sp.description}</p>

                  <div className="d-flex gap-3 small mb-3">
                    <span>
                      <strong>Metratura:</strong> {sp.areaSqm} mq
                    </span>
                    <span>
                      <strong>Categoria:</strong> {sp.category}
                    </span>
                    <span>
                      <strong>Media:</strong> {photos.length} foto, {docs.length} planimetrie
                    </span>
                  </div>

                  {photos.length > 0 && (
                    <div className="mb-3">
                      <div className="small fw-semibold text-secondary mb-1">Anteprima fotografie</div>
                      <div className="d-flex gap-2 overflow-auto pb-1">
                        {photos.map((p, idx) => (
                          <a key={p.id} href={p.fileUrl} target="_blank" rel="noreferrer">
                            <img
                              src={p.fileUrl}
                              alt={`Foto ${idx + 1}`}
                              className="rounded border object-fit-cover"
                              style={{ width: 72, height: 54 }}
                            />
                          </a>
                        ))}
                      </div>
                    </div>
                  )}

                  {docs.length > 0 && (
                    <div className="d-flex flex-wrap gap-2 mb-3">
                      {docs.map((doc, idx) => (
                        <a
                          key={doc.id}
                          href={doc.fileUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="btn btn-outline-secondary btn-sm"
                        >
                          <i className="bi bi-file-earmark-pdf me-1" /> Planimetria #{idx + 1}
                        </a>
                      ))}
                    </div>
                  )}

                  {rejectingId === sp.id ? (
                    <div className="mt-auto pt-3 border-top">
                      <label className="form-label small fw-semibold text-danger">
                        Motivazione del rifiuto *
                      </label>
                      <textarea
                        className="form-control form-control-sm mb-2"
                        rows={2}
                        placeholder="Es. Planimetria illeggibile o dati catastali incompleti..."
                        value={rejectionReason}
                        onChange={(e) => setRejectionReason(e.target.value)}
                      />
                      <div className="d-flex gap-2">
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          disabled={processingId === sp.id}
                          onClick={() => handleReject(sp.id)}
                        >
                          Conferma rifiuto
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline-secondary btn-sm"
                          onClick={() => {
                            setRejectingId(null)
                            setRejectionReason('')
                          }}
                        >
                          Annulla
                        </button>
                      </div>
                    </div>
                  ) : (
                    <div className="mt-auto pt-3 border-top d-flex gap-2">
                      <button
                        type="button"
                        className="btn btn-success btn-sm px-3"
                        disabled={processingId === sp.id}
                        onClick={() => handleApprove(sp.id)}
                      >
                        <i className="bi bi-check-lg me-1" /> Approva
                      </button>
                      <button
                        type="button"
                        className="btn btn-outline-danger btn-sm px-3"
                        disabled={processingId === sp.id}
                        onClick={() => setRejectingId(sp.id)}
                      >
                        <i className="bi bi-x-lg me-1" /> Rifiuta
                      </button>
                    </div>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      )}
    </>
  )
}