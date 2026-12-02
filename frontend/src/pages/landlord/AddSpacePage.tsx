import { useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { spacesApi } from '../../api/spaces.api'
import type { SpaceCategory } from '../../api/types'
import { MediaDropzone, type StagedMediaFile } from '../../components/forms/MediaDropzone'
import { useToast } from '../../context/context-defs'

export function AddSpacePage() {
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [title, setTitle] = useState('')
  const [address, setAddress] = useState('')
  const [neighborhood, setNeighborhood] = useState('Centro Storico')
  const [areaSqm, setAreaSqm] = useState('')
  const [dailyPrice, setDailyPrice] = useState('')
  const [category, setCategory] = useState<SpaceCategory>('C1')
  const [description, setDescription] = useState('')
  const [latitude, setLatitude] = useState('46.0679')
  const [longitude, setLongitude] = useState('11.1211')
  const [stagedPhotos, setStagedPhotos] = useState<StagedMediaFile[]>([])
  const [stagedFloorplans, setStagedFloorplans] = useState<StagedMediaFile[]>([])
  const [submitting, setSubmitting] = useState(false)

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      const created = await spacesApi.createSpace({
        title,
        address,
        neighborhood: neighborhood || undefined,
        areaSqm: Number(areaSqm),
        dailyPrice: Number(dailyPrice),
        category,
        description,
        latitude: Number(latitude),
        longitude: Number(longitude),
      })

      for (const item of [...stagedPhotos, ...stagedFloorplans]) {
        await spacesApi.uploadMedia(created.id, item.file, item.mediaType)
      }

      showToast(
        'Locale salvato e inviato per validazione! Sarà visibile dopo approvazione Admin.',
        'success',
      )
      navigate('/landlord/spaces')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <>
      <h1 className="h3 fw-bold mb-4">Inserisci Nuovo Locale Sfitto</h1>
      <div className="tv-card p-4 p-md-5" style={{ maxWidth: 820 }}>
        <form onSubmit={handleSubmit}>
          <div className="mb-3">
            <label className="form-label fw-medium">Titolo annuncio *</label>
            <input
              type="text"
              className="form-control"
              placeholder="Es. Locale Commerciale — Via Belenzani, Trento"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
            />
          </div>

          <div className="row g-3 mb-3">
            <div className="col-md-8">
              <label className="form-label fw-medium">Indirizzo *</label>
              <input
                type="text"
                className="form-control"
                placeholder="Via Belenzani 12, Trento"
                value={address}
                onChange={(e) => setAddress(e.target.value)}
                required
              />
            </div>
            <div className="col-md-4">
              <label className="form-label fw-medium">Quartiere / Zona</label>
              <input
                type="text"
                className="form-control"
                value={neighborhood}
                onChange={(e) => setNeighborhood(e.target.value)}
              />
            </div>
          </div>

          <div className="row g-3 mb-3">
            <div className="col-md-4">
              <label className="form-label fw-medium">Metratura (mq) *</label>
              <input
                type="number"
                min="1"
                step="0.5"
                className="form-control"
                value={areaSqm}
                onChange={(e) => setAreaSqm(e.target.value)}
                required
              />
            </div>
            <div className="col-md-4">
              <label className="form-label fw-medium">Tariffa giornaliera (&euro;) *</label>
              <input
                type="number"
                min="1"
                step="0.5"
                className="form-control"
                value={dailyPrice}
                onChange={(e) => setDailyPrice(e.target.value)}
                required
              />
            </div>
            <div className="col-md-4">
              <label className="form-label fw-medium">Categoria *</label>
              <select
                className="form-select"
                value={category}
                onChange={(e) => setCategory(e.target.value as SpaceCategory)}
              >
                <option value="C1">C1 — Negozio / Bottega</option>
                <option value="C2">C2 — Magazzino / Deposito</option>
                <option value="C3">C3 — Laboratorio</option>
                <option value="A10">A10 — Ufficio / Studio</option>
              </select>
            </div>
          </div>

          <div className="row g-3 mb-3">
            <div className="col-md-6">
              <label className="form-label fw-medium">Latitudine *</label>
              <input
                type="number"
                step="any"
                className="form-control"
                value={latitude}
                onChange={(e) => setLatitude(e.target.value)}
                required
              />
            </div>
            <div className="col-md-6">
              <label className="form-label fw-medium">Longitudine *</label>
              <input
                type="number"
                step="any"
                className="form-control"
                value={longitude}
                onChange={(e) => setLongitude(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="mb-4">
            <label className="form-label fw-medium">Descrizione spazio e dotazioni *</label>
            <textarea
              className="form-control"
              rows={3}
              placeholder="Descrivi vetrine, impianti, accessibilità e idoneità per pop-up store..."
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              required
            />
          </div>

          <div className="mb-4">
            <label className="form-label fw-semibold d-flex align-items-center gap-2">
              <i className="bi bi-camera text-primary" /> Galleria Fotografica
            </label>
            <MediaDropzone
              mode="PHOTO"
              files={stagedPhotos}
              onChange={setStagedPhotos}
              onError={(msg) => showToast(msg, 'warning')}
            />
          </div>

          <div className="mb-4">
            <label className="form-label fw-semibold d-flex align-items-center gap-2">
              <i className="bi bi-file-earmark-ruled text-secondary" /> Planimetrie e Documentazione Tecnica
            </label>
            <MediaDropzone
              mode="FLOORPLAN_DOC"
              files={stagedFloorplans}
              onChange={setStagedFloorplans}
              onError={(msg) => showToast(msg, 'warning')}
            />
          </div>

          <div className="d-flex justify-content-end">
            <button type="submit" className="btn btn-primary px-4 py-2 fw-semibold" disabled={submitting}>
              {submitting ? 'Salvataggio e caricamento file...' : 'Salva e invia per validazione'}
            </button>
          </div>
        </form>
      </div>
    </>
  )
}