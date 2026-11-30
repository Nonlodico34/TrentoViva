import type { ReactNode } from 'react'
import { Link, NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/context-defs'
import { LogoTrentoViva } from '../common/LogoTrentoViva'

interface AppNavbarProps {
  leftSlot?: ReactNode
}

const ROLE_LABELS: Record<string, string> = {
  CITIZEN: 'Cittadino',
  CREATOR: 'Creatore',
  LANDLORD: 'Proprietario',
  ADMIN: 'Admin',
  PUBLIC_ENTITY: 'Comune',
}

export function AppNavbar({ leftSlot }: AppNavbarProps) {
  const { user, isAuthenticated, hasRole, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  const activeRoles = user?.roles && user.roles.length > 0 ? user.roles : user ? [user.role] : []

  return (
    <nav className="navbar bg-white shadow-sm sticky-top px-3" style={{ zIndex: 1030 }}>
      <div className="container-fluid">
        <div className="d-flex align-items-center gap-2">
          {leftSlot}
          <Link className="navbar-brand mb-0" to="/">
            <LogoTrentoViva size={34} />
          </Link>
        </div>

        <div className="d-flex align-items-center gap-2 ms-auto">
          <NavLink
            to="/"
            end
            className={({ isActive }) =>
              `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
            }
          >
            <i className="bi bi-map me-1" /> Mappa
          </NavLink>

          <NavLink
            to="/explore"
            className={({ isActive }) =>
              `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
            }
          >
            <i className="bi bi-grid me-1" /> Elenco
          </NavLink>

          {isAuthenticated && hasRole('CITIZEN') && (
            <NavLink
              to="/saved"
              className={({ isActive }) =>
                `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
              }
            >
              <i className="bi bi-heart me-1" /> Salvati
            </NavLink>
          )}

          {isAuthenticated && hasRole('CREATOR') && (
            <NavLink
              to="/creator/bookings"
              className={({ isActive }) =>
                `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
              }
            >
              <i className="bi bi-calendar-check me-1" /> Le mie prenotazioni
            </NavLink>
          )}

          {isAuthenticated && hasRole('LANDLORD') && (
            <NavLink
              to="/landlord/dashboard"
              className={({ isActive }) =>
                `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
              }
            >
              <i className="bi bi-shop me-1" /> I miei Locali
            </NavLink>
          )}

          {isAuthenticated && hasRole('ADMIN') && (
            <NavLink
              to="/admin/validation"
              className={({ isActive }) =>
                `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
              }
            >
              <i className="bi bi-shield-check me-1" /> Validazione
            </NavLink>
          )}

          {isAuthenticated && hasRole('PUBLIC_ENTITY') && (
            <NavLink
              to="/municipality/dashboard"
              className={({ isActive }) =>
                `btn btn-sm ${isActive ? 'btn-primary' : 'btn-outline-primary'} d-none d-md-inline-flex align-items-center`
              }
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
                <li className="px-3 py-1">
                  <div className="small text-secondary mb-1">Ruoli attivi</div>
                  <div className="d-flex flex-wrap gap-1">
                    {activeRoles.map((r) => (
                      <span key={r} className="badge bg-primary-subtle text-primary">
                        {ROLE_LABELS[r] ?? r}
                      </span>
                    ))}
                  </div>
                </li>
                <li>
                  <hr className="dropdown-divider" />
                </li>
                <li>
                  <Link className="dropdown-item" to="/profile">
                    <i className="bi bi-person-gear me-2" /> Profilo &amp; Estendi Ruoli
                  </Link>
                </li>
                {hasRole('CREATOR') && (
                  <li>
                    <Link className="dropdown-item" to="/creator/bookings">
                      <i className="bi bi-calendar-check me-2" /> Le mie prenotazioni
                    </Link>
                  </li>
                )}
                {hasRole('LANDLORD') && (
                  <li>
                    <Link className="dropdown-item" to="/landlord/dashboard">
                      <i className="bi bi-shop me-2" /> Area Proprietario
                    </Link>
                  </li>
                )}
                {(!hasRole('CREATOR') || !hasRole('LANDLORD')) &&
                  !hasRole('ADMIN') &&
                  !hasRole('PUBLIC_ENTITY') && (
                    <li>
                      <Link className="dropdown-item text-primary fw-medium" to="/profile#roles">
                        <i className="bi bi-plus-circle me-2" />
                        {!hasRole('CREATOR') && !hasRole('LANDLORD')
                          ? 'Attiva Affitto o Locazione'
                          : !hasRole('CREATOR')
                            ? 'Attiva profilo Creatore'
                            : 'Attiva profilo Proprietario'}
                      </Link>
                    </li>
                  )}
                <li>
                  <hr className="dropdown-divider" />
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
  )
}