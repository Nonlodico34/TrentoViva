import { apiClient } from './client'
import type { BookingQuoteRequest, BookingQuoteResponse, BookingResponse, UserRole } from './types'

export interface ContractPreviewResponse {
  bookingId: number
  contractText: string
  isAccepted: boolean
}

export interface ContractOtpResponse {
  bookingId: number
  message: string
  devOtpCode?: string | null
}

export const bookingsApi = {
  async getQuote(payload: BookingQuoteRequest): Promise<BookingQuoteResponse> {
    const { data } = await apiClient.post<BookingQuoteResponse>('/bookings/quote', payload)
    return data
  },

  async createBooking(payload: BookingQuoteRequest): Promise<BookingResponse> {
    const { data } = await apiClient.post<BookingResponse>('/bookings', payload)
    return data
  },

  async getMyBookings(asRole?: UserRole): Promise<BookingResponse[]> {
    const { data } = await apiClient.get<BookingResponse[]>('/bookings/me', {
      params: asRole ? { asRole } : undefined,
    })
    return data
  },

  async getBookingById(id: number): Promise<BookingResponse> {
    const { data } = await apiClient.get<BookingResponse>(`/bookings/${id}`)
    return data
  },

  async getContractPreview(id: number): Promise<ContractPreviewResponse> {
    const { data } = await apiClient.get<ContractPreviewResponse>(`/bookings/${id}/contract/preview`)
    return data
  },

  async requestContractOtp(id: number): Promise<ContractOtpResponse> {
    const { data } = await apiClient.post<ContractOtpResponse>(`/bookings/${id}/contract/otp`)
    return data
  },

  async acceptContract(id: number, otpCode?: string): Promise<void> {
    await apiClient.post(`/bookings/${id}/contract/accept`, {
      accepted: true,
      otpCode: otpCode || undefined,
    })
  },

  async downloadDocumentsPdf(id: number): Promise<Blob> {
    const { data } = await apiClient.get<Blob>(`/bookings/${id}/documents`, {
      responseType: 'blob',
    })
    return data
  },

  async cancelBooking(id: number, reason?: string): Promise<void> {
    await apiClient.post(`/bookings/${id}/cancel`, { reason: reason || undefined })
  },
}