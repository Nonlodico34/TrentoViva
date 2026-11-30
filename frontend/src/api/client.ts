import axios, { AxiosError } from 'axios'
import type { ErrorResponse } from './types'

const TOKEN_KEY = 'trentoviva_jwt'

export const getStoredToken = (): string | null => localStorage.getItem(TOKEN_KEY)

export const setStoredToken = (token: string | null): void => {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token)
  } else {
    localStorage.removeItem(TOKEN_KEY)
  }
}

export const apiClient = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

apiClient.interceptors.request.use((config) => {
  const token = getStoredToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export function extractApiError(err: unknown): string {
  if (err instanceof AxiosError) {
    const data = err.response?.data as Partial<ErrorResponse> | undefined
    if (data?.message) {
      return data.message
    }
    if (err.response?.status === 401) {
      return 'Sessione scaduta o credenziali non valide.'
    }
    if (err.response?.status === 403) {
      return 'Non disponi dei permessi necessari per questa operazione.'
    }
  }
  return 'Errore di comunicazione con il server. Riprova.'
}