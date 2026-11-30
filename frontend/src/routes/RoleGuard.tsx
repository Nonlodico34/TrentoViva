import { Navigate, Outlet } from 'react-router-dom'
import type { UserRole } from '../api/types'
import { getHomeRouteForRole, useAuth } from '../context/context-defs'

interface RoleGuardProps {
  allowedRoles?: UserRole[]
}

export function RoleGuard({ allowedRoles }: RoleGuardProps) {
  const { user, loading, isAuthenticated, hasRole } = useAuth()

  if (loading) {
    return (
      <div className="d-flex justify-content-center align-items-center min-vh-100">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Caricamento...</span>
        </div>
      </div>
    )
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace />
  }

  if (allowedRoles && !allowedRoles.some((r) => hasRole(r))) {
    return <Navigate to={getHomeRouteForRole(user.role)} replace />
  }

  return <Outlet />
}