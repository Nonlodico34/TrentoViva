import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { eventsApi } from '../../api/events.api'
import type { EventResponse } from '../../api/types'
import { StandardLayout } from '../../components/layout/StandardLayout'

export function SavedEventsPage() {
  const [recommended, setRecommended] = useState<EventResponse[]>([])
  const [activeEvents, setActiveEvents] = useState<EventResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      eventsApi.getRecommendedEvents().catch(() => [] as EventResponse[]),
      eventsApi.listActiveEvents().catch(() => [] as EventResponse[]),
    ])
      .then(([rec, all]) => {
        setRecommended(rec)
        setActiveEvents(all)
      })
      .finally(() => setLoading(false))
  }, [])

  return (
    <StandardLayout>
      <div className="mb-4">
        <h1 className="h3 fw-bold mb-1">Consigliati per Te & Esplorazione</h1>
        <p className="text-secondary mb-0">
          Suggerimenti personalizzati in base alle categorie e ai quartieri che hai salvato
        </p>
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : (
        <>
          <h2 className="h5 fw-bold mb-3">Suggeriti per i tuoi interessi</h2>
          <div className="row g-4 mb-5">
            {recommended.length === 0 ? (
              <div className="col-12">
                <div className="tv-card p-4 text-secondary">
                  Salva alcuni eventi dalla mappa per ricevere suggerimenti mirati su Trento!
                </div>
              </div>
            ) : (
              recommended.map((ev) => (
                <div className="col-md-6 col-lg-4" key={ev.id}>
                  <div className="tv-card p-3 h-100 d-flex flex-column">
                    <span className="badge bg-primary-subtle text-primary align-self-start mb-2">
                      {ev.category.replace('_', ' ')}
                    </span>
                    <h3 className="h5 fw-bold mb-1">{ev.title}</h3>
                    <p className="text-secondary small mb-3">{ev.address}</p>
                    <Link to={`/events/${ev.id}`} className="btn btn-primary btn-sm mt-auto">
                      Apri scheda
                    </Link>
                  </div>
                </div>
              ))
            )}
          </div>

          <h2 className="h5 fw-bold mb-3">Tutti i Pop-up Store attivi in città</h2>
          <div className="row g-4">
            {activeEvents.map((ev) => (
              <div className="col-md-6 col-lg-4" key={ev.id}>
                <div className="tv-card p-3 h-100 d-flex flex-column">
                  <h3 className="h6 fw-bold mb-1">{ev.title}</h3>
                  <p className="text-secondary small mb-2">{ev.address}</p>
                  <Link to={`/events/${ev.id}`} className="btn btn-outline-primary btn-sm mt-auto">
                    Dettagli
                  </Link>
                </div>
              </div>
            ))}
          </div>
        </>
      )}
    </StandardLayout>
  )
}