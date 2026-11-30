import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { eventsApi } from '../../api/events.api'
import type { EventResponse } from '../../api/types'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useAuth, useToast } from '../../context/context-defs'

export function EventDetailPage() {
  const { id } = useParams<{ id: string }>()
  const { isAuthenticated } = useAuth()
  const { showToast } = useToast()

  const [event, setEvent] = useState<EventResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [saved, setSaved] = useState(false)

  useEffect(() => {
    if (!id) return
    eventsApi
      .getEventById(Number(id))
      .then(setEvent)
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  const handleToggleFavorite = async () => {
    if (!event) return
    try {
      if (saved) {
        await eventsApi.removeFavorite(event.id)
        setSaved(false)
        showToast('Rimosso dai preferiti.', 'info')
      } else {
        await eventsApi.addFavorite(event.id)
        setSaved(true)
        showToast('Evento salvato nei preferiti!', 'success')
      }
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    }
  }

  return (
    <StandardLayout>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : !event ? (
        <div className="tv-card p-4 text-center">Evento non trovato.</div>
      ) : (
        <div className="row g-4">
          <div className="col-lg-8">
            <div className="tv-card overflow-hidden mb-4">
              {event.coverImageUrl && (
                <img
                  src={event.coverImageUrl}
                  alt={event.title}
                  className="w-100 object-fit-cover"
                  style={{ maxHeight: 380 }}
                />
              )}
              <div className="p-4">
                <span className="badge bg-primary mb-2">{event.category.replace('_', ' ')}</span>
                <h1 className="h2 fw-bold mb-2">{event.title}</h1>
                <p className="text-secondary mb-3">
                  <i className="bi bi-geo-alt me-1" /> {event.address} &bull;{' '}
                  <i className="bi bi-clock ms-2 me-1" /> {event.openingHours}
                </p>
                <p className="mb-0" style={{ whiteSpace: 'pre-line' }}>
                  {event.description}
                </p>
              </div>
            </div>
          </div>

          <div className="col-lg-4">
            <div className="tv-card p-4">
              <h2 className="h5 fw-bold mb-3">Partecipa all&apos;iniziativa</h2>
              <p className="text-secondary small">
                Attivo dal <strong>{event.startDate}</strong> al <strong>{event.endDate}</strong>
              </p>

              <div className="d-grid gap-2 mt-4">
                {isAuthenticated ? (
                  <button
                    type="button"
                    className={`btn ${saved ? 'btn-primary' : 'btn-outline-primary'}`}
                    onClick={handleToggleFavorite}
                  >
                    <i className={`bi ${saved ? 'bi-heart-fill' : 'bi-heart'} me-2`} />
                    {saved ? 'Salvato nei preferiti' : 'Salva nei preferiti'}
                  </button>
                ) : (
                  <Link to="/login" className="btn btn-primary">
                    Accedi per salvare nei preferiti
                  </Link>
                )}

                <Link to={`/spaces/${event.spaceId}`} className="btn btn-light btn-sm mt-2">
                  Vedi scheda del locale ospitante
                </Link>
              </div>
            </div>
          </div>
        </div>
      )}
    </StandardLayout>
  )
}