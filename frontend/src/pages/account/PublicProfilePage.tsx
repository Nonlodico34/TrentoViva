import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { authApi } from '../../api/auth.api'
import { extractApiError } from '../../api/client'
import { reviewsApi } from '../../api/reviews.api'
import type { PublicUserProfile, ReviewResponse } from '../../api/types'
import { StarRating } from '../../components/common/StarRating'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useToast } from '../../context/context-defs'

export function PublicProfilePage() {
  const { id } = useParams<{ id: string }>()
  const { showToast } = useToast()

  const [profile, setProfile] = useState<PublicUserProfile | null>(null)
  const [reviews, setReviews] = useState<ReviewResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    if (!id) return
    const userId = Number(id)
    Promise.all([
      authApi.getPublicProfile(userId),
      reviewsApi.getUserReceivedReviews(userId).catch(() => [] as ReviewResponse[]),
    ])
      .then(([prof, revs]) => {
        setProfile(prof)
        setReviews(revs)
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  return (
    <StandardLayout>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : !profile ? (
        <div className="tv-card p-4 text-center">Profilo utente non trovato.</div>
      ) : (
        <div className="row justify-content-center">
          <div className="col-lg-8">
            <div className="tv-card p-4 mb-4">
              <div className="d-flex align-items-center gap-3 mb-3">
                <div
                  className="rounded-circle bg-primary-subtle text-primary d-flex align-items-center justify-content-center fw-bold fs-3"
                  style={{ width: 64, height: 64 }}
                >
                  {profile.fullName.charAt(0).toUpperCase()}
                </div>
                <div>
                  <h1 className="h4 fw-bold mb-1">{profile.fullName}</h1>
                  <StarRating rating={profile.averageRating} count={profile.reviewsCount} />
                </div>
              </div>
              {profile.bio && <p className="text-secondary mb-0">{profile.bio}</p>}
            </div>

            <div className="tv-card p-4">
              <h2 className="h5 fw-bold mb-3">Recensioni ricevute ({reviews.length})</h2>
              {reviews.length === 0 ? (
                <p className="text-secondary small mb-0">Nessuna recensione pubblica disponibile.</p>
              ) : (
                <div className="d-flex flex-column gap-3">
                  {reviews.map((rev) => (
                    <div key={rev.id} className="border-bottom pb-3">
                      <div className="d-flex justify-content-between align-items-center mb-1">
                        <div>
                          <span className="fw-semibold">{rev.authorName}</span>{' '}
                          <span className="badge bg-light text-secondary border ms-1">
                            {rev.authorRole}
                          </span>
                        </div>
                        <StarRating rating={rev.rating} />
                      </div>
                      <div className="text-secondary small mb-1">{rev.spaceTitle}</div>
                      {rev.comment && <p className="small mb-0">{rev.comment}</p>}
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </StandardLayout>
  )
}