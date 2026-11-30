import { useEffect, useState } from 'react'
import { bookingsApi } from '../../api/bookings.api'
import { extractApiError } from '../../api/client'
import { reviewsApi } from '../../api/reviews.api'
import type { BookingResponse } from '../../api/types'
import { BookingStatusBadge } from '../../components/common/StatusBadge'
import { SidebarLayout } from '../../components/layout/SidebarLayout'
import { useToast } from '../../context/context-defs'
import { LANDLORD_NAV_ITEMS } from './landlord-nav'

export function LandlordBookingsPage() {
  const { showToast } = useToast()
  const [bookings, setBookings] = useState<BookingResponse[]>([])
  const [loading, setLoading] = useState(true)

  // Inline review modal state for Landlord -> Creator
  const [reviewBookingId, setReviewBookingId] = useState<number | null>(null)
  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  const [sendingReview, setSendingReview] = useState(false)

  useEffect(() => {
    bookingsApi
      .getMyBookings()
      .then(setBookings)
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [showToast])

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

  const handleSubmitReview = async () => {
    if (!reviewBookingId) return
    setSendingReview(true)
    try {
      await reviewsApi.submitBookingReview(reviewBookingId, {
        rating,
        comment: comment.trim() || undefined,
        isPublic: true,
      })
      setBookings((prev) =>
        prev.map((b) => (b.id === reviewBookingId ? { ...b, canReview: false } : b)),
      )
      setReviewBookingId(null)
      setComment('')
      showToast('Recensione al Creatore pubblicata!', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSendingReview(false)
    }
  }

  return (
    <SidebarLayout title="Prenotazioni Ricevute" navItems={LANDLORD_NAV_ITEMS}>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : bookings.length === 0 ? (
        <div className="tv-card p-5 text-center text-secondary">
          Nessuna prenotazione ricevuta sui tuoi locali.
        </div>
      ) : (
        <div className="d-flex flex-column gap-3">
          {bookings.map((bk) => (
            <div className="tv-card p-4" key={bk.id}>
              <div className="d-flex justify-content-between align-items-start flex-wrap gap-2 mb-3">
                <div>
                  <div className="d-flex align-items-center gap-2 mb-1">
                    <span className="fw-bold">Prenotazione #{bk.id}</span>
                    <BookingStatusBadge status={bk.status} />
                  </div>
                  <div className="text-secondary small">
                    Locale #{bk.spaceId} &bull; Dal <strong>{bk.startDate}</strong> al{' '}
                    <strong>{bk.endDate}</strong> ({bk.totalDays} giorni)
                  </div>
                </div>
                <div className="text-end">
                  <div className="fw-bold fs-5 text-success">
                    +&euro;{bk.landlordNetPayout.toFixed(2)}
                  </div>
                  <div className="text-secondary small">Compenso netto (-5% fee)</div>
                </div>
              </div>

              <div className="pt-3 border-top d-flex flex-wrap gap-2">
                {(bk.status === 'PAID' || bk.status === 'COMPLETED') && (
                  <button
                    type="button"
                    className="btn btn-outline-primary btn-sm"
                    onClick={() => handleDownloadPdf(bk.id)}
                  >
                    <i className="bi bi-file-earmark-pdf me-1" /> Scarica Contratto PDF
                  </button>
                )}

                {bk.canReview && (
                  <button
                    type="button"
                    className="btn btn-outline-success btn-sm"
                    onClick={() => {
                      setReviewBookingId(bk.id)
                      setRating(5)
                    }}
                  >
                    <i className="bi bi-star me-1" /> Valuta Creatore
                  </button>
                )}
              </div>

              {reviewBookingId === bk.id && (
                <div className="mt-3 p-3 bg-light rounded-3">
                  <div className="fw-semibold small mb-2">
                    Valuta il Creatore per la prenotazione #{bk.id}
                  </div>
                  <div className="d-flex gap-1 mb-2">
                    {[1, 2, 3, 4, 5].map((s) => (
                      <button
                        key={s}
                        type="button"
                        className={`btn btn-sm ${rating >= s ? 'btn-primary' : 'btn-outline-secondary'}`}
                        onClick={() => setRating(s)}
                      >
                        {s} <i className="bi bi-star-fill" />
                      </button>
                    ))}
                  </div>
                  <textarea
                    className="form-control form-control-sm mb-2"
                    rows={2}
                    placeholder="Commento sulla gestione del locale..."
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                  />
                  <div className="d-flex gap-2">
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      disabled={sendingReview}
                      onClick={handleSubmitReview}
                    >
                      Invia recensione
                    </button>
                    <button
                      type="button"
                      className="btn btn-outline-secondary btn-sm"
                      onClick={() => setReviewBookingId(null)}
                    >
                      Annulla
                    </button>
                  </div>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </SidebarLayout>
  )
}