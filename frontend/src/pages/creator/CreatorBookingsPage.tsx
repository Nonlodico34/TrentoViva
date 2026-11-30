import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { bookingsApi } from '../../api/bookings.api'
import { extractApiError } from '../../api/client'
import { spacesApi } from '../../api/spaces.api'
import type { BookingResponse, SpaceResponse } from '../../api/types'
import { ConfirmModal } from '../../components/common/ConfirmModal'
import { BookingStatusBadge } from '../../components/common/StatusBadge'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useToast } from '../../context/context-defs'

export function CreatorBookingsPage() {
  const { showToast } = useToast()

  const [bookings, setBookings] = useState<BookingResponse[]>([])
  const [spacesMap, setSpacesMap] = useState<Record<number, SpaceResponse>>({})
  const [loading, setLoading] = useState(true)
  const [reloadTick, setReloadTick] = useState(0)

  const [cancelTarget, setCancelTarget] = useState<BookingResponse | null>(null)
  const [cancelling, setCancelling] = useState(false)

  useEffect(() => {
    let active = true
    Promise.all([
      bookingsApi.getMyBookings('CREATOR'),
      spacesApi.listPublicSpaces().catch(() => [] as SpaceResponse[]),
    ])
      .then(([bkList, spList]) => {
        if (!active) return
        setBookings(bkList)
        const map: Record<number, SpaceResponse> = {}
        spList.forEach((s) => {
          map[s.id] = s
        })
        setSpacesMap(map)
      })
      .catch((err) => {
        if (active) showToast(extractApiError(err), 'danger')
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [reloadTick, showToast])

  const handleDownloadPdf = async (bookingId: number) => {
    try {
      const blob = await bookingsApi.downloadDocumentsPdf(bookingId)
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = `TrentoViva-Contratto-${bookingId}.pdf`
      a.click()
      URL.revokeObjectURL(url)
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    }
  }

  const handleConfirmCancel = async () => {
    if (!cancelTarget) return
    setCancelling(true)
    try {
      await bookingsApi.cancelBooking(cancelTarget.id, 'Annullamento richiesto dal Creatore')
      showToast('Prenotazione annullata correttamente.', 'info')
      setLoading(true)
      setReloadTick((prev) => prev + 1)
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setCancelling(false)
      setCancelTarget(null)
    }
  }

  return (
    <StandardLayout>
      <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-1">Le mie Prenotazioni Flash</h1>
          <p className="text-secondary mb-0">
            Gestisci i tuoi contratti temporanei, pubblica i pop-up store e scarica le ricevute
          </p>
        </div>
        <Link to="/explore" className="btn btn-primary btn-sm">
          <i className="bi bi-search me-1" /> Cerca nuovi spazi
        </Link>
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : bookings.length === 0 ? (
        <div className="tv-card p-5 text-center">
          <p className="text-secondary mb-3">Non hai ancora effettuato alcuna prenotazione.</p>
          <Link to="/" className="btn btn-primary">
            Esplora la mappa di Trento
          </Link>
        </div>
      ) : (
        <div className="d-flex flex-column gap-3">
          {bookings.map((bk) => {
            const space = spacesMap[bk.spaceId]
            const isPending = bk.status === 'PENDING_PAYMENT' || bk.status === 'CONTRACT_ACCEPTED'
            const isPaid = bk.status === 'PAID'
            const isCompleted = bk.status === 'COMPLETED'

            return (
              <div className="tv-card p-4" key={bk.id}>
                <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-3">
                  <div>
                    <div className="d-flex align-items-center gap-2 mb-1">
                      <span className="fw-bold text-secondary small">Prenotazione #{bk.id}</span>
                      <BookingStatusBadge status={bk.status} />
                    </div>
                    <h2 className="h5 fw-bold mb-1">
                      {space ? space.title : `Locale commerciale #${bk.spaceId}`}
                    </h2>
                    <p className="text-secondary small mb-0">
                      Dal <strong>{bk.startDate}</strong> al <strong>{bk.endDate}</strong> (
                      {bk.totalDays} giorni)
                    </p>
                  </div>

                  <div className="text-end">
                    <div className="fs-5 fw-bold text-primary">
                      &euro;{bk.totalChargedAmount.toFixed(2)}
                    </div>
                    <div className="text-secondary small">IVA &amp; fee incluse</div>
                  </div>
                </div>

                <div className="pt-3 border-top d-flex flex-wrap gap-2">
                  {isPending && (
                    <Link
                      to={`/creator/bookings/${bk.id}/checkout`}
                      className="btn btn-primary btn-sm"
                    >
                      <i className="bi bi-credit-card me-1" /> Completa Firma e Pagamento
                    </Link>
                  )}

                  {isPaid && (
                    <Link
                      to={`/creator/bookings/${bk.id}/event`}
                      className="btn btn-primary btn-sm"
                    >
                      <i className="bi bi-megaphone me-1" /> Pubblica / Gestisci Pop-up Store
                    </Link>
                  )}

                  {(isPaid || isCompleted) && (
                    <button
                      type="button"
                      className="btn btn-outline-primary btn-sm"
                      onClick={() => handleDownloadPdf(bk.id)}
                    >
                      <i className="bi bi-file-earmark-pdf me-1" /> Contratto &amp; Ricevuta PDF
                    </button>
                  )}

                  {bk.canReview && (
                    <Link
                      to={`/creator/bookings/${bk.id}/review`}
                      className="btn btn-outline-success btn-sm"
                    >
                      <i className="bi bi-star me-1" /> Lascia Recensione
                    </Link>
                  )}

                  {(isPending || isPaid) && (
                    <button
                      type="button"
                      className="btn btn-outline-danger btn-sm ms-auto"
                      onClick={() => setCancelTarget(bk)}
                    >
                      Annulla prenotazione
                    </button>
                  )}
                </div>
              </div>
            )
          })}
        </div>
      )}

      <ConfirmModal
        show={Boolean(cancelTarget)}
        title="Annulla prenotazione"
        message={
          cancelTarget?.status === 'PAID'
            ? 'Le prenotazioni pagate sono rimborsabili solo se annullate almeno 48 ore prima della data di inizio. Vuoi procedere?'
            : 'Vuoi annullare questa bozza di prenotazione e liberare le date sul calendario?'
        }
        confirmLabel="Conferma annullamento"
        confirmVariant="danger"
        loading={cancelling}
        onConfirm={handleConfirmCancel}
        onCancel={() => setCancelTarget(null)}
      />
    </StandardLayout>
  )
}