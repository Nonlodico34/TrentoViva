import type { ReactNode } from 'react'
import { NavLink } from 'react-router-dom'
import { LogoTrentoViva } from '../common/LogoTrentoViva'
import { AppNavbar } from './AppNavbar'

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
  const renderLinks = () => (
    <ul className="nav flex-column gap-1 mt-3">
      {navItems.map((item) => (
        <li className="nav-item" key={item.to}>
          <NavLink to={item.to} className="nav-link" end>
            <i className={`bi ${item.icon}`} />
            <span>{item.label}</span>
          </NavLink>
        </li>
      ))}
    </ul>
  )

  const mobileSidebarToggle = (
    <button
      className="btn btn-outline-primary btn-sm d-lg-none"
      type="button"
      data-bs-toggle="offcanvas"
      data-bs-target="#tvSidebarOffcanvas"
      aria-label="Menu sezione"
    >
      <i className="bi bi-list fs-5" />
    </button>
  )

  return (
    <div className="min-vh-100 d-flex flex-column">
      <AppNavbar leftSlot={mobileSidebarToggle} />

      <div className="d-flex flex-grow-1">
        <aside className="tv-sidebar d-none d-lg-flex flex-column p-4">
          <div className="small text-uppercase fw-semibold opacity-75 px-2">Menu Gestione</div>
          {renderLinks()}
        </aside>

        <div
          className="offcanvas offcanvas-start text-bg-primary"
          tabIndex={-1}
          id="tvSidebarOffcanvas"
        >
          <div className="offcanvas-header">
            <LogoTrentoViva variant="light" size={36} />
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
          <header className="px-4 pt-4 pb-3 d-flex align-items-center justify-content-between flex-wrap gap-2">
            <h1 className="h3 fw-bold mb-0">{title}</h1>
            {headerRight && <div>{headerRight}</div>}
          </header>

          <main className="flex-grow-1 px-4 pb-5">{children}</main>
        </div>
      </div>
    </div>
  )
}