import { useEffect, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { Clock, ExternalLink, MapPin, Navigation, Route, Store } from 'lucide-react'
import { branchApi } from '../lib/branchApi'
import { reverseGeocodeVietnam } from '../lib/geocoding'
import {
  buildGoogleMapsDirectionsUrl,
  extractStreetSummary,
  fetchOsrmRoute,
  formatRouteDistance,
  type OsrmRouteResult,
} from '../lib/routing'
import {
  formatDateTimeVi,
  type OrderDetailResponse,
  type OrderLocationPayload,
} from '../types/commerce'
import { LazyLeafletMap as LeafletMap, type LeafletMapMarker } from './LazyLeafletMap'

export interface OrderTrackingMapSectionProps {
  order: Pick<
    OrderDetailResponse,
    | 'code'
    | 'status'
    | 'branchId'
    | 'branchName'
    | 'shippingDistanceKm'
    | 'shippingLat'
    | 'shippingLng'
    | 'shipperLat'
    | 'shipperLng'
    | 'shipperCurrentRoad'
    | 'shipperLocationUpdatedAt'
    | 'shippingAddress'
  >
  liveLocation?: OrderLocationPayload | null
  interactiveShipperPick?: boolean
  showDirectionsPanel?: boolean
  onPickShipperLocation?: (lat: number, lng: number) => void
  onRouteResolved?: (route: OsrmRouteResult | null) => void
  headerActions?: ReactNode
  testId?: string
}

/**
 * Shared order delivery map displaying branch origin, customer destination,
 * live shipper coordinates, OSRM road-following route, turn-by-turn directions,
 * and resolved current street name over OpenStreetMap + Leaflet.
 */
export function OrderTrackingMapSection({
  order,
  liveLocation,
  interactiveShipperPick = false,
  showDirectionsPanel = false,
  onPickShipperLocation,
  onRouteResolved,
  headerActions,
  testId = 'order-tracking-map',
}: OrderTrackingMapSectionProps) {
  const branchesQuery = useQuery({
    queryKey: ['branches', 'public'],
    queryFn: branchApi.listPublicBranches,
    enabled: Boolean(order.branchId),
  })

  const branch = branchesQuery.data?.find((item) => item.id === order.branchId) ?? null

  const shipperLat = liveLocation?.latitude ?? order.shipperLat ?? null
  const shipperLng = liveLocation?.longitude ?? order.shipperLng ?? null
  const shipperUpdatedAt =
    liveLocation?.updatedAt ?? order.shipperLocationUpdatedAt ?? null
  const explicitRoad =
    liveLocation?.currentRoad?.trim() || order.shipperCurrentRoad?.trim() || null

  const [osrmRoute, setOsrmRoute] = useState<OsrmRouteResult | null>(null)
  const [resolvedRoad, setResolvedRoad] = useState<string | null>(explicitRoad)
  const [directionsOpen, setDirectionsOpen] = useState(showDirectionsPanel)

  const routeFromLat =
    shipperLat != null && shipperLng != null ? shipperLat : (branch?.latitude ?? null)
  const routeFromLng =
    shipperLat != null && shipperLng != null ? shipperLng : (branch?.longitude ?? null)

  useEffect(() => {
    if (
      routeFromLat == null ||
      routeFromLng == null ||
      order.shippingLat == null ||
      order.shippingLng == null
    ) {
      setOsrmRoute(null)
      onRouteResolved?.(null)
      return
    }

    const controller = new AbortController()
    let active = true
    void fetchOsrmRoute(
      routeFromLat,
      routeFromLng,
      order.shippingLat,
      order.shippingLng,
      controller.signal,
    ).then((route) => {
      if (!active) {
        return
      }
      setOsrmRoute(route)
      onRouteResolved?.(route)
    })

    return () => {
      active = false
      controller.abort()
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [routeFromLat, routeFromLng, order.shippingLat, order.shippingLng])

  useEffect(() => {
    if (explicitRoad) {
      setResolvedRoad(explicitRoad)
      return
    }
    if (shipperLat == null || shipperLng == null) {
      setResolvedRoad(null)
      return
    }

    const controller = new AbortController()
    let active = true
    void reverseGeocodeVietnam(shipperLat, shipperLng, controller.signal).then((address) => {
      if (!active) {
        return
      }
      setResolvedRoad(extractStreetSummary(address))
    })

    return () => {
      active = false
      controller.abort()
    }
  }, [explicitRoad, shipperLat, shipperLng])

  const markers: LeafletMapMarker[] = []
  if (branch) {
    markers.push({
      id: `branch-${branch.id}`,
      lat: branch.latitude,
      lng: branch.longitude,
      label: `${branch.name} (Điểm xuất phát)`,
      kind: 'branch',
    })
  }
  if (order.shippingLat != null && order.shippingLng != null) {
    markers.push({
      id: `customer-${order.code}`,
      lat: order.shippingLat,
      lng: order.shippingLng,
      label: `Điểm giao: ${order.shippingAddress}`,
      kind: 'customer',
    })
  }
  if (shipperLat != null && shipperLng != null) {
    markers.push({
      id: `shipper-${order.code}`,
      lat: shipperLat,
      lng: shipperLng,
      label: resolvedRoad
        ? `Shipper đang đi trên: ${resolvedRoad}`
        : 'Vị trí hiện tại của Shipper',
      kind: 'shipper',
    })
  }

  const polylines: Array<[number, number][]> = []
  if (osrmRoute && osrmRoute.coordinates.length >= 2) {
    polylines.push(osrmRoute.coordinates)
  } else if (
    shipperLat != null &&
    shipperLng != null &&
    order.shippingLat != null &&
    order.shippingLng != null
  ) {
    polylines.push([
      [shipperLat, shipperLng],
      [order.shippingLat, order.shippingLng],
    ])
  } else if (
    branch &&
    order.shippingLat != null &&
    order.shippingLng != null
  ) {
    polylines.push([
      [branch.latitude, branch.longitude],
      [order.shippingLat, order.shippingLng],
    ])
  }

  const center: [number, number] | undefined =
    shipperLat != null && shipperLng != null
      ? [shipperLat, shipperLng]
      : order.shippingLat != null && order.shippingLng != null
        ? [order.shippingLat, order.shippingLng]
        : branch
          ? [branch.latitude, branch.longitude]
          : undefined
  const zoom = center ? 14 : undefined

  const activeStreetText =
    resolvedRoad || osrmRoute?.steps.find((step) => step.roadName)?.roadName || null
  const googleMapsUrl =
    order.shippingLat != null && order.shippingLng != null
      ? buildGoogleMapsDirectionsUrl(routeFromLat, routeFromLng, order.shippingLat, order.shippingLng)
      : null

  return (
    <section className="space-y-3 rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="space-y-0.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <Navigation className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Bản đồ theo dõi &amp; chỉ đường giao hàng</h2>
          </div>
          <div className="flex flex-wrap items-center gap-2 text-xs text-[#4A636C]">
            {order.branchName && (
              <span className="inline-flex items-center gap-1 font-medium text-[#12303A]">
                <Store className="h-3.5 w-3.5 text-[#0B6B6A]" />
                <span>Xuất phát: {order.branchName}</span>
              </span>
            )}
            {osrmRoute ? (
              <span className="inline-flex items-center gap-1 font-semibold text-[#0B6B6A]">
                <Clock className="h-3.5 w-3.5" />
                <span>
                  Lộ trình còn ~{osrmRoute.distanceKm.toFixed(1)} km · dự kiến ~
                  {osrmRoute.durationMinutes} phút
                </span>
              </span>
            ) : (
              order.shippingDistanceKm != null && (
                <span>· Khoảng cách: {order.shippingDistanceKm.toFixed(1)} km</span>
              )
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          {osrmRoute && osrmRoute.steps.length > 0 && (
            <button
              type="button"
              onClick={() => setDirectionsOpen((prev) => !prev)}
              className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
            >
              <Route className="h-3.5 w-3.5 text-[var(--color-primary)]" />
              <span>{directionsOpen ? 'Ẩn chỉ đường' : 'Xem chỉ đường'}</span>
            </button>
          )}
          {showDirectionsPanel && googleMapsUrl && (
            <a
              href={googleMapsUrl}
              target="_blank"
              rel="noreferrer"
              className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#0B6B6A]/30 bg-[#E6F4F3] px-3 text-xs font-semibold text-[#0B6B6A] hover:bg-[#D5ECE9]"
            >
              <ExternalLink className="h-3.5 w-3.5" />
              <span>Mở Google Maps</span>
            </a>
          )}
          {headerActions}
        </div>
      </div>

      {shipperLat != null && shipperLng != null && activeStreetText && (
        <div
          data-testid="shipper-current-road-banner"
          className="flex flex-wrap items-center justify-between gap-2 rounded-2xl border border-[#0B6B6A]/25 bg-[var(--color-surface)] px-4 py-2.5 text-xs text-[#12303A]"
        >
          <p className="flex items-center gap-1.5 font-semibold">
            <Navigation className="h-3.5 w-3.5 shrink-0 text-[#0B6B6A]" />
            <span>
              Tài xế đang đi trên:{' '}
              <strong className="text-[#0B6B6A]">{activeStreetText}</strong>
            </span>
          </p>
          {osrmRoute && (
            <span className="font-semibold text-[#4A636C]">
              Còn ~{osrmRoute.distanceKm.toFixed(1)} km (~{osrmRoute.durationMinutes} phút)
            </span>
          )}
        </div>
      )}

      <LeafletMap
        testId={testId}
        center={center}
        zoom={zoom}
        markers={markers}
        polylines={polylines}
        interactivePick={interactiveShipperPick}
        onPickLocation={(lat, lng) => onPickShipperLocation?.(lat, lng)}
        heightClassName="h-64"
      />

      <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[#4A636C]">
        {shipperLat != null && shipperLng != null ? (
          <p className="inline-flex items-center gap-1.5 font-medium text-[#0B6B6A]">
            <MapPin className="h-3.5 w-3.5 shrink-0" />
            <span>
              Vị trí Shipper: {shipperLat.toFixed(5)}, {shipperLng.toFixed(5)}
              {shipperUpdatedAt ? ` · Cập nhật lúc ${formatDateTimeVi(shipperUpdatedAt)}` : ''}
            </span>
          </p>
        ) : (
          <p>
            {interactiveShipperPick
              ? 'Nhấn trực tiếp lên bản đồ hoặc bật GPS để cập nhật vị trí giao hàng hiện tại.'
              : 'Shipper chưa cập nhật vị trí GPS trực tiếp cho đơn hàng này.'}
          </p>
        )}
        {interactiveShipperPick && (
          <span className="font-semibold text-[#12303A]">
            Nhấn lên bản đồ để chọn vị trí Shipper
          </span>
        )}
      </div>

      {directionsOpen && osrmRoute && osrmRoute.steps.length > 0 && (
        <div
          data-testid="osrm-directions-panel"
          className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-3.5 space-y-2"
        >
          <div className="flex items-center justify-between text-xs font-bold text-[#12303A]">
            <span>Chi tiết lộ trình ({osrmRoute.steps.length} chặng)</span>
            <span className="text-[#0B6B6A]">
              {osrmRoute.distanceKm.toFixed(1)} km · ~{osrmRoute.durationMinutes} phút
            </span>
          </div>
          <ol className="max-h-44 space-y-1.5 overflow-y-auto pr-1 text-xs">
            {osrmRoute.steps.map((step, index) => (
              <li
                key={`${step.maneuverType}-${index}`}
                className="flex items-center justify-between gap-2 rounded-xl bg-white px-3 py-1.5 text-[#12303A]"
              >
                <span>
                  <strong className="mr-1.5 text-[var(--color-primary)]">{index + 1}.</strong>
                  {step.instruction}
                </span>
                {step.distanceMeters > 0 && (
                  <span className="shrink-0 font-semibold text-[#4A636C]">
                    {formatRouteDistance(step.distanceMeters)}
                  </span>
                )}
              </li>
            ))}
          </ol>
        </div>
      )}
    </section>
  )
}
