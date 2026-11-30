import { useEffect, useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  getNavigationSections,
  isSubItemActive,
  resolveActiveSection,
} from '../../config/navigation'
import { useAuth } from '../../context/context-defs'
import { LogoTrentoViva } from '../common/LogoTrentoViva'

const ROLE_LABELS: Record<string, string> = {
  CITIZEN: 'Cittadino',
  CREATOR: 'Creatore',
  LANDLORD: 'Proprietario',
  ADMIN: 'Admin',
  PUBLIC_ENTITY: 'Comune',
}

export function AppShell() {
  const { user, isAuthenticated, hasRole, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [mobileDrawerOpen, setMobileDrawerOpen] = useState(false)

  useEffect(() => {
    setMobileDrawerOpen(false)
  }, [location.pathname])

  const sections = getNavigationSections(isAuthenticated, hasRole)
  const activeSection = resolveActiveSection(sections, location.pathname)
  const sidebarItems = activeSection && activeSection.items.length > 1 ? activeSection.items : []
  const hasSidebar = sidebarItems.length > 0
  const isMapRoute = location.pathname === '/'

  const activeRoles = user?.roles && user.roles.length > 0 ? user.roles : user ? [user.role] : []

  const handleLogout = async () => {
    setMobileDrawerOpen(false)
    await logout()
    navigate('/login')
  }

  return (
    <div className="min-vh-100 d-flex flex-column tv-has-bottom-nav">
      {/* Persistent Top Header */}
      <header className="navbar bg-white shadow-sm sticky-top px-3 tv-topbar">
        <div className="container-fluid">
          <div className="d-flex align-items-center gap-2">
            <button
              type="button"
              className="btn btn-outline-primary btn-sm d-lg-none"
              onClick={() => setMobileDrawerOpen(true)}
              aria-label="Apri menu di navigazione"
            >
              <i className="bi bi-list fs-5" />
            </button>
            <Link className="navbar-brand mb-0" to="/">
              <LogoTrentoViva size={34} />
            </Link>
          </div>

          {/* Primary Top-Level Sections */}
          <nav className="d-none d-lg-flex align-items-center gap-2 mx-auto" aria-label="Sezioni principali">
            {sections.map((sec) => {
              const isActive = activeSection?.id === sec.id
              return (
                <Link
                  key={sec.id}
                  to={sec.to}
                  className={`btn btn-sm d-inline-flex align-items-center gap-1 px-3 ${
                    isActive ? 'btn-primary fw-semibold' : 'btn-outline-primary'
                  }`}
                >
                  <i className={`bi ${sec.icon}`} />
                  <span>{sec.label}</span>
                </Link>
              )
            })}
          </nav>

          {/* Right User Dropdown (Profile & Logout) */}
          <div className="d-flex align-items-center gap-2">
            {isAuthenticated && user ? (
              <div className="dropdown">
                <button
                  className="btn btn-light border btn-sm dropdown-toggle d-flex align-items-center gap-2"
                  type="button"
                  data-bs-toggle="dropdown"
                  aria-expanded="false"
                >
                  <i className="bi bi-person-circle text-primary" />
                  <span className="d-none d-sm-inline fw-medium">{user.fullName}</span>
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
                      <i className="bi bi-person-gear me-2" /> Profilo &amp; Ruoli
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
              <div className="d-flex gap-2 d-lg-none">
                <Link to="/login" className="btn btn-outline-primary btn-sm">
                  Accedi
                </Link>
              </div>
            )}
          </div>
        </div>
      </header>

      {/* Main Body: Contextual Desktop Sidebar + Outlet */}
      <div className="d-flex flex-grow-1">
        {hasSidebar && activeSection && (
          <aside className="tv-sidebar d-none d-lg-flex flex-column p-4">
            <div className="small text-uppercase fw-semibold opacity-75 px-2">
              {activeSection.label}
            </div>
            <ul className="nav flex-column gap-1 mt-3">
              {sidebarItems.map((item) => (
                <li className="nav-item" key={item.to}>
                  <Link
                    to={item.to}
                    className={`nav-link ${isSubItemActive(item, location.pathname) ? 'active' : ''}`}
                  >
                    <i className={`bi ${item.icon}`} />
                    <span>{item.label}</span>
                  </Link>
                </li>
              ))}
            </ul>
          </aside>
        )}

        <main className="flex-grow-1 min-w-0">
          {isMapRoute ? (
            <Outlet />
          ) : (
            <div className="container py-4">
              <Outlet />
            </div>
          )}
        </main>
      </div>

      {/* Mobile Burger Drawer */}
      {mobileDrawerOpen && (
        <>
          <div
            className="tv-drawer-backdrop d-lg-none"
            onClick={() => setMobileDrawerOpen(false)}
          />
          <aside className="tv-mobile-drawer d-lg-none d-flex flex-column p-4">
            <div className="d-flex align-items-center justify-content-between mb-4">
              <LogoTrentoViva variant="light" size={34} />
              <button
                type="button"
                className="btn-close btn-close-white"
                onClick={() => setMobileDrawerOpen(false)}
                aria-label="Chiudi menu"
              />
            </div>

            <div className="flex-grow-1 overflow-auto d-flex flex-column gap-4">
              {sections.map((sec) => {
                const secActive = activeSection?.id === sec.id
                return (
                  <div key={sec.id}>
                    <Link
                      to={sec.to}
                      className={`nav-link fw-semibold ${secActive ? 'active' : ''}`}
                    >
                      <i className={`bi ${sec.icon}`} />
                      <span>{sec.label}</span>
                    </Link>

                    {sec.items.length > 1 && (
                      <ul className="nav flex-column gap-1 ps-3 mt-1 border-start border-white border-opacity-25 ms-2">
                        {sec.items.map((sub) => (
                          <li key={sub.to}>
                            <Link
                              to={sub.to}
                              className={`nav-link py-1 small ${
                                isSubItemActive(sub, location.pathname) ? 'active' : ''
                              }`}
                            >
                              <i className={`bi ${sub.icon}`} />
                              <span>{sub.label}</span>
                            </Link>
                          </li>
                        ))}
                      </ul>
                    )}
                  </div>
                )
              })}
            </div>

            {isAuthenticated && (
              <div className="pt-3 border-top border-white border-opacity-25 d-flex flex-column gap-2">
                <Link
                  to="/profile"
                  className={`nav-link ${location.pathname === '/profile' ? 'active' : ''}`}
                >
                  <i className="bi bi-person-gear" />
                  <span>Profilo &amp; Ruoli</span>
                </Link>
                <button
                  type="button"
                  className="btn btn-outline-light btn-sm w-100"
                  onClick={handleLogout}
                >
                  <i className="bi bi-box-arrow-right me-2" /> Esci dall&apos;account
                </button>
              </div>
            )}
          </aside>
        </>
      )}

      {/* Mobile Bottom Tab Bar */}
      <nav className="tv-mobile-bottom-nav d-lg-none" aria-label="Navigazione mobile">
        <div className="container d-flex justify-content-around">
          {sections.map((sec) => {
            const isActive = activeSection?.id === sec.id
            return (
              <Link
                key={sec.id}
                to={sec.to}
                className={`nav-link ${isActive ? 'active' : ''}`}
              >
                <i className={`bi ${sec.icon} fs-5`} />
                <span>{sec.label}</span>
              </Link>
            )
          })}
        </div>
      </nav>
    </div>
  )
}