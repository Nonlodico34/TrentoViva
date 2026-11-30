import { useCallback, useEffect, useState, type ReactNode } from 'react'
import { authApi } from '../api/auth.api'
import { getStoredToken, setStoredToken } from '../api/client'
import type {
  EnableRoleRequest,
  LoginRequest,
  RegisterRequest,
  UserProfile,
  UserRole,
} from '../api/types'
import { AuthContext, getHomeRouteForRole, userHasRole } from './context-defs'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserProfile | null>(null)
  const [loading, setLoading] = useState<boolean>(() => Boolean(getStoredToken()))

  const refreshProfile = useCallback(async () => {
    const token = getStoredToken()
    if (!token) {
      setUser(null)
      setLoading(false)
      return
    }
    try {
      const profile = await authApi.getMe()
      setUser(profile)
    } catch {
      setStoredToken(null)
      setUser(null)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    if (!getStoredToken()) return
    let active = true
    authApi
      .getMe()
      .then((profile) => {
        if (active) setUser(profile)
      })
      .catch(() => {
        if (active) {
          setStoredToken(null)
          setUser(null)
        }
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [])

  const login = async (payload: LoginRequest): Promise<UserProfile> => {
    const res = await authApi.login(payload)
    setStoredToken(res.token)
    setUser(res.user)
    return res.user
  }

  const register = async (payload: RegisterRequest): Promise<UserProfile> => {
    const res = await authApi.register(payload)
    setStoredToken(res.token)
    setUser(res.user)
    return res.user
  }

  const enableRole = async (payload: EnableRoleRequest): Promise<UserProfile> => {
    const res = await authApi.enableRole(payload)
    setStoredToken(res.token)
    setUser(res.user)
    return res.user
  }

  const logout = async (): Promise<void> => {
    try {
      await authApi.logout()
    } catch {
      // Clear local session regardless of server response
    } finally {
      setStoredToken(null)
      setUser(null)
    }
  }

  const deleteAccount = async (): Promise<void> => {
    await authApi.deleteAccountGdpr()
    setStoredToken(null)
    setUser(null)
  }

  const hasRole = useCallback((role: UserRole) => userHasRole(user, role), [user])

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAuthenticated: Boolean(user),
        hasRole,
        login,
        register,
        enableRole,
        logout,
        refreshProfile,
        deleteAccount,
        getDefaultRouteForRole: getHomeRouteForRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}