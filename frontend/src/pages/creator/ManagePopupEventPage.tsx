import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { eventsApi } from '../../api/events.api'
import type { EventCategory, EventResponse } from '../../api/types'
import { StandardLayout } from '../../components/layout/StandardLayout'
import { useToast } from '../../context/context-defs'

export function ManagePopupEventPage() {
  const { id } = useParams<{ id: string }>()
  const bookingId = Number(id)
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [existingEvent, setExistingEvent] = useState<EventResponse | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const [title, setTitle] = useState('')
  const [category, setCategory] = useState<EventCategory>('POPUP_SHOP')
  const [openingHours, setOpeningHours] = useState('10:00 - 20:00')
  const [description, setDescription] = useState('')
  const [coverImageUrl, setCoverImageUrl] = useState('')

  useEffect(() => {
    if (!bookingId) return
    eventsApi
      .listActiveEvents()
      .then((all) => {
        const match = all.find((e) => e.bookingId === bookingId) ?? null
        if (match) {
          setExistingEvent(match)
          setTitle(match.title)
          setCategory(match.category)
          setOpeningHours(match.openingHours)
          setDescription(match.description)
          setCoverImageUrl(match.coverImageUrl ?? '')
        }
      })
      .finally(() => setLoading(false))
  }, [bookingId])

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setSaving(true)
    try {
      const payload = {
        bookingId,
        title,
        category,
        openingHours,
        description,
        coverImageUrl: coverImageUrl || undefined,
      }
      if (existingEvent) {
        const updated = await eventsApi.updateEvent(existingEvent.id, payload)
        setExistingEvent(updated)
        showToast('Scheda Pop-up Store aggiornata!', 'success')
      } else {
        const created = await eventsApi.createEvent(payload)
        setExistingEvent(created)
        showToast('Pop-up Store pubblicato sulla mappa di Trento!', 'success')
      }
      navigate('/creator/bookings')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSaving(false)
    }
  }

  return (
    <StandardLayout>
      <div className="row justify-content-center">
        <div className="col-lg-8">
          <div className="d-flex justify-content-between align-items-center mb-3">
            <h1 className="h3 fw-bold mb-0">
              {existingEvent ? 'Modifica Scheda Pop-up Store' : 'Pubblica Pop-up Store sulla Mappa'}
            </h1>
            <Link to="/creator/bookings" className="btn btn-outline-secondary btn-sm">
              Torna alle prenotazioni
            </Link>
          </div>

          {loading ? (
            <div className="text-center py-5">
              <div className="spinner-border text-primary" />
            </div>
          ) : (
            <div className="tv-card p-4 p-md-5">
              <form onSubmit={handleSubmit}>
                <div className="mb-3">
                  <label className="form-label fw-medium">Nome Pop-up Store / Evento *</label>
                  <input
                    type="text"
                    className="form-control"
                    placeholder="Es. Artigianato Dolomitico Pop-up"
                    value={title}
                    onChange={(e) => setTitle(e.target.value)}
                    required
                  />
                </div>

                <div className="row g-3 mb-3">
                  <div className="col-md-6">
                    <label className="form-label fw-medium">Categoria *</label>
                    <select
                      className="form-select"
                      value={category}
                      onChange={(e) => setCategory(e.target.value as EventCategory)}
                    >
                      <option value="POPUP_SHOP">Pop-up Store</option>
                      <option value="EXHIBITION">Mostra / Esposizione</option>
                      <option value="WORKSHOP">Workshop / Laboratorio</option>
                      <option value="TASTING">Degustazione Prodotti Locali</option>
                      <option value="SOCIAL_EVENT">Evento Sociale / Culturale</option>
                      <option value="OTHER">Altro</option>
                    </select>
                  </div>

                  <div className="col-md-6">
                    <label className="form-label fw-medium">Orari di apertura al pubblico *</label>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="Es. 10:00 - 20:00"
                      value={openingHours}
                      onChange={(e) => setOpeningHours(e.target.value)}
                      required
                    />
                  </div>
                </div>

                <div className="mb-3">
                  <label className="form-label fw-medium">Descrizione dell&apos;iniziativa *</label>
                  <textarea
                    className="form-control"
                    rows={4}
                    placeholder="Racconta ai cittadini di Trento cosa troveranno nel tuo spazio temporaneo..."
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    required
                  />
                </div>

                <div className="mb-4">
                  <label className="form-label fw-medium">URL Immagine di copertina (opzionale)</label>
                  <input
                    type="url"
                    className="form-control"
                    placeholder="https://..."
                    value={coverImageUrl}
                    onChange={(e) => setCoverImageUrl(e.target.value)}
                  />
                </div>

                <button type="submit" className="btn btn-primary px-4 py-2 fw-semibold" disabled={saving}>
                  {saving
                    ? 'Pubblicazione...'
                    : existingEvent
                      ? 'Salva modifiche'
                      : 'Pubblica sulla mappa'}
                </button>
              </form>
            </div>
          )}
        </div>
      </div>
    </StandardLayout>
  )
}