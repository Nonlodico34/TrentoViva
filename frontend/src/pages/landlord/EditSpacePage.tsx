import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { spacesApi } from '../../api/spaces.api'
import type { SpaceCategory, SpaceMediaItem } from '../../api/types'
import { MediaDropzone, type StagedMediaFile } from '../../components/forms/MediaDropzone'
import { useToast } from '../../context/context-defs'

export function EditSpacePage() {
  const { id } = useParams<{ id: string }>()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [deletingMediaId, setDeletingMediaId] = useState<number | null>(null)

  const [title, setTitle] = useState('')
  const [address, setAddress] = useState('')
  const [neighborhood, setNeighborhood] = useState('')
  const [areaSqm, setAreaSqm] = useState('')
  const [dailyPrice, setDailyPrice] = useState('')
  const [category, setCategory] = useState<SpaceCategory>('C1')
  const [description, setDescription] = useState('')
  const [latitude, setLatitude] = useState('46.0679')
  const [longitude, setLongitude] = useState('11.1211')

  const [existingMedia, setExistingMedia] = useState<SpaceMediaItem[]>([])
  const [stagedPhotos, setStagedPhotos] = useState<StagedMediaFile[]>([])
  const [stagedFloorplans, setStagedFloorplans] = useState<StagedMediaFile[]>([])

  useEffect(() => {
    if (!id) return
    spacesApi
      .getSpaceById(Number(id))
      .then((sp) => {
        setTitle(sp.title)
        setAddress(sp.address)
        setNeighborhood(sp.neighborhood ?? '')
        setAreaSqm(String(sp.areaSqm))
        setDailyPrice(String(sp.dailyPrice))
        setCategory(sp.category)
        setDescription(sp.description)
        setLatitude(String(sp.latitude))
        setLongitude(String(sp.longitude))
        setExistingMedia(sp.media ?? [])
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  const handleDeleteExistingMedia = async (mediaId: number) => {
    if (!id) return
    setDeletingMediaId(mediaId)
    try {
      await spacesApi.deleteMedia(Number(id), mediaId)
      setExistingMedia((prev) => prev.filter((m) => m.id !== mediaId))
      showToast('File rimosso dal locale.', 'info')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setDeletingMediaId(null)
    }
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!id) return
    const spaceId = Number(id)
    setSaving(true)
    try {
      await spacesApi.updateSpace(spaceId, {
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
        await spacesApi.uploadMedia(spaceId, item.file, item.mediaType)
      }

      showToast('Modifiche salvate con successo.', 'success')
      navigate('/landlord/spaces')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSaving(false)
    }
  }

  const existingPhotos = existingMedia.filter((m) => m.mediaType === 'PHOTO')
  const existingDocs = existingMedia.filter((m) => m.mediaType === 'FLOORPLAN_DOC')

  return (
    <>
      <h1 className="h3 fw-bold mb-4">Modifica Locale</h1>
      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" />
        </div>
      ) : (
        <div className="tv-card p-4 p-md-5" style={{ maxWidth: 820 }}>
          <form onSubmit={handleSubmit}>
            <div className="mb-3">
              <label className="form-label fw-medium">Titolo annuncio *</label>
              <input
                type="text"
                className="form-control"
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
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  required
                />
              </div>
              <div className="col-md-4">
                <label className="form-label fw-medium">Quartiere</label>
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

            <div className="mb-4">
              <label className="form-label fw-medium">Descrizione *</label>
              <textarea
                className="form-control"
                rows={3}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                required
              />
            </div>

            <div className="mb-4">
              <label className="form-label fw-semibold d-flex align-items-center gap-2">
                <i className="bi bi-camera text-primary" /> Galleria Fotografica ({existingPhotos.length + stagedPhotos.length}/10)
              </label>

              {existingPhotos.length > 0 && (
                <div className="row g-2 mb-3">
                  {existingPhotos.map((photo, idx) => (
                    <div className="col-4 col-md-3" key={photo.id}>
                      <div className="position-relative border rounded-3 overflow-hidden bg-light">
                        <img
                          src={photo.fileUrl}
                          alt={`Foto ${idx + 1}`}
                          className="w-100 object-fit-cover"
                          style={{ height: 96 }}
                        />
                        <button
                          type="button"
                          className="btn btn-danger btn-sm position-absolute top-0 end-0 m-1 py-0 px-1"
                          title="Elimina foto"
                          disabled={deletingMediaId === photo.id}
                          onClick={() => handleDeleteExistingMedia(photo.id)}
                        >
                          <i className="bi bi-trash" />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              <MediaDropzone
                mode="PHOTO"
                existingCount={existingPhotos.length}
                files={stagedPhotos}
                onChange={setStagedPhotos}
                onError={(msg) => showToast(msg, 'warning')}
              />
            </div>

            <div className="mb-4">
              <label className="form-label fw-semibold d-flex align-items-center gap-2">
                <i className="bi bi-file-earmark-ruled text-secondary" /> Planimetrie e Documentazione Tecnica ({existingDocs.length + stagedFloorplans.length}/10)
              </label>

              {existingDocs.length > 0 && (
                <div className="d-flex flex-wrap gap-2 mb-3">
                  {existingDocs.map((doc, idx) => (
                    <div
                      key={doc.id}
                      className="btn-group btn-group-sm"
                      role="group"
                    >
                      <a
                        href={doc.fileUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="btn btn-outline-secondary"
                      >
                        <i className="bi bi-file-earmark-pdf text-danger me-1" /> Planimetria #{idx + 1}
                      </a>
                      <button
                        type="button"
                        className="btn btn-outline-danger"
                        title="Elimina planimetria"
                        disabled={deletingMediaId === doc.id}
                        onClick={() => handleDeleteExistingMedia(doc.id)}
                      >
                        <i className="bi bi-trash" />
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <MediaDropzone
                mode="FLOORPLAN_DOC"
                existingCount={existingDocs.length}
                files={stagedFloorplans}
                onChange={setStagedFloorplans}
                onError={(msg) => showToast(msg, 'warning')}
              />
            </div>

            <div className="d-flex justify-content-end">
              <button type="submit" className="btn btn-primary px-4 fw-semibold" disabled={saving}>
                {saving ? 'Salvataggio...' : 'Aggiorna locale'}
              </button>
            </div>
          </form>
        </div>
      )}
    </>
  )
}