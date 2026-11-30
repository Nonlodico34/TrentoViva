import type { ReactNode } from 'react'
import { NavLink } from 'react-router-dom'
import { useAuth } from '../../context/context-defs'
import { AppNavbar } from './AppNavbar'

export function StandardLayout({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth()

  return (
    <div className="min-vh-100 d-flex flex-column tv-has-bottom-nav">
      <AppNavbar />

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