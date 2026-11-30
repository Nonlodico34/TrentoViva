import { apiClient } from './client'
import type { ReviewRequest, ReviewResponse } from './types'

export const reviewsApi = {
  async getSpaceReviews(spaceId: number): Promise<ReviewResponse[]> {
    const { data } = await apiClient.get<ReviewResponse[]>(`/spaces/${spaceId}/reviews`)
    return data
  },

  async getUserReceivedReviews(userId: number): Promise<ReviewResponse[]> {
    const { data } = await apiClient.get<ReviewResponse[]>(`/users/${userId}/reviews/received`)
    return data
  },

  async getUserGivenReviews(userId: number): Promise<ReviewResponse[]> {
    const { data } = await apiClient.get<ReviewResponse[]>(`/users/${userId}/reviews/given`)
    return data
  },

  async submitBookingReview(bookingId: number, payload: ReviewRequest): Promise<ReviewResponse> {
    const { data } = await apiClient.post<ReviewResponse>(`/bookings/${bookingId}/reviews`, payload)
    return data
  },
}