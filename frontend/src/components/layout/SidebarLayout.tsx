import type { ReactNode } from 'react'
import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/context-defs'
import { LogoTrentoViva } from '../common/LogoTrentoViva'

export interface SidebarNavItem {
  to: string
  icon: string
  label: string
}

interface SidebarLayoutProps {
  title: string
  navItems: SidebarNavItem[]
  headerRight?: ReactNode
  children: ReactNode
}

export function SidebarLayout({ title, navItems, headerRight, children }: SidebarLayoutProps) {
  const { logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  const renderLinks = () => (
    <ul className="nav flex-column gap-1 mt-4">
      {navItems.map((item) => (
        <li className="nav-item" key={item.to}>
          <NavLink to={item.to} className="nav-link" end>
            <i className={`bi ${item.icon}`} />
            <span>{item.label}</span>
          </NavLink>
        </li>
      ))}
      <li className="nav-item mt-3 pt-3 border-top border-light border-opacity-25">
        <NavLink to="/" className="nav-link">
          <i className="bi bi-map" />
          <span>Torna alla Mappa</span>
        </NavLink>
      </li>
      <li className="nav-item">
        <button
          type="button"
          className="nav-link w-100 text-start border-0 bg-transparent"
          onClick={handleLogout}
        >
          <i className="bi bi-box-arrow-right" />
          <span>Esci</span>
        </button>
      </li>
    </ul>
  )

  return (
    <div className="d-flex min-vh-100">
      <aside className="tv-sidebar d-none d-lg-flex flex-column p-4">
        <div className="text-center mb-2">
          <LogoTrentoViva variant="light" size={56} />
        </div>
        {renderLinks()}
      </aside>

      <div
        className="offcanvas offcanvas-start text-bg-primary"
        tabIndex={-1}
        id="tvSidebarOffcanvas"
      >
        <div className="offcanvas-header">
          <LogoTrentoViva variant="light" size={40} />
          <button
            type="button"
            className="btn-close btn-close-white"
            data-bs-dismiss="offcanvas"
            aria-label="Chiudi"
          />
        </div>
        <div className="offcanvas-body">{renderLinks()}</div>
      </div>

      <div className="flex-grow-1 d-flex flex-column">
        <header className="px-4 py-3 d-flex align-items-center justify-content-between flex-wrap gap-2">
          <div className="d-flex align-items-center gap-3">
            <button
              className="btn btn-outline-primary d-lg-none"
              type="button"
              data-bs-toggle="offcanvas"
              data-bs-target="#tvSidebarOffcanvas"
              aria-label="Menu"
            >
              <i className="bi bi-list fs-5" />
            </button>
            <h1 className="h3 fw-bold mb-0">{title}</h1>
          </div>
          {headerRight && <div>{headerRight}</div>}
        </header>

        <main className="flex-grow-1 px-4 pb-5">{children}</main>
      </div>
    </div>
  )
}