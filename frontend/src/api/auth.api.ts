import { apiClient } from './client'
import type {
  AuthResponse,
  LoginRequest,
  PublicUserProfile,
  RegisterRequest,
  UpdateUserRequest,
  UserProfile,
  UserRole,
} from './types'

export const authApi = {
  async login(payload: LoginRequest): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', payload)
    return data
  },

  async register(payload: RegisterRequest): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', payload)
    return data
  },

  async loginWithGoogle(idToken: string, role?: UserRole): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/oauth/google', { idToken, role })
    return data
  },

  async logout(): Promise<void> {
    await apiClient.post('/auth/logout')
  },

  async getMe(): Promise<UserProfile> {
    const { data } = await apiClient.get<UserProfile>('/users/me')
    return data
  },

  async updateMe(payload: UpdateUserRequest): Promise<UserProfile> {
    const { data } = await apiClient.put<UserProfile>('/users/me', payload)
    return data
  },

  async deleteAccountGdpr(): Promise<void> {
    await apiClient.delete('/users/me')
  },

  async getPublicProfile(userId: number): Promise<PublicUserProfile> {
    const { data } = await apiClient.get<PublicUserProfile>(`/users/${userId}`)
    return data
  },
}