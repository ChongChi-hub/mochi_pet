import type { ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { MapPin, Navigation, Store } from 'lucide-react'
import { branchApi } from '../lib/branchApi'
import {
  formatDateTimeVi,
  type OrderDetailResponse,
  type OrderLocationPayload,
} from '../types/commerce'
import { LeafletMap, type LeafletMapMarker } from './LeafletMap'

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
    | 'shipperLocationUpdatedAt'
    | 'shippingAddress'
  >
  liveLocation?: OrderLocationPayload | null
  interactiveShipperPick?: boolean
  onPickShipperLocation?: (lat: number, lng: number) => void
  headerActions?: ReactNode
  testId?: string
}

/**
 * Shared order delivery map displaying branch origin, customer destination,
 * and live shipper coordinates over OpenStreetMap + Leaflet.
 */
export function OrderTrackingMapSection({
  order,
  liveLocation,
  interactiveShipperPick = false,
  onPickShipperLocation,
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
      label: 'Vị trí hiện tại của Shipper',
      kind: 'shipper',
    })
  }

  const polylines: Array<[number, number][]> = []
  if (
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

  return (
    <section className="space-y-3 rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="space-y-0.5">
          <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
            <Navigation className="h-4 w-4 text-[var(--color-primary)]" />
            <h2>Bản đồ theo dõi giao hàng</h2>
          </div>
          <div className="flex flex-wrap items-center gap-2 text-xs text-[#4A636C]">
            {order.branchName && (
              <span className="inline-flex items-center gap-1 font-medium text-[#12303A]">
                <Store className="h-3.5 w-3.5 text-[#0E7C7B]" />
                <span>Xuất phát: {order.branchName}</span>
              </span>
            )}
            {order.shippingDistanceKm != null && (
              <span>· Khoảng cách: {order.shippingDistanceKm.toFixed(1)} km</span>
            )}
          </div>
        </div>

        {headerActions}
      </div>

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
          <p className="inline-flex items-center gap-1.5 font-medium text-[#0E7C7B]">
            <MapPin className="h-3.5 w-3.5 shrink-0" />
            <span>
              Vị trí Shipper: {shipperLat.toFixed(5)}, {shipperLng.toFixed(5)}
              {shipperUpdatedAt ? ` (cập nhật lúc ${formatDateTimeVi(shipperUpdatedAt)})` : ''}
            </span>
          </p>
        ) : (
          <p>
            {order.status === 'SHIPPING'
              ? 'Shipper đang chuẩn bị chia sẻ vị trí trực tiếp trên bản đồ...'
              : 'Chưa có tọa độ cập nhật từ Shipper.'}
          </p>
        )}

        {interactiveShipperPick && (
          <span className="text-[11px] font-medium text-[#12303A]">
            Nhấn lên bản đồ hoặc bật GPS để cập nhật vị trí giao hàng trực tiếp.
          </span>
        )}
      </div>
    </section>
  )
}
