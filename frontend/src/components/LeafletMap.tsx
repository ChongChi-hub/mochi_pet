import { useEffect, useRef, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import { MapPin, Search } from 'lucide-react'

export type LeafletMarkerKind = 'branch' | 'customer' | 'shipper'

export interface LeafletMapMarker {
  id: string
  lat: number
  lng: number
  label: string
  kind: LeafletMarkerKind
}

export interface LeafletMapProps {
  center?: [number, number]
  zoom?: number
  markers?: LeafletMapMarker[]
  polylines?: Array<[number, number][]>
  interactivePick?: boolean
  onPickLocation?: (lat: number, lng: number, resolvedAddress?: string) => void
  showAddressSearch?: boolean
  heightClassName?: string
  testId?: string
}

interface NominatimResult {
  place_id: number
  display_name: string
  lat: string
  lon: string
}

const DEFAULT_CENTER: [number, number] = [10.7769, 106.7009]
const DEFAULT_ZOOM = 13

const MARKER_STYLES: Record<
  LeafletMarkerKind,
  { bg: string; ring: string; shortText: string; title: string }
> = {
  branch: {
    bg: '#0e7c7b',
    ring: '#ddf1ee',
    shortText: 'CH',
    title: 'Cửa hàng',
  },
  customer: {
    bg: '#ff7a59',
    ring: '#fff0eb',
    shortText: 'KH',
    title: 'Khách hàng',
  },
  shipper: {
    bg: '#12303a',
    ring: '#ffc857',
    shortText: 'SP',
    title: 'Shipper',
  },
}

function createBadgeIcon(kind: LeafletMarkerKind, label: string): L.DivIcon {
  const style = MARKER_STYLES[kind]
  const wrapper = document.createElement('div')
  wrapper.style.display = 'flex'
  wrapper.style.alignItems = 'center'
  wrapper.style.justifyContent = 'center'
  wrapper.style.width = '34px'
  wrapper.style.height = '34px'
  wrapper.style.borderRadius = '9999px'
  wrapper.style.backgroundColor = style.bg
  wrapper.style.border = `3px solid ${style.ring}`
  wrapper.style.color = kind === 'shipper' ? '#ffc857' : '#ffffff'
  wrapper.style.fontWeight = '700'
  wrapper.style.fontSize = '11px'
  wrapper.style.boxShadow = '0 6px 16px rgba(18, 48, 58, 0.28)'
  wrapper.setAttribute('aria-label', label)
  wrapper.textContent = style.shortText

  return L.divIcon({
    html: wrapper,
    className: 'mochi-leaflet-pin',
    iconSize: [34, 34],
    iconAnchor: [17, 17],
    popupAnchor: [0, -16],
  })
}

function createSafeTextNode(tagName: 'div' | 'span', text: string): HTMLElement {
  const el = document.createElement(tagName)
  el.textContent = text
  return el
}

/**
 * Reusable OpenStreetMap + Leaflet map component with role-coded pins,
 * optional Nominatim address search, and interactive coordinate picking.
 */
export function LeafletMap({
  center = DEFAULT_CENTER,
  zoom = DEFAULT_ZOOM,
  markers = [],
  polylines = [],
  interactivePick = false,
  onPickLocation,
  showAddressSearch = false,
  heightClassName = 'h-72',
  testId = 'leaflet-map',
}: LeafletMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null)
  const mapRef = useRef<L.Map | null>(null)
  const layerGroupRef = useRef<L.LayerGroup | null>(null)
  const onPickLocationRef = useRef(onPickLocation)
  onPickLocationRef.current = onPickLocation

  const interactivePickRef = useRef(interactivePick)
  interactivePickRef.current = interactivePick

  const [searchQuery, setSearchQuery] = useState('')
  const [searching, setSearching] = useState(false)
  const [searchError, setSearchError] = useState<string | null>(null)
  const [searchResults, setSearchResults] = useState<NominatimResult[]>([])

  const centerLat = center[0]
  const centerLng = center[1]

  useEffect(() => {
    const container = containerRef.current
    if (!container) {
      return
    }

    let map: L.Map | null = null
    try {
      map = L.map(container, {
        center: [centerLat, centerLng],
        zoom,
        zoomControl: true,
      })

      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors',
        maxZoom: 19,
      }).addTo(map)

      const layerGroup = L.layerGroup().addTo(map)
      mapRef.current = map
      layerGroupRef.current = layerGroup

      map.on('click', (event: L.LeafletMouseEvent) => {
        if (!interactivePickRef.current || !onPickLocationRef.current) {
          return
        }
        const lat = Number(event.latlng.lat.toFixed(6))
        const lng = Number(event.latlng.lng.toFixed(6))
        onPickLocationRef.current(lat, lng)
      })
    } catch {
      mapRef.current = null
      layerGroupRef.current = null
    }

    return () => {
      if (map) {
        try {
          map.remove()
        } catch {
          // Ignore teardown errors in headless/jsdom environments
        }
      }
      mapRef.current = null
      layerGroupRef.current = null
    }
    // Initialize map once per container mount; center/zoom updates happen below.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [])

  useEffect(() => {
    const map = mapRef.current
    if (!map) {
      return
    }
    try {
      map.setView([centerLat, centerLng], zoom)
    } catch {
      // Ignore view sync errors in jsdom
    }
  }, [centerLat, centerLng, zoom])

  const markersSignature = JSON.stringify(markers)
  const polylinesSignature = JSON.stringify(polylines)

  useEffect(() => {
    const map = mapRef.current
    const layerGroup = layerGroupRef.current
    if (!map || !layerGroup) {
      return
    }

    try {
      layerGroup.clearLayers()

      const pointsForBounds: L.LatLngTuple[] = []

      for (const item of markers) {
        if (!Number.isFinite(item.lat) || !Number.isFinite(item.lng)) {
          continue
        }
        const leafletMarker = L.marker([item.lat, item.lng], {
          icon: createBadgeIcon(item.kind, item.label),
        })
        const popupEl = createSafeTextNode('div', item.label)
        popupEl.style.fontSize = '12px'
        popupEl.style.fontWeight = '600'
        popupEl.style.color = '#12303a'
        leafletMarker.bindPopup(popupEl)
        leafletMarker.addTo(layerGroup)
        pointsForBounds.push([item.lat, item.lng])
      }

      for (const line of polylines) {
        const validPoints = line.filter(
          (pt) => Number.isFinite(pt[0]) && Number.isFinite(pt[1]),
        )
        if (validPoints.length < 2) {
          continue
        }
        L.polyline(validPoints, {
          color: '#0e7c7b',
          weight: 4,
          opacity: 0.85,
          dashArray: '6 6',
        }).addTo(layerGroup)
        for (const pt of validPoints) {
          pointsForBounds.push(pt)
        }
      }

      if (pointsForBounds.length >= 2) {
        map.fitBounds(pointsForBounds, { padding: [28, 28], maxZoom: 15 })
      }
    } catch {
      // Ignore Leaflet SVG/layout errors in jsdom test environments
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [markersSignature, polylinesSignature])

  async function handleSearch() {
    const trimmed = searchQuery.trim()
    if (!trimmed) {
      setSearchError('Vui lòng nhập địa chỉ cần tìm.')
      setSearchResults([])
      return
    }

    setSearching(true)
    setSearchError(null)
    try {
      const url = `https://nominatim.openstreetmap.org/search?format=json&limit=5&countrycodes=vn&q=${encodeURIComponent(trimmed)}`
      const response = await fetch(url, {
        headers: {
          Accept: 'application/json',
        },
      })
      if (!response.ok) {
        throw new Error('Nominatim search failed')
      }
      const data = (await response.json()) as NominatimResult[]
      setSearchResults(data)
      if (data.length === 0) {
        setSearchError('Không tìm thấy địa chỉ phù hợp trên bản đồ.')
      }
    } catch {
      setSearchResults([])
      setSearchError('Không thể tra cứu địa chỉ lúc này. Bạn có thể chọn trực tiếp trên bản đồ.')
    } finally {
      setSearching(false)
    }
  }

  function handleSelectResult(result: NominatimResult) {
    const lat = Number(Number(result.lat).toFixed(6))
    const lng = Number(Number(result.lon).toFixed(6))
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) {
      return
    }
    try {
      mapRef.current?.setView([lat, lng], 16)
    } catch {
      // Ignore in jsdom
    }
    setSearchResults([])
    setSearchError(null)
    onPickLocation?.(lat, lng, result.display_name)
  }

  return (
    <div data-testid={testId} className="space-y-2.5">
      {showAddressSearch && (
        <div className="space-y-2">
          <div className="flex flex-col gap-2 sm:flex-row">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[var(--color-ink-muted)]" />
              <input
                type="text"
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault()
                    void handleSearch()
                  }
                }}
                placeholder="Nhập địa chỉ tại Việt Nam (VD: 123 Nguyễn Huệ, Quận 1, TP.HCM)"
                aria-label="Tìm địa chỉ trên bản đồ"
                className="w-full rounded-xl border border-[#12303A]/15 bg-white py-2 pr-3 pl-9 text-sm text-[var(--color-ink)] outline-none focus:border-[var(--color-primary)]"
              />
            </div>
            <button
              type="button"
              onClick={() => void handleSearch()}
              disabled={searching}
              className="btn-press inline-flex items-center justify-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-4 py-2 text-sm font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
            >
              <MapPin className="h-4 w-4" />
              {searching ? 'Đang tìm...' : 'Tìm trên bản đồ'}
            </button>
          </div>

          {searchError && (
            <p className="text-xs font-medium text-[#9A3412]">{searchError}</p>
          )}

          {searchResults.length > 0 && (
            <ul
              aria-label="Kết quả tìm kiếm địa chỉ"
              className="max-h-44 divide-y divide-[#12303A]/10 overflow-y-auto rounded-xl border border-[#12303A]/15 bg-white shadow-sm"
            >
              {searchResults.map((result) => (
                <li key={result.place_id}>
                  <button
                    type="button"
                    onClick={() => handleSelectResult(result)}
                    className="flex w-full items-start gap-2 px-3 py-2 text-left text-xs text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)]"
                  >
                    <MapPin className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                    <span>{result.display_name}</span>
                  </button>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}

      <div
        ref={containerRef}
        className={`w-full overflow-hidden rounded-2xl border border-[#12303A]/15 bg-[#EAF3F2] ${heightClassName}`}
      />

      <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[var(--color-ink-muted)]">
        <div className="flex flex-wrap items-center gap-3">
          {(['branch', 'customer', 'shipper'] as const).map((kind) => {
            const style = MARKER_STYLES[kind]
            const hasKind = markers.some((m) => m.kind === kind)
            if (!hasKind && markers.length > 0) {
              return null
            }
            return (
              <span key={kind} className="inline-flex items-center gap-1.5">
                <span
                  className="inline-block h-2.5 w-2.5 rounded-full"
                  style={{ backgroundColor: style.bg }}
                />
                {style.title}
              </span>
            )
          })}
        </div>
        {interactivePick && (
          <span>Nhấp trực tiếp vào bản đồ để chọn tọa độ.</span>
        )}
      </div>

      {markers.length > 0 && (
        <ul className="sr-only" aria-label="Các điểm đánh dấu trên bản đồ">
          {markers.map((marker) => (
            <li key={marker.id}>
              {marker.label} ({marker.lat.toFixed(5)}, {marker.lng.toFixed(5)})
            </li>
          ))}
        </ul>
      )}
    </div>
  )
}
