import type { ReactNode } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/context-defs'
import { LogoTrentoViva } from '../common/LogoTrentoViva'

export function StandardLayout({ children }: { children: ReactNode }) {
  const { user, isAuthenticated, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <div className="min-vh-100 d-flex flex-column tv-has-bottom-nav">
      <nav className="navbar navbar-expand-lg bg-white shadow-sm sticky-top">
        <div className="container">
          <Link className="navbar-brand" to="/">
            <LogoTrentoViva size={36} />
          </Link>

          <div className="d-flex align-items-center gap-2 ms-auto">
            <NavLink className="btn btn-sm btn-outline-primary d-none d-md-inline-flex" to="/">
              <i className="bi bi-map me-1" /> Mappa
            </NavLink>
            <NavLink className="btn btn-sm btn-outline-primary d-none d-md-inline-flex" to="/explore">
              <i className="bi bi-grid me-1" /> Elenco
            </NavLink>

            {isAuthenticated && user?.role === 'CITIZEN' && (
              <NavLink className="btn btn-sm btn-outline-primary d-none d-md-inline-flex" to="/saved">
                <i className="bi bi-heart me-1" /> Salvati
              </NavLink>
            )}

            {isAuthenticated && user?.role === 'CREATOR' && (
              <NavLink
                className="btn btn-sm btn-outline-primary d-none d-md-inline-flex"
                to="/creator/bookings"
              >
                <i className="bi bi-calendar-check me-1" /> Le mie prenotazioni
              </NavLink>
            )}

            {isAuthenticated && user?.role === 'LANDLORD' && (
              <NavLink
                className="btn btn-sm btn-outline-primary d-none d-md-inline-flex"
                to="/landlord/dashboard"
              >
                <i className="bi bi-shop me-1" /> Area Proprietario
              </NavLink>
            )}

            {isAuthenticated && user?.role === 'ADMIN' && (
              <NavLink
                className="btn btn-sm btn-outline-primary d-none d-md-inline-flex"
                to="/admin/validation"
              >
                <i className="bi bi-shield-check me-1" /> Validazione
              </NavLink>
            )}

            {isAuthenticated && user?.role === 'PUBLIC_ENTITY' && (
              <NavLink
                className="btn btn-sm btn-outline-primary d-none d-md-inline-flex"
                to="/municipality/dashboard"
              >
                <i className="bi bi-bar-chart-line me-1" /> Cruscotto Comune
              </NavLink>
            )}

            {isAuthenticated && user ? (
              <div className="dropdown">
                <button
                  className="btn btn-primary btn-sm dropdown-toggle d-flex align-items-center gap-2"
                  type="button"
                  data-bs-toggle="dropdown"
                  aria-expanded="false"
                >
                  <i className="bi bi-person-circle" />
                  <span className="d-none d-sm-inline">{user.fullName}</span>
                </button>
                <ul className="dropdown-menu dropdown-menu-end shadow border-0 rounded-3">
                  <li>
                    <span className="dropdown-item-text small text-secondary">{user.role}</span>
                  </li>
                  <li>
                    <hr className="dropdown-divider" />
                  </li>
                  <li>
                    <Link className="dropdown-item" to="/profile">
                      <i className="bi bi-gear me-2" /> Profilo &amp; Privacy
                    </Link>
                  </li>
                  <li>
                    <button className="dropdown-item text-danger" onClick={handleLogout}>
                      <i className="bi bi-box-arrow-right me-2" /> Esci
                    </button>
                  </li>
                </ul>
              </div>
            ) : (
              <div className="d-flex gap-2">
                <Link to="/login" className="btn btn-outline-primary btn-sm">
                  Accedi
                </Link>
                <Link to="/register" className="btn btn-primary btn-sm">
                  Registrati
                </Link>
              </div>
            )}
          </div>
        </div>
      </nav>

      <main className="flex-grow-1 py-4">
        <div className="container">{children}</div>
      </main>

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