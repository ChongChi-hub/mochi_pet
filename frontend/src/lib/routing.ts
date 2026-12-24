export interface RouteTurnStep {
  instruction: string
  roadName: string
  distanceMeters: number
  durationSeconds: number
  location: [number, number]
  maneuverType: string
  modifier?: string
}

export interface OsrmRouteResult {
  coordinates: [number, number][]
  distanceKm: number
  durationMinutes: number
  steps: RouteTurnStep[]
  source: 'osrm' | 'fallback'
}

interface OsrmStepRaw {
  distance?: number
  duration?: number
  name?: string
  maneuver?: {
    type?: string
    modifier?: string
    location?: [number, number]
    exit?: number
  }
}

interface OsrmRouteRaw {
  distance?: number
  duration?: number
  geometry?: {
    coordinates?: [number, number][]
  }
  legs?: Array<{
    steps?: OsrmStepRaw[]
  }>
}

interface OsrmApiResponse {
  code?: string
  routes?: OsrmRouteRaw[]
}

const routeCache = new Map<string, OsrmRouteResult>()

export function computeHaversineKm(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number,
): number {
  const toRad = (deg: number) => (deg * Math.PI) / 180
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(lat1)) *
      Math.cos(toRad(lat2)) *
      Math.sin(dLng / 2) *
      Math.sin(dLng / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return 6371 * c
}

export function formatRouteDistance(meters: number): string {
  if (!Number.isFinite(meters) || meters <= 0) {
    return '0 m'
  }
  if (meters < 1000) {
    return `${Math.round(meters / 10) * 10 || Math.round(meters)} m`
  }
  return `${(meters / 1000).toFixed(1)} km`
}

export function extractStreetSummary(rawAddress: string | null | undefined): string | null {
  if (!rawAddress) {
    return null
  }
  const parts = rawAddress
    .split(',')
    .map((p) => p.trim())
    .filter(Boolean)
  if (parts.length === 0) {
    return null
  }
  // Keep up to first 3 meaningful components (street, ward, district/city) and drop "Việt Nam"/postal noise.
  const filtered = parts.filter(
    (part) => !/^(việt nam|vietnam|\d{5,6})$/i.test(part),
  )
  const slice = (filtered.length > 0 ? filtered : parts).slice(0, 3)
  return slice.join(', ')
}

export function buildGoogleMapsDirectionsUrl(
  fromLat: number | null | undefined,
  fromLng: number | null | undefined,
  toLat: number,
  toLng: number,
): string {
  const params = new URLSearchParams({
    api: '1',
    destination: `${toLat},${toLng}`,
    travelmode: 'driving',
  })
  if (fromLat != null && fromLng != null && Number.isFinite(fromLat) && Number.isFinite(fromLng)) {
    params.set('origin', `${fromLat},${fromLng}`)
  }
  return `https://www.google.com/maps/dir/?${params.toString()}`
}

function translateModifier(modifier?: string): string {
  switch (modifier) {
    case 'left':
      return 'rẽ trái'
    case 'sharp left':
      return 'rẽ trái gắt'
    case 'slight left':
      return 'chếch sang trái'
    case 'right':
      return 'rẽ phải'
    case 'sharp right':
      return 'rẽ phải gắt'
    case 'slight right':
      return 'chếch sang phải'
    case 'uturn':
      return 'quay đầu'
    case 'straight':
    default:
      return 'đi thẳng'
  }
}

export function formatOsrmInstruction(step: OsrmStepRaw): string {
  const type = step.maneuver?.type ?? 'turn'
  const modifier = step.maneuver?.modifier
  const roadName = step.name?.trim()
  const ontoRoad = roadName ? ` vào ${roadName}` : ''
  const onRoad = roadName ? ` trên ${roadName}` : ''

  if (type === 'depart') {
    return `Xuất phát${onRoad}`
  }
  if (type === 'arrive') {
    return `Đến điểm giao hàng${onRoad}`
  }
  if (type === 'roundabout' || type === 'rotary') {
    const exit = step.maneuver?.exit
    const exitText = exit ? ` theo lối ra thứ ${exit}` : ''
    return `Vào vòng xoay${exitText}${ontoRoad}`
  }
  if (type === 'merge') {
    return `Nhập làn${ontoRoad}`
  }
  if (type === 'fork') {
    return `Tại ngã rẽ, ${translateModifier(modifier)}${ontoRoad}`
  }
  if (type === 'continue' || type === 'new name') {
    return `Đi thẳng${ontoRoad}`
  }
  const action = translateModifier(modifier)
  return `${action.charAt(0).toUpperCase()}${action.slice(1)}${ontoRoad}`
}

function buildFallbackRoute(
  fromLat: number,
  fromLng: number,
  toLat: number,
  toLng: number,
): OsrmRouteResult {
  const directKm = computeHaversineKm(fromLat, fromLng, toLat, toLng)
  const distanceKm = Number(directKm.toFixed(2))
  const durationMinutes = Math.max(1, Math.round((directKm / 25) * 60))
  return {
    coordinates: [
      [fromLat, fromLng],
      [toLat, toLng],
    ],
    distanceKm,
    durationMinutes,
    steps: [],
    source: 'fallback',
  }
}

/**
 * Fetches a road-following route and Vietnamese turn-by-turn steps via public OSRM API
 * over OpenStreetMap road geometry, caching recent lookups and falling back gracefully offline.
 */
export async function fetchOsrmRoute(
  fromLat: number,
  fromLng: number,
  toLat: number,
  toLng: number,
  signal?: AbortSignal,
): Promise<OsrmRouteResult> {
  if (
    !Number.isFinite(fromLat) ||
    !Number.isFinite(fromLng) ||
    !Number.isFinite(toLat) ||
    !Number.isFinite(toLng)
  ) {
    return buildFallbackRoute(fromLat || 0, fromLng || 0, toLat || 0, toLng || 0)
  }

  const cacheKey = `${fromLat.toFixed(4)},${fromLng.toFixed(4)}->${toLat.toFixed(4)},${toLng.toFixed(4)}`
  const cached = routeCache.get(cacheKey)
  if (cached) {
    return cached
  }

  try {
    const url = `https://router.project-osrm.org/route/v1/driving/${fromLng},${fromLat};${toLng},${toLat}?overview=full&geometries=geojson&steps=true`
    const res = await fetch(url, { headers: { Accept: 'application/json' }, signal })
    if (!res.ok) {
      return buildFallbackRoute(fromLat, fromLng, toLat, toLng)
    }
    const data = (await res.json()) as OsrmApiResponse
    const route = data.routes?.[0]
    const rawCoords = route?.geometry?.coordinates ?? []
    if (data.code !== 'Ok' || !route || rawCoords.length < 2) {
      return buildFallbackRoute(fromLat, fromLng, toLat, toLng)
    }

    const coordinates: [number, number][] = rawCoords
      .filter((pt) => Array.isArray(pt) && pt.length >= 2)
      .map((pt) => [pt[1], pt[0]])

    const rawSteps = route.legs?.flatMap((leg) => leg.steps ?? []) ?? []
    const steps: RouteTurnStep[] = rawSteps.map((step) => {
      const loc = step.maneuver?.location
      return {
        instruction: formatOsrmInstruction(step),
        roadName: step.name?.trim() || '',
        distanceMeters: step.distance ?? 0,
        durationSeconds: step.duration ?? 0,
        location:
          Array.isArray(loc) && loc.length >= 2
            ? [loc[1], loc[0]]
            : [fromLat, fromLng],
        maneuverType: step.maneuver?.type ?? 'turn',
        modifier: step.maneuver?.modifier,
      }
    })

    const distanceKm = Number(((route.distance ?? 0) / 1000).toFixed(2))
    const durationMinutes = Math.max(1, Math.round((route.duration ?? 0) / 60))

    const result: OsrmRouteResult = {
      coordinates,
      distanceKm,
      durationMinutes,
      steps,
      source: 'osrm',
    }
    routeCache.set(cacheKey, result)
    return result
  } catch {
    return buildFallbackRoute(fromLat, fromLng, toLat, toLng)
  }
}

export function clearRoutingCache(): void {
  routeCache.clear()
}
