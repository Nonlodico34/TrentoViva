import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { bookingsApi } from '../../api/bookings.api'
import { extractApiError } from '../../api/client'
import { reviewsApi } from '../../api/reviews.api'
import { spacesApi } from '../../api/spaces.api'
import type { BookingQuoteResponse, ReviewResponse, SpaceResponse } from '../../api/types'
import { StarRating } from '../../components/common/StarRating'
import { SpaceStatusBadge } from '../../components/common/StatusBadge'
import { useAuth, useToast } from '../../context/context-defs'

export function SpaceDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { user, isAuthenticated, hasRole, enableRole } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [space, setSpace] = useState<SpaceResponse | null>(null)
  const [reviews, setReviews] = useState<ReviewResponse[]>([])
  const [loading, setLoading] = useState(true)
  const [selectedPhotoIdx, setSelectedPhotoIdx] = useState(0)

  const [startDate, setStartDate] = useState('')
  const [endDate, setEndDate] = useState('')
  const [quote, setQuote] = useState<BookingQuoteResponse | null>(null)
  const [quoteError, setQuoteError] = useState<string | null>(null)
  const [creatingBooking, setCreatingBooking] = useState(false)

  const [quickTaxCode, setQuickTaxCode] = useState(user?.taxCodeOrVat ?? '')
  const [enablingCreator, setEnablingCreator] = useState(false)

  useEffect(() => {
    if (!id) return
    const spaceId = Number(id)
    Promise.all([
      spacesApi.getSpaceById(spaceId),
      reviewsApi.getSpaceReviews(spaceId).catch(() => [] as ReviewResponse[]),
    ])
      .then(([sp, revs]) => {
        setSpace(sp)
        setReviews(revs)
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  const isCreator = hasRole('CREATOR')
  const isOwnSpace = Boolean(user && space && space.landlordId === user.id)
  const canFetchQuote = Boolean(space && startDate && endDate && isCreator && !isOwnSpace)

  useEffect(() => {
    if (!canFetchQuote || !space) return
    let active = true
    bookingsApi
      .getQuote({ spaceId: space.id, startDate, endDate })
      .then((res) => {
        if (!active) return
        setQuote(res)
        setQuoteError(res.available ? null : 'Date non disponibili per questo locale.')
      })
      .catch((err) => {
        if (!active) return
        setQuote(null)
        setQuoteError(extractApiError(err))
      })
    return () => {
      active = false
    }
  }, [canFetchQuote, space, startDate, endDate])

  const activeQuote = canFetchQuote ? quote : null
  const activeQuoteError = canFetchQuote ? quoteError : null

  const handleEnableCreatorInline = async () => {
    const cf = quickTaxCode.trim() || user?.taxCodeOrVat?.trim() || ''
    if (!cf) {
      showToast('Inserisci il tuo Codice Fiscale o Partita IVA per abilitare gli affitti.', 'warning')
      return
    }
    setEnablingCreator(true)
    try {
      await enableRole({ role: 'CREATOR', taxCodeOrVat: cf })
      showToast('Profilo Creatore attivato! Ora puoi selezionare le date e affittare.', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setEnablingCreator(false)
    }
  }

  const handleStartBooking = async () => {
    if (!space || !startDate || !endDate) return
    setCreatingBooking(true)
    try {
      const booking = await bookingsApi.createBooking({
        spaceId: space.id,
        startDate,
        endDate,
      })
      showToast('Prenotazione avviata! Completa firma contratto e pagamento.', 'success')
      navigate(`/creator/bookings/${booking.id}/checkout`)
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setCreatingBooking(false)
    }
  }

  const photos = space?.media?.filter((m) => m.mediaType === 'PHOTO') ?? []
  const activePhoto = photos[selectedPhotoIdx] ?? photos[0]
  const docs = space?.media?.filter((m) => m.mediaType === 'FLOORPLAN_DOC') ?? []

  return (
    <>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : !space ? (
        <div className="tv-card p-4 text-center">Locale non trovato.</div>
      ) : (
        <div className="row g-4">
          <div className="col-lg-7">
            <div className="tv-card overflow-hidden mb-4">
              <div
                className="bg-light d-flex align-items-center justify-content-center"
                style={{ height: 340 }}
              >
                {activePhoto ? (
                  <img
                    src={activePhoto.fileUrl}
                    alt={space.title}
                    className="w-100 h-100 object-fit-cover"
                  />
                ) : (
                  <i className="bi bi-building display-1 text-secondary" />
                )}
              </div>

              {photos.length > 1 && (
                <div className="d-flex gap-2 p-3 overflow-auto bg-light">
                  {photos.map((p, idx) => (
                    <img
                      key={p.id}
                      src={p.fileUrl}
                      alt={`Foto ${idx + 1}`}
                      onClick={() => setSelectedPhotoIdx(idx)}
                      className={`rounded-3 object-fit-cover border border-2 ${
                        idx === selectedPhotoIdx ? 'border-primary' : 'border-transparent opacity-75'
                      }`}
                      style={{ width: 84, height: 64, cursor: 'pointer' }}
                    />
                  ))}
                </div>
              )}

              <div className="p-4">
                <div className="d-flex flex-wrap align-items-center gap-2 mb-2">
                  <span className="badge bg-light text-dark border">{space.areaSqm} mq</span>
                  <span className="badge bg-light text-dark border">Categoria {space.category}</span>
                  <SpaceStatusBadge status={space.status} />
                </div>

                <h1 className="h2 fw-bold mb-1">{space.title}</h1>
                <p className="text-secondary mb-3">
                  <i className="bi bi-geo-alt me-1" /> {space.address}
                  {space.neighborhood ? ` (${space.neighborhood})` : ''}
                </p>

                <div className="mb-3">
                  <StarRating rating={space.averageRating} count={reviews.length} />
                </div>

                <p className="mb-3" style={{ whiteSpace: 'pre-line' }}>
                  {space.description}
                </p>

                {docs.length > 0 && (
                  <div className="pt-3 border-top">
                    <h3 className="h6 fw-bold">Planimetrie e Documentazione Tecnica</h3>
                    <div className="d-flex flex-wrap gap-2">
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
                  </div>
                )}
              </div>
            </div>

            <div className="tv-card p-4">
              <h2 className="h5 fw-bold mb-3">Recensioni sul locale ({reviews.length})</h2>
              {reviews.length === 0 ? (
                <p className="text-secondary small mb-0">
                  Ancora nessuna recensione pubblicata per questo spazio.
                </p>
              ) : (
                <div className="d-flex flex-column gap-3">
                  {reviews.map((rev) => (
                    <div key={rev.id} className="border-bottom pb-3">
                      <div className="d-flex justify-content-between align-items-center mb-1">
                        <span className="fw-semibold">{rev.authorName}</span>
                        <StarRating rating={rev.rating} />
                      </div>
                      {rev.comment && <p className="text-secondary small mb-0">{rev.comment}</p>}
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="col-lg-5">
            <div className="tv-card p-4 sticky-top" style={{ top: 82 }}>
              <div className="d-flex justify-content-between align-items-baseline mb-3">
                <div>
                  <span className="fs-3 fw-bold text-primary">&euro;{space.dailyPrice.toFixed(2)}</span>
                  <span className="text-secondary"> / giorno</span>
                </div>
                <span className="small text-secondary">Affitto flash 1–30 gg</span>
              </div>

              {isOwnSpace ? (
                <div className="alert alert-secondary small mb-0">
                  Questo locale appartiene al tuo profilo Proprietario. Puoi gestirlo dalla{' '}
                  <Link to="/landlord/spaces" className="alert-link">
                    lista dei tuoi immobili
                  </Link>
                  .
                </div>
              ) : isCreator ? (
                <>
                  <div className="row g-2 mb-3">
                    <div className="col-6">
                      <label className="form-label small fw-medium">Data inizio</label>
                      <input
                        type="date"
                        className="form-control"
                        value={startDate}
                        onChange={(e) => setStartDate(e.target.value)}
                      />
                    </div>
                    <div className="col-6">
                      <label className="form-label small fw-medium">Data fine</label>
                      <input
                        type="date"
                        className="form-control"
                        value={endDate}
                        onChange={(e) => setEndDate(e.target.value)}
                      />
                    </div>
                  </div>

                  {activeQuoteError && (
                    <div className="alert alert-warning small py-2">{activeQuoteError}</div>
                  )}

                  {activeQuote && activeQuote.available && (
                    <div className="bg-light rounded-3 p-3 mb-3">
                      <h3 className="h6 fw-bold mb-2">Riepilogo Costi</h3>
                      <div className="d-flex justify-content-between small mb-1">
                        <span>Affitto ({activeQuote.totalDays} giorni):</span>
                        <span>&euro;{activeQuote.baseAmount.toFixed(2)}</span>
                      </div>
                      <div className="d-flex justify-content-between small mb-2">
                        <span>Commissione piattaforma (10%):</span>
                        <span>&euro;{activeQuote.creatorFee.toFixed(2)}</span>
                      </div>
                      <div className="d-flex justify-content-between fw-bold border-top pt-2">
                        <span>Totale:</span>
                        <span className="text-primary">
                          &euro;{activeQuote.totalChargedAmount.toFixed(2)}
                        </span>
                      </div>
                    </div>
                  )}

                  <button
                    type="button"
                    className="btn btn-primary w-100 py-2 fw-semibold"
                    disabled={!activeQuote?.available || creatingBooking}
                    onClick={handleStartBooking}
                  >
                    {creatingBooking
                      ? 'Creazione bozza contratto...'
                      : 'Procedi a Contratto e Pagamento'}
                  </button>
                </>
              ) : isAuthenticated ? (
                <div className="bg-light rounded-3 p-3">
                  <h3 className="h6 fw-bold mb-1">Vuoi affittare questo spazio?</h3>
                  <p className="text-secondary small mb-3">
                    Estendi subito il tuo account al profilo <strong>Creatore</strong> inserendo il
                    tuo Codice Fiscale o Partita IVA (non serve creare un nuovo account).
                  </p>
                  <div className="mb-2">
                    <input
                      type="text"
                      className="form-control form-control-sm"
                      placeholder="Codice Fiscale o P.IVA *"
                      value={quickTaxCode}
                      onChange={(e) => setQuickTaxCode(e.target.value)}
                    />
                  </div>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm w-100 fw-semibold"
                    disabled={enablingCreator}
                    onClick={handleEnableCreatorInline}
                  >
                    {enablingCreator
                      ? 'Attivazione in corso...'
                      : 'Attiva profilo Creatore e prenota'}
                  </button>
                </div>
              ) : (
                <div className="d-grid gap-2">
                  <p className="text-secondary small mb-2">
                    Accedi o registrati per affittare questo spazio temporaneo in pochi click.
                  </p>
                  <Link to="/login" className="btn btn-primary">
                    Accedi per prenotare
                  </Link>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </>
  )
}