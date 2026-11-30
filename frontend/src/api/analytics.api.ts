import { apiClient } from './client'
import type { HeatmapPoint, MunicipalityDashboardResponse } from './types'

export const analyticsApi = {
  async downloadTaxIncentivesPdf(year: number): Promise<Blob> {
    const { data } = await apiClient.get<Blob>('/reports/tax-incentives', {
      params: { year },
      responseType: 'blob',
    })
    return data
  },

  async getMunicipalityDashboard(from?: string, to?: string): Promise<MunicipalityDashboardResponse> {
    const { data } = await apiClient.get<MunicipalityDashboardResponse>('/analytics/dashboard', {
      params: { from, to },
    })
    return data
  },

  async getHeatmap(): Promise<HeatmapPoint[]> {
    const { data } = await apiClient.get<HeatmapPoint[]>('/analytics/heatmap')
    return data
  },

  async exportCsv(from?: string, to?: string): Promise<Blob> {
    const { data } = await apiClient.get<Blob>('/analytics/export', {
      params: { from, to },
      responseType: 'blob',
    })
    return data
  },
}