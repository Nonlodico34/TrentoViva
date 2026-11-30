import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { bookingsApi, type ContractPreviewResponse } from '../../api/bookings.api'
import { extractApiError } from '../../api/client'
import { paymentsApi } from '../../api/payments.api'
import { spacesApi } from '../../api/spaces.api'
import type { BookingResponse, SpaceResponse } from '../../api/types'
import { BookingStatusBadge } from '../../components/common/StatusBadge'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useToast } from '../../context/context-defs'

export function BookingCheckoutPage() {
  const { id } = useParams<{ id: string }>()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [booking, setBooking] = useState<BookingResponse | null>(null)
  const [space, setSpace] = useState<SpaceResponse | null>(null)
  const [contract, setContract] = useState<ContractPreviewResponse | null>(null)
  const [loading, setLoading] = useState(true)

  // Contract & OTP state
  const [acceptedTerms, setAcceptedTerms] = useState(false)
  const [otpSent, setOtpSent] = useState(false)
  const [otpCode, setOtpCode] = useState('')
  const [devOtpHint, setDevOtpHint] = useState<string | null>(null)
  const [contractStepBusy, setContractStepBusy] = useState(false)

  // Payment state (PCI-DSS compliant: no card numbers persisted in state/DB)
  const [paying, setPaying] = useState(false)

  useEffect(() => {
    if (!id) return
    const bookingId = Number(id)

    Promise.all([
      bookingsApi.getBookingById(bookingId),
      bookingsApi.getContractPreview(bookingId),
    ])
      .then(async ([bk, ctr]) => {
        setBooking(bk)
        setContract(ctr)
        if (ctr.isAccepted) setAcceptedTerms(true)
        const sp = await spacesApi.getSpaceById(bk.spaceId).catch(() => null)
        setSpace(sp)
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  const handleRequestOtp = async () => {
    if (!booking) return
    setContractStepBusy(true)
    try {
      const res = await bookingsApi.requestContractOtp(booking.id)
      setOtpSent(true)
      if (res.devOtpCode) {
        setDevOtpHint(res.devOtpCode)
        setOtpCode(res.devOtpCode)
      }
      showToast(res.message || 'Codice OTP inviato!', 'info')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setContractStepBusy(false)
    }
  }

  const handleSignContract = async () => {
    if (!booking || !acceptedTerms) return
    setContractStepBusy(true)
    try {
      await bookingsApi.acceptContract(booking.id, otpCode)
      const updated = await bookingsApi.getBookingById(booking.id)
      setBooking(updated)
      setContract((prev) => (prev ? { ...prev, isAccepted: true } : prev))
      showToast('Contratto firmato elettronicamente con OTP!', 'success')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setContractStepBusy(false)
    }
  }

  const handlePayNow = async () => {
    if (!booking) return
    setPaying(true)
    try {
      const intent = await paymentsApi.createPaymentIntent(booking.id)
      // In local/sandbox mode trigger confirmation webhook so booking moves to PAID immediately
      await paymentsApi.simulateStripeSuccessWebhook(intent.paymentIntentId)
      showToast('Pagamento confermato! Ora puoi pubblicare il tuo Pop-up Store.', 'success')
      navigate('/creator/bookings')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setPaying(false)
    }
  }

  const contractAccepted = Boolean(
    contract?.isAccepted || booking?.status === 'CONTRACT_ACCEPTED' || booking?.status === 'PAID',
  )

  return (
    <StandardLayout>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : !booking ? (
        <div className="tv-card p-4 text-center">Prenotazione non trovata.</div>
      ) : (
        <div className="row g-4">
          {/* Left: Space & Contract Preview */}
          <div className="col-lg-7">
            <div className="tv-card p-4 mb-4">
              <div className="d-flex justify-content-between align-items-center mb-2">
                <span className="text-secondary small fw-semibold">
                  Affitto Flash #{booking.id}
                </span>
                <BookingStatusBadge status={booking.status} />
              </div>
              <h1 className="h4 fw-bold mb-1">
                {space ? space.title : `Locale #${booking.spaceId}`}
              </h1>
              {space && (
                <p className="text-secondary small mb-0">
                  {space.address} &bull; {space.areaSqm} mq &bull; Validato
                </p>
              )}
            </div>

            <div className="tv-card p-4">
              <div className="d-flex justify-content-between align-items-center mb-3">
                <h2 className="h5 fw-bold mb-0">Contratto di Locazione Temporanea</h2>
                {contractAccepted && (
                  <span className="badge bg-success-subtle text-success">
                    <i className="bi bi-patch-check-fill me-1" /> Firmato
                  </span>
                )}
              </div>

              <div
                className="bg-light rounded-3 p-3 small mb-3 border"
                style={{ maxHeight: 260, overflowY: 'auto', whiteSpace: 'pre-line' }}
              >
                {contract?.contractText || 'Bozza contratto in generazione...'}
              </div>

              {!contractAccepted && (
                <>
                  <div className="form-check mb-3">
                    <input
                      id="acceptTermsCheck"
                      type="checkbox"
                      className="form-check-input"
                      checked={acceptedTerms}
                      onChange={(e) => setAcceptedTerms(e.target.checked)}
                    />
                    <label htmlFor="acceptTermsCheck" className="form-check-label small">
                      Dichiaro di aver letto e di accettare integralmente i termini del contratto di
                      affitto temporaneo.
                    </label>
                  </div>

                  {!otpSent ? (
                    <button
                      type="button"
                      className="btn btn-outline-primary btn-sm"
                      disabled={!acceptedTerms || contractStepBusy}
                      onClick={handleRequestOtp}
                    >
                      <i className="bi bi-shield-lock me-1" />
                      {contractStepBusy
                        ? 'Invio codice...'
                        : 'Genera Codice OTP per Firma Elettronica'}
                    </button>
                  ) : (
                    <div className="bg-primary-subtle rounded-3 p-3">
                      <label className="form-label small fw-semibold mb-1">
                        Inserisci il codice OTP a 6 cifre
                      </label>
                      {devOtpHint && (
                        <div className="small text-primary mb-2">
                          Codice sviluppo rilevato: <strong>{devOtpHint}</strong>
                        </div>
                      )}
                      <div className="d-flex gap-2">
                        <input
                          type="text"
                          maxLength={6}
                          className="form-control form-control-sm"
                          style={{ maxWidth: 160 }}
                          placeholder="000000"
                          value={otpCode}
                          onChange={(e) => setOtpCode(e.target.value)}
                        />
                        <button
                          type="button"
                          className="btn btn-primary btn-sm"
                          disabled={otpCode.length < 6 || contractStepBusy}
                          onClick={handleSignContract}
                        >
                          {contractStepBusy ? 'Verifica...' : 'Conferma Firma Contratto'}
                        </button>
                      </div>
                    </div>
                  )}
                </>
              )}
            </div>
          </div>

          {/* Right: Cost Summary & Stripe Payment */}
          <div className="col-lg-5">
            <div className="tv-card p-4 sticky-top" style={{ top: 82 }}>
              <h2 className="h5 fw-bold mb-3">Riepilogo Costi</h2>

              <div className="d-flex justify-content-between small mb-2">
                <span className="text-secondary">Periodo selezionato:</span>
                <span className="fw-medium">
                  {booking.startDate} &rarr; {booking.endDate} ({booking.totalDays} gg)
                </span>
              </div>

              <div className="d-flex justify-content-between small mb-2">
                <span className="text-secondary">Canone base + Fee servizio (10%):</span>
                <span>&euro;{booking.totalChargedAmount.toFixed(2)}</span>
              </div>

              <div className="d-flex justify-content-between align-items-center fw-bold fs-5 border-top pt-3 mb-4">
                <span>Totale da pagare:</span>
                <span className="text-primary">&euro;{booking.totalChargedAmount.toFixed(2)}</span>
              </div>

              <h3 className="h6 fw-bold mb-2">Metodo di Pagamento</h3>
              <div className="border rounded-3 p-3 bg-light mb-3">
                <div className="d-flex align-items-center justify-content-between small text-secondary mb-2">
                  <span>
                    <i className="bi bi-lock-fill text-success me-1" /> Checkout sicuro tramite Stripe
                  </span>
                  <span>PCI-DSS</span>
                </div>
                <div className="small text-secondary">
                  Nessun dato della carta viene memorizzato sui server Trento Viva.
                </div>
              </div>

              {booking.status === 'PAID' ? (
                <div className="d-grid gap-2">
                  <div className="alert alert-success small py-2 mb-2">
                    Prenotazione già saldata!
                  </div>
                  <Link
                    to={`/creator/bookings/${booking.id}/event`}
                    className="btn btn-primary"
                  >
                    Configura scheda Pop-up Store
                  </Link>
                </div>
              ) : (
                <button
                  type="button"
                  className="btn btn-primary w-100 py-2 fw-semibold"
                  disabled={!contractAccepted || paying}
                  onClick={handlePayNow}
                >
                  {paying
                    ? 'Elaborazione pagamento Stripe...'
                    : `Conferma e Paga €${booking.totalChargedAmount.toFixed(2)}`}
                </button>
              )}

              {!contractAccepted && (
                <p className="text-secondary small text-center mt-2 mb-0">
                  Firma prima il contratto con codice OTP per abilitare il pagamento.
                </p>
              )}
            </div>
          </div>
        </div>
      )}
    </StandardLayout>
  )
}