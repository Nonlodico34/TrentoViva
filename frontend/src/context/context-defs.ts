import { createContext, useContext } from 'react'
import type {
  EnableRoleRequest,
  LoginRequest,
  RegisterRequest,
  UserProfile,
  UserRole,
} from '../api/types'

export type ToastVariant = 'success' | 'danger' | 'warning' | 'info'

export interface ToastContextValue {
  showToast: (message: string, variant?: ToastVariant) => void
}

export const ToastContext = createContext<ToastContextValue | null>(null)

export function useToast(): ToastContextValue {
  const ctx = useContext(ToastContext)
  if (!ctx) {
    throw new Error('useToast must be used within ToastProvider')
  }
  return ctx
}

export interface AuthContextValue {
  user: UserProfile | null
  loading: boolean
  isAuthenticated: boolean
  hasRole: (role: UserRole) => boolean
  login: (payload: LoginRequest) => Promise<UserProfile>
  register: (payload: RegisterRequest) => Promise<UserProfile>
  enableRole: (payload: EnableRoleRequest) => Promise<UserProfile>
  logout: () => Promise<void>
  refreshProfile: () => Promise<void>
  deleteAccount: () => Promise<void>
  getDefaultRouteForRole: (role?: UserRole) => string
}

export const AuthContext = createContext<AuthContextValue | null>(null)

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth must be used within AuthProvider')
  }
  return ctx
}

export function userHasRole(user: UserProfile | null, role: UserRole): boolean {
  if (!user) return false
  if (user.roles && user.roles.length > 0) {
    return user.roles.includes(role)
  }
  return user.role === role
}

export function getHomeRouteForRole(role?: UserRole): string {
  switch (role) {
    case 'LANDLORD':
      return '/landlord/dashboard'
    case 'ADMIN':
      return '/admin/validation'
    case 'PUBLIC_ENTITY':
      return '/municipality/dashboard'
    case 'CREATOR':
    case 'CITIZEN':
    default:
      return '/'
  }
}