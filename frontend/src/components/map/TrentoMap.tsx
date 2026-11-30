import L from 'leaflet'
import { useEffect } from 'react'
import { MapContainer, Marker, TileLayer, useMap } from 'react-leaflet'
import type { EventResponse, SpaceResponse } from '../../api/types'

export type MapPinItem =
  | { kind: 'EVENT'; data: EventResponse }
  | { kind: 'SPACE'; data: SpaceResponse }

interface TrentoMapProps {
  items: MapPinItem[]
  onSelect: (item: MapPinItem) => void
  center?: [number, number]
  zoom?: number
}

const TRENTO_CENTER: [number, number] = [46.0679, 11.1211]

const CARTO_API_KEY = import.meta.env.VITE_CARTO_API_KEY as string | undefined
const TILE_URL = CARTO_API_KEY
  ? `https://basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png?key=${encodeURIComponent(CARTO_API_KEY)}`
  : 'https://basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png'

function createPinIcon(kind: 'EVENT' | 'SPACE'): L.DivIcon {
  const isEvent = kind === 'EVENT'
  const bg = isEvent ? '#FF5722' : '#37474F'
  const glyph = isEvent ? 'bi-stars' : 'bi-shop-window'
  return L.divIcon({
    className: 'tv-custom-leaflet-pin',
    html: `<div style="
      width:36px;height:36px;border-radius:50%;
      background:${bg};color:#fff;
      display:flex;align-items:center;justify-content:center;
      border:3px solid #fff;box-shadow:0 4px 12px rgba(0,0,0,0.28);
      font-size:15px;">
      <i class="bi ${glyph}"></i>
    </div>`,
    iconSize: [36, 36],
    iconAnchor: [18, 18],
  })
}

const eventIcon = createPinIcon('EVENT')
const spaceIcon = createPinIcon('SPACE')

function RecenterHelper({ center }: { center: [number, number] }) {
  const map = useMap()
  useEffect(() => {
    map.setView(center)
  }, [center, map])
  return null
}

export function TrentoMap({ items, onSelect, center = TRENTO_CENTER, zoom = 14 }: TrentoMapProps) {
  const validItems = items.filter(
    (item) =>
      item?.data != null &&
      typeof item.data.id === 'number' &&
      Number.isFinite(item.data.latitude) &&
      Number.isFinite(item.data.longitude),
  )

  return (
    <MapContainer
      center={center}
      zoom={zoom}
      className="w-100 h-100"
      zoomControl={false}
      scrollWheelZoom
    >
      <RecenterHelper center={center} />
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors &copy; <a href="https://carto.com/attributions">CARTO</a>'
        url={TILE_URL}
      />
      {validItems.map((item) => (
        <Marker
          key={`${item.kind}-${item.data.id}`}
          position={[item.data.latitude, item.data.longitude]}
          icon={item.kind === 'EVENT' ? eventIcon : spaceIcon}
          eventHandlers={{
            click: () => onSelect(item),
          }}
        />
      ))}
    </MapContainer>
  )
}