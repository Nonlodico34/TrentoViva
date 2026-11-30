import L from 'leaflet'
import { MapContainer, Marker, TileLayer } from 'react-leaflet'
import type { EventResponse, SpaceResponse } from '../../api/types'

export type MapPinItem =
  | { kind: 'EVENT'; data: EventResponse }
  | { kind: 'SPACE'; data: SpaceResponse }

interface TrentoMapProps {
  items: MapPinItem[]
  onSelect: (item: MapPinItem) => void
}

const TRENTO_CENTER: [number, number] = [46.0679, 11.1211]

const eventIcon = L.divIcon({
  className: '',
  html: '<div class="tv-pin-badge pin-event"><i class="bi bi-shop-window"></i></div>',
  iconSize: [34, 34],
  iconAnchor: [17, 34],
})

const spaceIcon = L.divIcon({
  className: '',
  html: '<div class="tv-pin-badge pin-space"><i class="bi bi-building"></i></div>',
  iconSize: [34, 34],
  iconAnchor: [17, 34],
})

export function TrentoMap({ items, onSelect }: TrentoMapProps) {
  return (
    <MapContainer
      center={TRENTO_CENTER}
      zoom={15}
      style={{ height: '100%', width: '100%' }}
      zoomControl={false}
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        url="https://{s}.basemaps.cartocdn.com/light_all/{z}/{x}/{y}{r}.png"
      />
      {items.map((item) => {
        const key = `${item.kind}-${item.data.id}`
        return (
          <Marker
            key={key}
            position={[item.data.latitude, item.data.longitude]}
            icon={item.kind === 'EVENT' ? eventIcon : spaceIcon}
            eventHandlers={{
              click: () => onSelect(item),
            }}
          />
        )
      })}
    </MapContainer>
  )
}