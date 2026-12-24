import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  buildGoogleMapsDirectionsUrl,
  clearRoutingCache,
  extractStreetSummary,
  fetchOsrmRoute,
  formatOsrmInstruction,
  formatRouteDistance,
} from './routing'

describe('routing (OSRM + OpenStreetMap)', () => {
  afterEach(() => {
    clearRoutingCache()
    vi.restoreAllMocks()
  })

  it('parses OSRM GeoJSON route, converts coordinates to Leaflet [lat, lng], and translates Vietnamese steps', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        code: 'Ok',
        routes: [
          {
            distance: 1850,
            duration: 320,
            geometry: {
              coordinates: [
                [106.7009, 10.7769],
                [106.7031, 10.7784],
                [106.7055, 10.7802],
              ],
            },
            legs: [
              {
                steps: [
                  {
                    distance: 450,
                    duration: 75,
                    name: 'Đường Nguyễn Huệ',
                    maneuver: { type: 'depart', location: [106.7009, 10.7769] },
                  },
                  {
                    distance: 1400,
                    duration: 245,
                    name: 'Đường Lê Lợi',
                    maneuver: { type: 'turn', modifier: 'right', location: [106.7031, 10.7784] },
                  },
                  {
                    distance: 0,
                    duration: 0,
                    name: 'Đường Lê Lợi',
                    maneuver: { type: 'arrive', location: [106.7055, 10.7802] },
                  },
                ],
              },
            ],
          },
        ],
      }),
    } as Response)

    const route = await fetchOsrmRoute(10.7769, 106.7009, 10.7802, 106.7055)
    expect(route.source).toBe('osrm')
    expect(route.distanceKm).toBe(1.85)
    expect(route.durationMinutes).toBe(5)
    expect(route.coordinates).toEqual([
      [10.7769, 106.7009],
      [10.7784, 106.7031],
      [10.7802, 106.7055],
    ])
    expect(route.steps.map((s) => s.instruction)).toEqual([
      'Xuất phát trên Đường Nguyễn Huệ',
      'Rẽ phải vào Đường Lê Lợi',
      'Đến điểm giao hàng trên Đường Lê Lợi',
    ])

    // Second call hits memory cache
    await fetchOsrmRoute(10.7769, 106.7009, 10.7802, 106.7055)
    expect(fetchSpy).toHaveBeenCalledTimes(1)
  })

  it('falls back gracefully to geodesic direct polyline when OSRM is unavailable', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValueOnce(new Error('Network down'))
    const route = await fetchOsrmRoute(10.7769, 106.7009, 10.7869, 106.7009)
    expect(route.source).toBe('fallback')
    expect(route.coordinates).toEqual([
      [10.7769, 106.7009],
      [10.7869, 106.7009],
    ])
    expect(route.distanceKm).toBeGreaterThan(1)
    expect(route.durationMinutes).toBeGreaterThanOrEqual(1)
  })

  it('formats helper utilities for street summaries, distances, maneuvers, and Google Maps link', () => {
    expect(
      extractStreetSummary('123 Lê Lợi, Phường Bến Thành, Quận 1, Thành phố Hồ Chí Minh, 700000, Việt Nam'),
    ).toBe('123 Lê Lợi, Phường Bến Thành, Quận 1')
    expect(formatRouteDistance(456)).toBe('460 m')
    expect(formatRouteDistance(1850)).toBe('1.9 km')
    expect(
      formatOsrmInstruction({
        name: 'Đường Ba Tháng Hai',
        maneuver: { type: 'roundabout', exit: 2 },
      }),
    ).toBe('Vào vòng xoay theo lối ra thứ 2 vào Đường Ba Tháng Hai')

    const url = buildGoogleMapsDirectionsUrl(10.77, 106.7, 10.78, 106.71)
    expect(url).toContain('origin=10.77%2C106.7')
    expect(url).toContain('destination=10.78%2C106.71')
  })
})
