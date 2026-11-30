import { apiClient } from './client'
import type { SpaceResponse } from './types'

export const adminApi = {
  async getPendingSpaces(): Promise<SpaceResponse[]> {
    const { data } = await apiClient.get<SpaceResponse[]>('/admin/spaces/pending')
    return data
  },

  async validateSpace(
    spaceId: number,
    approved: boolean,
    rejectionReason?: string,
  ): Promise<SpaceResponse> {
    const { data } = await apiClient.patch<SpaceResponse>(`/admin/spaces/${spaceId}/validate`, {
      approved,
      rejectionReason: approved ? undefined : rejectionReason,
    })
    return data
  },
}