import { useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { reviewsApi } from '../../api/reviews.api'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useAuth, useToast } from '../../context/context-defs'

export function LeaveReviewPage() {
  const { id } = useParams<{ id: string }>()
  const bookingId = Number(id)
  const { user } = useAuth()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [rating, setRating] = useState(5)
  const [comment, setComment] = useState('')
  const [isPublic, setIsPublic] = useState(true)
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      await reviewsApi.submitBookingReview(bookingId, {
        rating,
        comment: comment.trim() || undefined,
        isPublic,
      })
      showToast('Recensione inviata! Grazie per il tuo contributo alla community.', 'success')
      navigate(user?.role === 'LANDLORD' ? '/landlord/bookings' : '/creator/bookings')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <StandardLayout>
      <div className="row justify-content-center">
        <div className="col-lg-6">
          <div className="tv-card p-4 p-md-5">
            <h1 className="h4 fw-bold mb-1">Rilascia Recensione</h1>
            <p className="text-secondary small mb-4">
              Prenotazione #{bookingId} &bull; La tua valutazione aiuta a rafforzare la fiducia su
              Trento Viva
            </p>

            <form onSubmit={handleSubmit}>
              <div className="mb-3">
                <label className="form-label fw-medium d-block">Punteggio complessivo *</label>
                <div className="d-flex gap-2">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      key={star}
                      type="button"
                      className={`btn btn-sm ${
                        rating >= star ? 'btn-primary' : 'btn-outline-secondary'
                      }`}
                      onClick={() => setRating(star)}
                    >
                      <i className="bi bi-star-fill me-1" /> {star}
                    </button>
                  ))}
                </div>
              </div>

              <div className="mb-3">
                <label className="form-label fw-medium">Commento sull&apos;esperienza</label>
                <textarea
                  className="form-control"
                  rows={4}
                  placeholder="Descrivi come ti sei trovato con lo spazio e la controparte..."
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                />
              </div>

              <div className="form-check mb-4">
                <input
                  id="reviewPublicCheck"
                  type="checkbox"
                  className="form-check-input"
                  checked={isPublic}
                  onChange={(e) => setIsPublic(e.target.checked)}
                />
                <label htmlFor="reviewPublicCheck" className="form-check-label small">
                  Rendi visibile questa recensione sul profilo pubblico
                </label>
              </div>

              <button type="submit" className="btn btn-primary w-100 py-2 fw-semibold" disabled={submitting}>
                {submitting ? 'Invio recensione...' : 'Pubblica recensione'}
              </button>
            </form>
          </div>
        </div>
      </div>
    </StandardLayout>
  )
}