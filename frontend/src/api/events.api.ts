import { apiClient } from './client'
import type { EventCategory, EventRequest, EventResponse } from './types'

export interface EventSearchFilters {
  date?: string
  category?: EventCategory
}

export const eventsApi = {
  async listActiveEvents(filters?: EventSearchFilters): Promise<EventResponse[]> {
    const { data } = await apiClient.get<EventResponse[]>('/events', { params: filters })
    return Array.isArray(data) ? data : []
  },

  async getEventById(id: number): Promise<EventResponse> {
    const { data } = await apiClient.get<EventResponse>(`/events/${id}`)
    return data
  },

  async getRecommendedEvents(): Promise<EventResponse[]> {
    const { data } = await apiClient.get<EventResponse[]>('/events/recommended')
    return Array.isArray(data) ? data : []
  },

  async createEvent(payload: EventRequest): Promise<EventResponse> {
    const { data } = await apiClient.post<EventResponse>('/events', payload)
    return data
  },

  async updateEvent(id: number, payload: EventRequest): Promise<EventResponse> {
    const { data } = await apiClient.put<EventResponse>(`/events/${id}`, payload)
    return data
  },

  async addFavorite(eventId: number): Promise<void> {
    await apiClient.post(`/users/me/favorites/${eventId}`)
  },

  async removeFavorite(eventId: number): Promise<void> {
    await apiClient.delete(`/users/me/favorites/${eventId}`)
  },
}