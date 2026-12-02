import { apiClient } from './client'
import type { MediaType, SpaceCategory, SpaceMediaItem, SpaceRequest, SpaceResponse } from './types'

export interface SpaceSearchFilters {
  minArea?: number
  maxArea?: number
  maxPrice?: number
  category?: SpaceCategory
  startDate?: string
  endDate?: string
}

export const spacesApi = {
  async listPublicSpaces(filters?: SpaceSearchFilters): Promise<SpaceResponse[]> {
    const { data } = await apiClient.get<SpaceResponse[]>('/spaces', { params: filters })
    return Array.isArray(data) ? data : []
  },

  async getSpaceById(id: number): Promise<SpaceResponse> {
    const { data } = await apiClient.get<SpaceResponse>(`/spaces/${id}`)
    return data
  },

  async createSpace(payload: SpaceRequest): Promise<SpaceResponse> {
    const { data } = await apiClient.post<SpaceResponse>('/spaces', payload)
    return data
  },

  async updateSpace(id: number, payload: SpaceRequest): Promise<SpaceResponse> {
    const { data } = await apiClient.put<SpaceResponse>(`/spaces/${id}`, payload)
    return data
  },

  async deleteSpace(id: number): Promise<void> {
    await apiClient.delete(`/spaces/${id}`)
  },

  async uploadMedia(spaceId: number, file: File, mediaType: MediaType): Promise<SpaceMediaItem> {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('mediaType', mediaType)
    const { data } = await apiClient.post<SpaceMediaItem>(`/spaces/${spaceId}/media`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
    return data
  },

  async deleteMedia(spaceId: number, mediaId: number): Promise<void> {
    await apiClient.delete(`/spaces/${spaceId}/media/${mediaId}`)
  },
}