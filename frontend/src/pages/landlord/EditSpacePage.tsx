import { useEffect, useState, type FormEvent } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { extractApiError } from '../../api/client'
import { spacesApi } from '../../api/spaces.api'
import type { SpaceCategory } from '../../api/types'
import { SidebarLayout } from '../../components/layout/SidebarLayout'
import { useToast } from '../../context/context-defs'
import { LANDLORD_NAV_ITEMS } from './landlord-nav'

export function EditSpacePage() {
  const { id } = useParams<{ id: string }>()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  const [title, setTitle] = useState('')
  const [address, setAddress] = useState('')
  const [neighborhood, setNeighborhood] = useState('')
  const [areaSqm, setAreaSqm] = useState('')
  const [dailyPrice, setDailyPrice] = useState('')
  const [category, setCategory] = useState<SpaceCategory>('C1')
  const [description, setDescription] = useState('')
  const [latitude, setLatitude] = useState('46.0679')
  const [longitude, setLongitude] = useState('11.1211')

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
      })
      .catch((err) => showToast(extractApiError(err), 'danger'))
      .finally(() => setLoading(false))
  }, [id, showToast])

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    if (!id) return
    setSaving(true)
    try {
      await spacesApi.updateSpace(Number(id), {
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
      showToast('Modifiche salvate con successo.', 'success')
      navigate('/landlord/spaces')
    } catch (err) {
      showToast(extractApiError(err), 'danger')
    } finally {
      setSaving(false)
    }
  }

  return (
    <SidebarLayout title="Modifica Locale" navItems={LANDLORD_NAV_ITEMS}>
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

            <button type="submit" className="btn btn-primary px-4" disabled={saving}>
              {saving ? 'Salvataggio...' : 'Aggiorna locale'}
            </button>
          </form>
        </div>
      )}
    </SidebarLayout>
  )
}