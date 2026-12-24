export type GeocodePrecision = 'HOUSE' | 'ALLEY_OR_POI' | 'STREET'

export interface GeocodedAddressCandidate {
  id: string
  displayName: string
  lat: number
  lng: number
  precision: GeocodePrecision
  source: 'arcgis' | 'photon' | 'nominatim'
  houseNumber?: string
  street?: string
  ward?: string
  district?: string
  city?: string
  score: number
}

interface NominatimSearchItem {
  place_id?: number | string
  display_name?: string
  lat?: string
  lon?: string
  type?: string
  class?: string
  address?: {
    house_number?: string
    road?: string
    quarter?: string
    suburb?: string
    village?: string
    city_district?: string
    county?: string
    town?: string
    city?: string
    state?: string
  }
}

interface PhotonFeature {
  geometry?: {
    coordinates?: [number, number]
  }
  properties?: {
    osm_id?: number | string
    name?: string
    housenumber?: string
    street?: string
    locality?: string
    district?: string
    city?: string
    state?: string
    countrycode?: string
  }
}

interface PhotonResponse {
  features?: PhotonFeature[]
}

interface ArcGisCandidate {
  address?: string
  score?: number
  location?: {
    x?: number
    y?: number
  }
  attributes?: {
    Match_addr?: string
    Addr_type?: string
    StAddr?: string
    PlaceName?: string
    Nbrhd?: string
    District?: string
    City?: string
    Region?: string
  }
}

interface ArcGisResponse {
  candidates?: ArcGisCandidate[]
}

export const VIETNAM_BOUNDS_CENTER: [number, number] = [16.0471, 108.2068]
export const VIETNAM_OVERVIEW_ZOOM = 6

const VIETNAM_PHOTON_BBOX = '102.14,8.17,109.47,23.39'
const reverseGeocodeCache = new Map<string, string>()

export const PRECISION_LABELS: Record<GeocodePrecision, string> = {
  HOUSE: 'Số nhà chính xác',
  ALLEY_OR_POI: 'Hẻm / Địa điểm',
  STREET: 'Đường / Khu vực',
}

function normalizeVietnameseForMatch(input: string): string {
  return input
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .replace(/dac lac/gi, 'dak lak')
    .replace(/dac nong/gi, 'dak nong')
    .toLowerCase()
    .trim()
}

/**
 * Expands common Vietnamese province/city and street abbreviations into full words
 * so geocoders across all provinces match abbreviations accurately.
 */
export function expandVietnamQueryAbbreviations(rawQuery: string): string {
  return rawQuery
    .trim()
    .replace(/\b(tp\.?\s*hcm|tphcm|sai gon|sg)\b/gi, 'Hồ Chí Minh')
    .replace(/\b(tp\.?\s*hn)\b/gi, 'Hà Nội')
    .replace(/\bbrvt\b/gi, 'Bà Rịa Vũng Tàu')
    .replace(/\bbmt\b/gi, 'Buôn Ma Thuột')
    .replace(/\bql\.?\s*([0-9]+[a-z]?)\b/gi, 'Quốc lộ $1')
    .replace(/\b(tl|dt)\.?\s*([0-9]+[a-z]?)\b/gi, 'Tỉnh lộ $2')
    .replace(/\bp\.?\s*([0-9]{1,2})\b/gi, 'Phường $1')
    .replace(/\bq\.?\s*([0-9]{1,2})\b/gi, 'Quận $1')
    .replace(/\btx\.\s*/gi, 'Thị xã ')
    .replace(/\btt\.\s*/gi, 'Thị trấn ')
    .replace(/\btp\.\s*/gi, 'Thành phố ')
    .replace(/\s+/g, ' ')
    .trim()
}

function extractLeadingHouseNumber(query: string): string | null {
  const match = query.trim().match(/^(\d+[a-zA-Z]?(?:\/\d+[a-zA-Z]?)*)\b/)
  return match ? match[1].toLowerCase() : null
}

function computeCandidateRank(
  displayName: string,
  precision: GeocodePrecision,
  query: string,
  providerBaseScore: number,
  houseToken: string | null,
): number {
  let rank = providerBaseScore

  if (precision === 'HOUSE') {
    rank += 300
  } else if (precision === 'ALLEY_OR_POI') {
    rank += 180
  } else {
    rank += 60
  }

  const normalizedDisplay = normalizeVietnameseForMatch(displayName)

  if (houseToken) {
    const escaped = houseToken.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
    const exactTokenRegex = new RegExp(`(^|[\\s,/])${escaped}([\\s,/]|$)`)
    if (exactTokenRegex.test(normalizedDisplay)) {
      rank += 500
    } else if (houseToken.includes('/')) {
      const rootNumber = houseToken.split('/')[0]
      const rootRegex = new RegExp(`(^|[\\s,/])${rootNumber}([\\s,/]|$)`)
      if (rootRegex.test(normalizedDisplay)) {
        rank += 250
      }
    }
  }

  const queryTokens = normalizeVietnameseForMatch(query)
    .split(/[\s,]+/)
    .filter((token) => token.length >= 2)
  let matchedTokens = 0
  for (const token of queryTokens) {
    if (normalizedDisplay.includes(token)) {
      rank += 40
      matchedTokens += 1
    }
  }
  if (queryTokens.length >= 2 && matchedTokens === queryTokens.length) {
    rank += 120
  }

  return rank
}

function formatPhotonDisplayName(props: NonNullable<PhotonFeature['properties']>): string {
  const streetPart = [props.housenumber, props.street].filter(Boolean).join(' ').trim()
  const parts = [
    streetPart || props.name || '',
    props.name && streetPart && !streetPart.includes(props.name) ? props.name : '',
    props.locality ?? '',
    props.district ?? '',
    props.city ?? '',
    props.state ?? '',
  ]
    .map((part) => part.trim())
    .filter(Boolean)

  const uniqueParts: string[] = []
  const seen = new Set<string>()
  for (const part of parts) {
    const key = normalizeVietnameseForMatch(part)
    if (!seen.has(key)) {
      seen.add(key)
      uniqueParts.push(part)
    }
  }
  return uniqueParts.join(', ')
}

function deduplicateNearbyCandidates(
  candidates: GeocodedAddressCandidate[],
): GeocodedAddressCandidate[] {
  const sorted = [...candidates].sort((a, b) => b.score - a.score)
  const kept: GeocodedAddressCandidate[] = []

  for (const candidate of sorted) {
    const candidateKey = normalizeVietnameseForMatch(candidate.displayName)
    const duplicate = kept.some((existing) => {
      const existingKey = normalizeVietnameseForMatch(existing.displayName)
      const sameLabel = existingKey === candidateKey
      const veryClose =
        Math.abs(existing.lat - candidate.lat) < 0.00022 &&
        Math.abs(existing.lng - candidate.lng) < 0.00022 &&
        existing.precision === candidate.precision
      return sameLabel || veryClose
    })
    if (!duplicate) {
      kept.push(candidate)
    }
  }

  return kept.slice(0, 7)
}

async function fetchNominatimCandidates(
  query: string,
  houseToken: string | null,
  signal?: AbortSignal,
): Promise<GeocodedAddressCandidate[]> {
  const url = `https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=6&countrycodes=vn&q=${encodeURIComponent(query)}`
  const res = await fetch(url, {
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!res.ok) {
    throw new Error('Nominatim search failed')
  }
  const data = (await res.json()) as unknown
  if (!Array.isArray(data)) {
    return []
  }

  const results: GeocodedAddressCandidate[] = []
  for (let i = 0; i < data.length; i += 1) {
    const item = data[i] as NominatimSearchItem
    const lat = Number(item.lat)
    const lng = Number(item.lon)
    const displayName = item.display_name?.trim()
    if (!displayName || !Number.isFinite(lat) || !Number.isFinite(lng)) {
      continue
    }
    const addr = item.address
    const hasHouseNumber = Boolean(addr?.house_number)
    const isAlleyOrPoi =
      /^h[eẻ]m\b|^ng[oõ]\b/i.test(displayName) ||
      item.class === 'amenity' ||
      item.class === 'building'
    const precision: GeocodePrecision = hasHouseNumber
      ? 'HOUSE'
      : isAlleyOrPoi
        ? 'ALLEY_OR_POI'
        : 'STREET'

    results.push({
      id: `nom-${item.place_id ?? i}`,
      displayName,
      lat: Number(lat.toFixed(6)),
      lng: Number(lng.toFixed(6)),
      precision,
      source: 'nominatim',
      houseNumber: addr?.house_number,
      street: addr?.road,
      ward: addr?.quarter ?? addr?.suburb ?? addr?.village,
      district: addr?.city_district ?? addr?.county ?? addr?.town,
      city: addr?.city ?? addr?.state,
      score: computeCandidateRank(displayName, precision, query, 90 - i * 4, houseToken),
    })
  }
  return results
}

async function fetchPhotonCandidates(
  query: string,
  houseToken: string | null,
  biasLat?: number,
  biasLng?: number,
  signal?: AbortSignal,
): Promise<GeocodedAddressCandidate[]> {
  const locationFilter =
    biasLat != null && biasLng != null
      ? `&lat=${biasLat}&lon=${biasLng}`
      : `&bbox=${VIETNAM_PHOTON_BBOX}`
  const url = `https://photon.komoot.io/api/?q=${encodeURIComponent(query)}&limit=6${locationFilter}`
  const res = await fetch(url, {
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!res.ok) {
    throw new Error('Photon search failed')
  }
  const data = (await res.json()) as PhotonResponse
  if (!data || !Array.isArray(data.features)) {
    return []
  }

  const results: GeocodedAddressCandidate[] = []
  for (let i = 0; i < data.features.length; i += 1) {
    const feature = data.features[i]
    const coords = feature.geometry?.coordinates
    const props = feature.properties
    if (!coords || coords.length < 2 || !props) {
      continue
    }
    if (props.countrycode && props.countrycode.toUpperCase() !== 'VN') {
      continue
    }
    const lng = Number(coords[0])
    const lat = Number(coords[1])
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) {
      continue
    }

    const displayName = formatPhotonDisplayName(props)
    if (!displayName) {
      continue
    }
    const hasHouseNumber = Boolean(props.housenumber)
    const isAlleyOrPoi =
      /^h[eẻ]m\b|^ng[oõ]\b/i.test(displayName) || Boolean(props.name && !props.street)
    const precision: GeocodePrecision = hasHouseNumber
      ? 'HOUSE'
      : isAlleyOrPoi
        ? 'ALLEY_OR_POI'
        : 'STREET'

    results.push({
      id: `pho-${props.osm_id ?? i}-${lat.toFixed(5)}`,
      displayName,
      lat: Number(lat.toFixed(6)),
      lng: Number(lng.toFixed(6)),
      precision,
      source: 'photon',
      houseNumber: props.housenumber,
      street: props.street ?? props.name,
      ward: props.locality,
      district: props.district,
      city: props.state ?? props.city,
      score: computeCandidateRank(displayName, precision, query, 95 - i * 4, houseToken),
    })
  }
  return results
}

async function fetchArcGisCandidates(
  query: string,
  houseToken: string | null,
  signal?: AbortSignal,
): Promise<GeocodedAddressCandidate[]> {
  const url = `https://geocode.arcgis.com/arcgis/rest/services/World/GeocodeServer/findAddressCandidates?SingleLine=${encodeURIComponent(query)}&countryCode=VNM&outFields=Match_addr,Addr_type,StAddr,PlaceName,Nbrhd,District,City,Region&maxLocations=6&f=json`
  const res = await fetch(url, {
    headers: { Accept: 'application/json' },
    signal,
  })
  if (!res.ok) {
    throw new Error('ArcGIS search failed')
  }
  const data = (await res.json()) as ArcGisResponse
  if (!data || !Array.isArray(data.candidates)) {
    return []
  }

  const results: GeocodedAddressCandidate[] = []
  for (let i = 0; i < data.candidates.length; i += 1) {
    const candidate = data.candidates[i]
    const lat = Number(candidate.location?.y)
    const lng = Number(candidate.location?.x)
    const displayName = (candidate.attributes?.Match_addr ?? candidate.address)?.trim()
    if (!displayName || !Number.isFinite(lat) || !Number.isFinite(lng)) {
      continue
    }

    const attrs = candidate.attributes
    const addrType = attrs?.Addr_type ?? ''
    const isHouse = addrType === 'PointAddress' || addrType === 'Subaddress'
    const isAlleyOrPoi =
      addrType === 'POI' || /^h[eẻ]m\b|^ng[oõ]\b/i.test(displayName)
    const precision: GeocodePrecision = isHouse
      ? 'HOUSE'
      : isAlleyOrPoi
        ? 'ALLEY_OR_POI'
        : 'STREET'

    results.push({
      id: `arc-${i}-${lat.toFixed(5)}-${lng.toFixed(5)}`,
      displayName,
      lat: Number(lat.toFixed(6)),
      lng: Number(lng.toFixed(6)),
      precision,
      source: 'arcgis',
      houseNumber: isHouse ? attrs?.StAddr : undefined,
      street: attrs?.StAddr,
      ward: attrs?.Nbrhd,
      district: attrs?.District ?? attrs?.City,
      city: attrs?.Region ?? attrs?.City,
      score: computeCandidateRank(
        displayName,
        precision,
        query,
        Number(candidate.score ?? 80),
        houseToken,
      ),
    })
  }
  return results
}

/**
 * Searches Vietnamese addresses nationwide across ArcGIS, Photon (Komoot), and Nominatim
 * without regional bias toward any single city, ranking exact house numbers and alleys first.
 */
export async function searchVietnamAddress(
  query: string,
  options: { biasLat?: number; biasLng?: number; signal?: AbortSignal } = {},
): Promise<GeocodedAddressCandidate[]> {
  const expanded = expandVietnamQueryAbbreviations(query)
  if (!expanded) {
    return []
  }

  const houseToken = extractLeadingHouseNumber(expanded)
  const [nominatimRes, photonRes, arcgisRes] = await Promise.allSettled([
    fetchNominatimCandidates(expanded, houseToken, options.signal),
    fetchPhotonCandidates(expanded, houseToken, options.biasLat, options.biasLng, options.signal),
    fetchArcGisCandidates(expanded, houseToken, options.signal),
  ])

  const combined: GeocodedAddressCandidate[] = []
  let fulfilledCount = 0

  for (const res of [arcgisRes, photonRes, nominatimRes]) {
    if (res.status === 'fulfilled') {
      fulfilledCount += 1
      combined.push(...res.value)
    }
  }

  if (fulfilledCount === 0) {
    throw new Error('All geocoding providers failed')
  }

  return deduplicateNearbyCandidates(combined)
}

/**
 * Resolves a human-readable Vietnamese address for picked/dragged map coordinates anywhere in Vietnam.
 */
export async function reverseGeocodeVietnam(
  lat: number,
  lng: number,
  signal?: AbortSignal,
): Promise<string | null> {
  const cacheKey = `${lat.toFixed(4)},${lng.toFixed(4)}`
  const cached = reverseGeocodeCache.get(cacheKey)
  if (cached) {
    return cached
  }

  try {
    const arcUrl = `https://geocode.arcgis.com/arcgis/rest/services/World/GeocodeServer/reverseGeocode?location=${lng},${lat}&langCode=vi&f=json`
    const arcRes = await fetch(arcUrl, { headers: { Accept: 'application/json' }, signal })
    if (arcRes.ok) {
      const data = (await arcRes.json()) as {
        address?: { Match_addr?: string; LongLabel?: string; ShortLabel?: string }
      }
      const label =
        data?.address?.Match_addr?.trim() ||
        data?.address?.LongLabel?.trim() ||
        data?.address?.ShortLabel?.trim()
      if (label) {
        reverseGeocodeCache.set(cacheKey, label)
        return label
      }
    }
  } catch {
    // Fall back to Nominatim reverse geocoding
  }

  try {
    const nomUrl = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}&zoom=18&addressdetails=1`
    const nomRes = await fetch(nomUrl, { headers: { Accept: 'application/json' }, signal })
    if (nomRes.ok) {
      const data = (await nomRes.json()) as { display_name?: string }
      if (data?.display_name?.trim()) {
        const label = data.display_name.trim()
        reverseGeocodeCache.set(cacheKey, label)
        return label
      }
    }
  } catch {
    // Ignore reverse-geocoding network failure; coordinates are still valid
  }

  return null
}
