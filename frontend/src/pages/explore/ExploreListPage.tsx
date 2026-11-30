import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { eventsApi } from '../../api/events.api'
import { spacesApi } from '../../api/spaces.api'
import type { EventResponse, SpaceCategory, SpaceResponse } from '../../api/types'
import { StarRating } from '../../components/common/StarRating'
import { StandardLayout } from '../../components/layout/StandardLayout'

export function ExploreListPage() {
  const [tab, setTab] = useState<'SPACES' | 'EVENTS'>('SPACES')
  const [spaces, setSpaces] = useState<SpaceResponse[]>([])
  const [events, setEvents] = useState<EventResponse[]>([])
  const [loading, setLoading] = useState(true)

  const [minArea, setMinArea] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [category, setCategory] = useState<SpaceCategory | ''>('')
  const [filterTick, setFilterTick] = useState(0)

  useEffect(() => {
    let active = true
    Promise.all([
      spacesApi
        .listPublicSpaces({
          minArea: minArea ? Number(minArea) : undefined,
          maxPrice: maxPrice ? Number(maxPrice) : undefined,
          category: category || undefined,
        })
        .catch(() => [] as SpaceResponse[]),
      eventsApi.listActiveEvents().catch(() => [] as EventResponse[]),
    ])
      .then(([spList, evList]) => {
        if (!active) return
        setSpaces(spList)
        setEvents(evList)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filterTick])

  const handleApplyFilters = () => {
    setLoading(true)
    setFilterTick((prev) => prev + 1)
  }

  return (
    <StandardLayout>
      <div className="d-flex justify-content-between align-items-center flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 fw-bold mb-1">Esplora Trento Viva</h1>
          <p className="text-secondary mb-0">
            Scopri i locali sfitti disponibili per affitti flash e i pop-up store attivi
          </p>
        </div>
        <div className="btn-group">
          <button
            type="button"
            className={`btn ${tab === 'SPACES' ? 'btn-primary' : 'btn-outline-primary'}`}
            onClick={() => setTab('SPACES')}
          >
            Locali Sfitti ({spaces.length})
          </button>
          <button
            type="button"
            className={`btn ${tab === 'EVENTS' ? 'btn-primary' : 'btn-outline-primary'}`}
            onClick={() => setTab('EVENTS')}
          >
            Pop-up & Eventi ({events.length})
          </button>
        </div>
      </div>

      {tab === 'SPACES' && (
        <div className="tv-card p-3 mb-4">
          <div className="row g-2 align-items-end">
            <div className="col-md-3">
              <label className="form-label small fw-medium">Metratura minima (mq)</label>
              <input
                type="number"
                className="form-control form-control-sm"
                placeholder="Es. 30"
                value={minArea}
                onChange={(e) => setMinArea(e.target.value)}
              />
            </div>
            <div className="col-md-3">
              <label className="form-label small fw-medium">Prezzo max / giorno (&euro;)</label>
              <input
                type="number"
                className="form-control form-control-sm"
                placeholder="Es. 120"
                value={maxPrice}
                onChange={(e) => setMaxPrice(e.target.value)}
              />
            </div>
            <div className="col-md-3">
              <label className="form-label small fw-medium">Categoria catastale</label>
              <select
                className="form-select form-select-sm"
                value={category}
                onChange={(e) => setCategory(e.target.value as SpaceCategory | '')}
              >
                <option value="">Tutte</option>
                <option value="C1">C1 — Negozi e botteghe</option>
                <option value="C2">C2 — Magazzini e depositi</option>
                <option value="C3">C3 — Laboratori artigianali</option>
                <option value="A10">A10 — Uffici e studi</option>
              </select>
            </div>
            <div className="col-md-3">
              <button
                type="button"
                className="btn btn-primary btn-sm w-100"
                onClick={handleApplyFilters}
              >
                <i className="bi bi-funnel me-1" /> Applica filtri
              </button>
            </div>
          </div>
        </div>
      )}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : tab === 'SPACES' ? (
        <div className="row g-4">
          {spaces.length === 0 ? (
            <div className="col-12">
              <div className="tv-card p-5 text-center text-secondary">
                Nessun locale sfitto disponibile con i criteri selezionati.
              </div>
            </div>
          ) : (
            spaces.map((sp) => {
              const photo = sp.media?.find((m) => m.mediaType === 'PHOTO')?.fileUrl
              return (
                <div className="col-md-6 col-lg-4" key={sp.id}>
                  <div className="tv-card h-100 d-flex flex-column overflow-hidden">
                    <div
                      className="bg-light d-flex align-items-center justify-content-center"
                      style={{ height: 190 }}
                    >
                      {photo ? (
                        <img src={photo} alt={sp.title} className="w-100 h-100 object-fit-cover" />
                      ) : (
                        <i className="bi bi-building fs-1 text-secondary" />
                      )}
                    </div>
                    <div className="p-3 d-flex flex-column flex-grow-1">
                      <div className="d-flex justify-content-between align-items-center mb-1">
                        <span className="badge bg-success-subtle text-success">
                          {sp.areaSqm} mq &bull; {sp.category}
                        </span>
                        <StarRating rating={sp.averageRating} />
                      </div>
                      <h2 className="h5 fw-bold mb-1">{sp.title}</h2>
                      <p className="text-secondary small mb-3">{sp.address}</p>
                      <div className="mt-auto d-flex justify-content-between align-items-center pt-2 border-top">
                        <div>
                          <span className="fw-bold fs-5 text-primary">
                            &euro;{sp.dailyPrice.toFixed(2)}
                          </span>
                          <span className="text-secondary small"> / giorno</span>
                        </div>
                        <Link to={`/spaces/${sp.id}`} className="btn btn-primary btn-sm">
                          Vedi scheda
                        </Link>
                      </div>
                    </div>
                  </div>
                </div>
              )
            })
          )}
        </div>
      ) : (
        <div className="row g-4">
          {events.length === 0 ? (
            <div className="col-12">
              <div className="tv-card p-5 text-center text-secondary">
                Nessun pop-up store o evento attivo al momento.
              </div>
            </div>
          ) : (
            events.map((ev) => (
              <div className="col-md-6 col-lg-4" key={ev.id}>
                <div className="tv-card h-100 d-flex flex-column overflow-hidden">
                  <div
                    className="bg-light d-flex align-items-center justify-content-center"
                    style={{ height: 190 }}
                  >
                    {ev.coverImageUrl ? (
                      <img
                        src={ev.coverImageUrl}
                        alt={ev.title}
                        className="w-100 h-100 object-fit-cover"
                      />
                    ) : (
                      <i className="bi bi-shop-window fs-1 text-primary" />
                    )}
                  </div>
                  <div className="p-3 d-flex flex-column flex-grow-1">
                    <span className="badge bg-primary-subtle text-primary align-self-start mb-2">
                      {ev.category.replace('_', ' ')}
                    </span>
                    <h2 className="h5 fw-bold mb-1">{ev.title}</h2>
                    <p className="text-secondary small mb-2">{ev.address}</p>
                    <p className="small text-secondary mb-3">
                      <i className="bi bi-clock me-1" /> {ev.openingHours}
                    </p>
                    <Link to={`/events/${ev.id}`} className="btn btn-primary btn-sm mt-auto">
                      Dettagli evento
                    </Link>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </StandardLayout>
  )
}