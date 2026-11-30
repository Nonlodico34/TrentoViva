import { apiClient } from './client'

export interface PaymentIntentResponse {
  clientSecret: string
  paymentIntentId: string
}

export const paymentsApi = {
  async createPaymentIntent(bookingId: number): Promise<PaymentIntentResponse> {
    const { data } = await apiClient.post<PaymentIntentResponse>('/payments/stripe/create-intent', {
      bookingId,
    })
    return data
  },

  async simulateStripeSuccessWebhook(paymentIntentId: string): Promise<void> {
    await apiClient.post(
      '/payments/stripe/webhook',
      {
        type: 'payment_intent.succeeded',
        data: { object: { id: paymentIntentId } },
      },
      {
        headers: { 'Stripe-Signature': 'mock_local_signature' },
      },
    )
  },
}