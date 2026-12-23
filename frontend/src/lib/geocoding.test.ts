import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  expandVietnamQueryAbbreviations,
  reverseGeocodeVietnam,
  searchVietnamAddress,
} from './geocoding'

describe('geocoding', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  it('ranks exact house numbers and alleys above generic street results across providers', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input)
      if (url.includes('nominatim.openstreetmap.org')) {
        return {
          ok: true,
          json: async () => [
            {
              place_id: 1,
              display_name: 'Quang Trung, Khu phố 21, Phường Thông Tây Hội, Ho Chi Minh City',
              lat: '10.842541',
              lon: '106.642801',
              class: 'highway',
            },
          ],
        } as Response
      }
      if (url.includes('photon.komoot.io')) {
        return {
          ok: true,
          json: async () => ({
            features: [
              {
                geometry: { coordinates: [106.659545, 10.837972] },
                properties: {
                  osm_id: 10,
                  name: 'Hẻm 656 Quang Trung',
                  district: 'Thông Tây Hội',
                  city: 'Thành phố Hồ Chí Minh',
                  countrycode: 'VN',
                },
              },
            ],
          }),
        } as Response
      }
      if (url.includes('geocode.arcgis.com')) {
        return {
          ok: true,
          json: async () => ({
            candidates: [
              {
                address: 'Đường Quang Trung, Phường 11, Thông Tây Hội, Hồ Chí Minh',
                score: 89.5,
                location: { x: 106.66207, y: 10.83547 },
                attributes: { Addr_type: 'StreetName' },
              },
            ],
          }),
        } as Response
      }
      return { ok: false } as Response
    })

    const results = await searchVietnamAddress('656 quang trung thông tây hội', {
      biasLat: 10.7769,
      biasLng: 106.7009,
    })

    expect(results.length).toBeGreaterThanOrEqual(2)
    expect(results[0].displayName).toContain('Hẻm 656 Quang Trung')
    expect(results[0].precision).toBe('ALLEY_OR_POI')
  })

  it('prioritizes PointAddress HOUSE match at #1', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input)
      if (url.includes('nominatim.openstreetmap.org')) {
        return {
          ok: true,
          json: async () => [
            {
              place_id: 2,
              display_name: 'Đường Nguyễn Huệ, Quận 1, TP.HCM',
              lat: '10.775',
              lon: '106.702',
            },
          ],
        } as Response
      }
      if (url.includes('photon.komoot.io')) {
        return { ok: true, json: async () => ({ features: [] }) } as Response
      }
      if (url.includes('geocode.arcgis.com')) {
        return {
          ok: true,
          json: async () => ({
            candidates: [
              {
                address: '123 Đường Nguyễn Huệ, Hồ Chí Minh, 71006',
                score: 86.05,
                location: { x: 106.702832, y: 10.774295 },
                attributes: {
                  Match_addr: '123 Đường Nguyễn Huệ, Hồ Chí Minh, 71006',
                  Addr_type: 'PointAddress',
                  StAddr: '123 Đường Nguyễn Huệ',
                },
              },
            ],
          }),
        } as Response
      }
      return { ok: false } as Response
    })

    const results = await searchVietnamAddress('123 Nguyễn Huệ Quận 1')
    expect(results[0].precision).toBe('HOUSE')
    expect(results[0].displayName).toContain('123 Đường Nguyễn Huệ')
  })

  it('falls back to reverse geocode via Nominatim when ArcGIS fails', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input)
      if (url.includes('geocode.arcgis.com')) {
        return { ok: false } as Response
      }
      if (url.includes('nominatim.openstreetmap.org/reverse')) {
        return {
          ok: true,
          json: async () => ({
            display_name: '656 Quang Trung, Thông Tây Hội, TP.HCM',
          }),
        } as Response
      }
      return { ok: false } as Response
    })

    const label = await reverseGeocodeVietnam(10.837972, 106.659545)
    expect(label).toBe('656 Quang Trung, Thông Tây Hội, TP.HCM')
  })

  it('uses nationwide Vietnam bbox without TP.HCM coordinate bias and expands abbreviations across provinces', async () => {
    expect(expandVietnamQueryAbbreviations('ql1a p.2 tân an long an')).toBe(
      'Quốc lộ 1a Phường 2 tân an long an',
    )
    expect(expandVietnamQueryAbbreviations('120 cầu giấy tphcm')).toBe('120 cầu giấy Hồ Chí Minh')

    const seenUrls: string[] = []
    vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
      const url = String(input)
      seenUrls.push(url)
      if (url.includes('geocode.arcgis.com')) {
        return {
          ok: true,
          json: async () => ({
            candidates: [
              {
                address: '50 Đường Nguyễn Văn Linh, Hải Châu, Đà Nẵng',
                score: 98.5,
                location: { x: 108.21376, y: 16.06026 },
                attributes: {
                  Match_addr: '50 Đường Nguyễn Văn Linh, Hải Châu, Đà Nẵng',
                  Addr_type: 'PointAddress',
                  StAddr: '50 Đường Nguyễn Văn Linh',
                  City: 'Đà Nẵng',
                  Region: 'Đà Nẵng',
                },
              },
            ],
          }),
        } as Response
      }
      if (url.includes('photon.komoot.io')) {
        return { ok: true, json: async () => ({ features: [] }) } as Response
      }
      return { ok: true, json: async () => [] } as Response
    })

    const results = await searchVietnamAddress('50 Nguyễn Văn Linh Hải Châu Đà Nẵng')

    expect(results[0].displayName).toContain('Đà Nẵng')
    expect(results[0].city).toBe('Đà Nẵng')
    const photonUrl = seenUrls.find((u) => u.includes('photon.komoot.io')) ?? ''
    expect(photonUrl).toContain('bbox=102.14,8.17,109.47,23.39')
    expect(photonUrl).not.toContain('lat=10.7769')
  })
})
