import { useEffect, useMemo, useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { eventsApi } from '../../api/events.api'
import { spacesApi } from '../../api/spaces.api'
import type { EventResponse, SpaceResponse } from '../../api/types'
import { LogoTrentoViva } from '../../components/common/LogoTrentoViva'
import { MapPreviewCard } from '../../components/map/MapPreviewCard'
import { TrentoMap, type MapPinItem } from '../../components/map/TrentoMap'
import { useAuth } from '../../context/context-defs'

type QuickFilter = 'ALL' | 'POPUP_SHOP' | 'EVENTS' | 'SPACES'

export function ExploreMapPage() {
  const { user, isAuthenticated } = useAuth()

  const [events, setEvents] = useState<EventResponse[]>([])
  const [spaces, setSpaces] = useState<SpaceResponse[]>([])
  const [loading, setLoading] = useState(true)

  const [query, setQuery] = useState('')
  const [filter, setFilter] = useState<QuickFilter>('ALL')
  const [onlyToday, setOnlyToday] = useState(false)
  const [selectedPin, setSelectedPin] = useState<MapPinItem | null>(null)

  useEffect(() => {
    let active = true
    const todayIso = onlyToday ? new Date().toISOString().slice(0, 10) : undefined

    Promise.all([
      eventsApi.listActiveEvents({ date: todayIso }).catch(() => [] as EventResponse[]),
      spacesApi.listPublicSpaces().catch(() => [] as SpaceResponse[]),
    ])
      .then(([evList, spList]) => {
        if (!active) return
        setEvents(evList)
        setSpaces(spList)
      })
      .finally(() => {
        if (active) setLoading(false)
      })

    return () => {
      active = false
    }
  }, [onlyToday])

  const mapItems = useMemo<MapPinItem[]>(() => {
    const q = query.trim().toLowerCase()
    const result: MapPinItem[] = []

    if (filter !== 'SPACES') {
      for (const ev of events) {
        if (filter === 'POPUP_SHOP' && ev.category !== 'POPUP_SHOP') continue
        if (filter === 'EVENTS' && ev.category === 'POPUP_SHOP') continue
        if (
          q &&
          !ev.title.toLowerCase().includes(q) &&
          !ev.address.toLowerCase().includes(q) &&
          !ev.description.toLowerCase().includes(q)
        ) {
          continue
        }
        result.push({ kind: 'EVENT', data: ev })
      }
    }

    if (filter === 'ALL' || filter === 'SPACES') {
      for (const sp of spaces) {
        if (
          q &&
          !sp.title.toLowerCase().includes(q) &&
          !sp.address.toLowerCase().includes(q) &&
          !(sp.neighborhood ?? '').toLowerCase().includes(q)
        ) {
          continue
        }
        result.push({ kind: 'SPACE', data: sp })
      }
    }

    return result
  }, [events, spaces, filter, query])

  return (
    <div className="min-vh-100 d-flex flex-column">
      {/* Top Navbar */}
      <nav className="navbar bg-white shadow-sm px-3" style={{ zIndex: 1030 }}>
        <div className="container-fluid">
          <Link className="navbar-brand" to="/">
            <LogoTrentoViva size={34} />
          </Link>

          <div className="d-flex align-items-center gap-2">
            <Link to="/explore" className="btn btn-outline-primary btn-sm">
              <i className="bi bi-list-ul me-1" /> Vista Elenco
            </Link>

            {isAuthenticated && user ? (
              <Link
                to={
                  user.role === 'LANDLORD'
                    ? '/landlord/dashboard'
                    : user.role === 'ADMIN'
                      ? '/admin/validation'
                      : user.role === 'PUBLIC_ENTITY'
                        ? '/municipality/dashboard'
                        : user.role === 'CREATOR'
                          ? '/creator/bookings'
                          : '/profile'
                }
                className="btn btn-primary btn-sm"
              >
                <i className="bi bi-person-circle me-1" /> Area Personale
              </Link>
            ) : (
              <Link to="/login" className="btn btn-primary btn-sm">
                Accedi
              </Link>
            )}
          </div>
        </div>
      </nav>

      {/* Map Canvas & Floating Controls */}
      <div className="tv-map-shell flex-grow-1">
        <div className="tv-map-overlay-top">
          <div className="input-group shadow rounded-pill bg-white overflow-hidden mb-2 px-2 py-1">
            <span className="input-group-text bg-transparent border-0 text-secondary">
              <i className="bi bi-search" />
            </span>
            <input
              type="text"
              className="form-control border-0 shadow-none"
              placeholder="Cerca a Trento (via, evento, pop-up, locale sfitto)..."
              value={query}
              onChange={(e) => setQuery(e.target.value)}
            />
            {query && (
              <button
                type="button"
                className="btn btn-link text-secondary text-decoration-none"
                onClick={() => setQuery('')}
              >
                <i className="bi bi-x-lg" />
              </button>
            )}
          </div>

          <div className="d-flex gap-2 overflow-auto pb-1">
            <button
              type="button"
              className={`tv-pill-filter btn-sm ${filter === 'ALL' ? 'active' : ''}`}
              onClick={() => {
                setFilter('ALL')
                setSelectedPin(null)
              }}
            >
              Tutti ({events.length + spaces.length})
            </button>
            <button
              type="button"
              className={`tv-pill-filter btn-sm ${filter === 'POPUP_SHOP' ? 'active' : ''}`}
              onClick={() => {
                setFilter('POPUP_SHOP')
                setSelectedPin(null)
              }}
            >
              Pop-up Store
            </button>
            <button
              type="button"
              className={`tv-pill-filter btn-sm ${filter === 'EVENTS' ? 'active' : ''}`}
              onClick={() => {
                setFilter('EVENTS')
                setSelectedPin(null)
              }}
            >
              Eventi
            </button>
            <button
              type="button"
              className={`tv-pill-filter btn-sm ${filter === 'SPACES' ? 'active' : ''}`}
              onClick={() => {
                setFilter('SPACES')
                setSelectedPin(null)
              }}
            >
              Locali sfitti ({spaces.length})
            </button>
            <button
              type="button"
              className={`tv-pill-filter btn-sm ${onlyToday ? 'active' : ''}`}
              onClick={() => setOnlyToday((prev) => !prev)}
            >
              <i className="bi bi-calendar-event me-1" /> Oggi
            </button>
          </div>
        </div>

        {loading ? (
          <div className="h-100 d-flex justify-content-center align-items-center">
            <div className="spinner-border text-primary" role="status" />
          </div>
        ) : (
          <TrentoMap items={mapItems} onSelect={setSelectedPin} />
        )}

        {!loading && mapItems.length === 0 && (
          <div className="tv-card p-3 tv-map-preview-card text-center">
            <p className="fw-semibold mb-1">Nessun risultato trovato</p>
            <p className="text-secondary small mb-0">
              Prova a modificare i filtri o la chiave di ricerca su Trento.
            </p>
          </div>
        )}

        {selectedPin && (
          <MapPreviewCard item={selectedPin} onClose={() => setSelectedPin(null)} />
        )}
      </div>

      {/* Mobile Bottom Nav */}
      <nav className="tv-mobile-bottom-nav d-lg-none">
        <div className="container d-flex justify-content-around">
          <NavLink className="nav-link" to="/">
            <i className="bi bi-map fs-5" />
            <span>Mappa</span>
          </NavLink>
          <NavLink className="nav-link" to="/explore">
            <i className="bi bi-search fs-5" />
            <span>Cerca</span>
          </NavLink>
          <NavLink className="nav-link" to={isAuthenticated ? '/saved' : '/login'}>
            <i className="bi bi-heart fs-5" />
            <span>Salvati</span>
          </NavLink>
          <NavLink className="nav-link" to={isAuthenticated ? '/profile' : '/login'}>
            <i className="bi bi-person fs-5" />
            <span>Profilo</span>
          </NavLink>
        </div>
      </nav>
    </div>
  )
}