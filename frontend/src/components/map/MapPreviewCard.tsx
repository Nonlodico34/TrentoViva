import { Link } from 'react-router-dom'
import { StarRating } from '../common/StarRating'
import type { MapPinItem } from './TrentoMap'

interface MapPreviewCardProps {
  item: MapPinItem
  onClose: () => void
}

export function MapPreviewCard({ item, onClose }: MapPreviewCardProps) {
  if (item.kind === 'EVENT') {
    const ev = item.data
    return (
      <div className="tv-card p-3 tv-map-preview-card shadow-lg">
        <div className="d-flex gap-3 align-items-center">
          <div
            className="rounded-3 bg-light d-flex align-items-center justify-content-center flex-shrink-0 overflow-hidden"
            style={{ width: 92, height: 92 }}
          >
            {ev.coverImageUrl ? (
              <img src={ev.coverImageUrl} alt={ev.title} className="w-100 h-100 object-fit-cover" />
            ) : (
              <i className="bi bi-shop-window fs-1 text-primary" />
            )}
          </div>
          <div className="flex-grow-1 min-w-0">
            <div className="d-flex justify-content-between align-items-center mb-1">
              <span className="badge bg-primary text-uppercase" style={{ fontSize: '0.68rem' }}>
                {ev.category.replace('_', ' ')}
              </span>
              <button
                type="button"
                className="btn-close btn-sm"
                aria-label="Chiudi anteprima"
                onClick={onClose}
              />
            </div>
            <h3 className="h6 fw-bold mb-1 text-truncate">{ev.title}</h3>
            <p className="text-secondary small mb-2 text-truncate">
              Orari: {ev.openingHours} &bull; {ev.address}
            </p>
            <Link to={`/events/${ev.id}`} className="btn btn-primary btn-sm w-100 rounded-pill">
              Scopri di più
            </Link>
          </div>
        </div>
      </div>
    )
  }

  const sp = item.data
  const firstPhoto = sp.media?.find((m) => m.mediaType === 'PHOTO')?.fileUrl

  return (
    <div className="tv-card p-3 tv-map-preview-card shadow-lg">
      <div className="d-flex gap-3 align-items-center">
        <div
          className="rounded-3 bg-light d-flex align-items-center justify-content-center flex-shrink-0 overflow-hidden"
          style={{ width: 92, height: 92 }}
        >
          {firstPhoto ? (
            <img src={firstPhoto} alt={sp.title} className="w-100 h-100 object-fit-cover" />
          ) : (
            <i className="bi bi-building fs-1 text-success" />
          )}
        </div>
        <div className="flex-grow-1 min-w-0">
          <div className="d-flex justify-content-between align-items-center mb-1">
            <span className="badge bg-success-subtle text-success" style={{ fontSize: '0.68rem' }}>
              LOCALE SFITTO &bull; {sp.areaSqm} mq
            </span>
            <div className="d-flex align-items-center gap-2">
              <StarRating rating={sp.averageRating} />
              <button
                type="button"
                className="btn-close btn-sm"
                aria-label="Chiudi anteprima"
                onClick={onClose}
              />
            </div>
          </div>
          <h3 className="h6 fw-bold mb-1 text-truncate">{sp.title}</h3>
          <p className="text-secondary small mb-2 text-truncate">
            {sp.address} &bull; <strong>&euro;{sp.dailyPrice.toFixed(0)}/giorno</strong>
          </p>
          <Link to={`/spaces/${sp.id}`} className="btn btn-primary btn-sm w-100 rounded-pill">
            Dettagli e Prenotazione Flash
          </Link>
        </div>
      </div>
    </div>
  )
}