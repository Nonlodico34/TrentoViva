import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { bookingsApi } from '../../api/bookings.api'
import { spacesApi } from '../../api/spaces.api'
import type { BookingResponse, SpaceResponse } from '../../api/types'
import { BookingStatusBadge, SpaceStatusBadge } from '../../components/common/StatusBadge'
import { SidebarLayout } from '../../components/layout/SidebarLayout'
import { useAuth } from '../../context/context-defs'
import { LANDLORD_NAV_ITEMS } from './landlord-nav'

export function LandlordDashboardPage() {
  const { user } = useAuth()
  const [spaces, setSpaces] = useState<SpaceResponse[]>([])
  const [bookings, setBookings] = useState<BookingResponse[]>([])
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    Promise.all([
      spacesApi.listPublicSpaces().catch(() => [] as SpaceResponse[]),
      bookingsApi.getMyBookings('LANDLORD').catch(() => [] as BookingResponse[]),
    ])
      .then(([allSpaces, myBookings]) => {
        const owned = user ? allSpaces.filter((s) => s.landlordId === user.id) : allSpaces
        setSpaces(owned)
        setBookings(myBookings)
      })
      .finally(() => setLoading(false))
  }, [user])

  const confirmedBookings = bookings.filter((b) => b.status === 'PAID' || b.status === 'COMPLETED')
  const totalReactivatedDays = confirmedBookings.reduce((sum, b) => sum + b.totalDays, 0)
  const netRevenue = confirmedBookings.reduce((sum, b) => sum + b.landlordNetPayout, 0)

  return (
    <SidebarLayout
      title="Dashboard Proprietario"
      navItems={LANDLORD_NAV_ITEMS}
      headerRight={
        <Link to="/landlord/spaces/new" className="btn btn-primary btn-sm">
          <i className="bi bi-plus-lg me-1" /> Aggiungi Locale
        </Link>
      }
    >
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : (
        <>
          <div className="row g-3 mb-4">
            <div className="col-md-4">
              <div className="tv-card p-4">
                <div className="text-secondary small fw-medium mb-1">Locali Pubblicati</div>
                <div className="display-6 fw-bold text-primary">{spaces.length}</div>
                <div className="small text-secondary mt-1">Spazi commerciali censiti</div>
              </div>
            </div>
            <div className="col-md-4">
              <div className="tv-card p-4">
                <div className="text-secondary small fw-medium mb-1">Giorni Riattivati</div>
                <div className="display-6 fw-bold">{totalReactivatedDays}</div>
                <div className="small text-success mt-1">Validi per sgravi IMU / TARI</div>
              </div>
            </div>
            <div className="col-md-4">
              <div className="tv-card p-4">
                <div className="text-secondary small fw-medium mb-1">Ricavi Netti (-5% fee)</div>
                <div className="display-6 fw-bold text-success">&euro;{netRevenue.toFixed(2)}</div>
                <div className="small text-secondary mt-1">
                  Su {confirmedBookings.length} affitti confermati
                </div>
              </div>
            </div>
          </div>

          <div className="row g-4">
            <div className="col-lg-6">
              <div className="tv-card p-4 h-100">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h2 className="h5 fw-bold mb-0">I miei Locali</h2>
                  <Link to="/landlord/spaces" className="small text-decoration-none">
                    Vedi tutti
                  </Link>
                </div>
                {spaces.length === 0 ? (
                  <p className="text-secondary small mb-0">
                    Nessun locale attivo. Inserisci il tuo primo spazio sfitto!
                  </p>
                ) : (
                  <div className="d-flex flex-column gap-2">
                    {spaces.slice(0, 4).map((sp) => (
                      <div
                        key={sp.id}
                        className="d-flex justify-content-between align-items-center border-bottom pb-2"
                      >
                        <div>
                          <div className="fw-semibold">{sp.title}</div>
                          <div className="text-secondary small">{sp.address}</div>
                        </div>
                        <SpaceStatusBadge status={sp.status} />
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>

            <div className="col-lg-6">
              <div className="tv-card p-4 h-100">
                <div className="d-flex justify-content-between align-items-center mb-3">
                  <h2 className="h5 fw-bold mb-0">Ultime Prenotazioni Ricevute</h2>
                  <Link to="/landlord/bookings" className="small text-decoration-none">
                    Gestisci
                  </Link>
                </div>
                {bookings.length === 0 ? (
                  <p className="text-secondary small mb-0">Nessuna prenotazione ricevuta finora.</p>
                ) : (
                  <div className="d-flex flex-column gap-2">
                    {bookings.slice(0, 4).map((bk) => (
                      <div
                        key={bk.id}
                        className="d-flex justify-content-between align-items-center border-bottom pb-2"
                      >
                        <div>
                          <div className="fw-semibold">
                            Prenotazione #{bk.id} ({bk.totalDays} gg)
                          </div>
                          <div className="text-secondary small">
                            {bk.startDate} &rarr; {bk.endDate}
                          </div>
                        </div>
                        <BookingStatusBadge status={bk.status} />
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </>
      )}
    </SidebarLayout>
  )
}