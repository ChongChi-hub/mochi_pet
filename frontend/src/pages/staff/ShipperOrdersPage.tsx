import { type FormEvent, useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CheckCircle2,
  Copy,
  CreditCard,
  Eye,
  LocateFixed,
  MapPin,
  PackageCheck,
  Phone,
  RefreshCw,
  Search,
  Truck,
  X,
} from 'lucide-react'
import { DeliveryFailureAlert } from '../../components/DeliveryFailureAlert'
import { OrderTrackingMapSection } from '../../components/OrderTrackingMapSection'
import { useWebSocketSubscription } from '../../contexts/WebSocketContext'
import { orderApi, type ShipperOrderScope } from '../../lib/orderApi'
import { computeHaversineKm, type OsrmRouteResult } from '../../lib/routing'
import { useAuthStore } from '../../stores/authStore'
import { formatVnd } from '../../types/catalog'
import {
  formatDateTimeVi,
  getCommerceErrorMessage,
  ORDER_STATUS_BADGE_CLASSES,
  ORDER_STATUS_LABELS,
  PAYMENT_METHOD_LABELS,
  PAYMENT_STATUS_BADGE_CLASSES,
  PAYMENT_STATUS_LABELS,
  type OrderDetailResponse,
  type OrderStatus,
} from '../../types/commerce'
import type { NotificationItem } from '../../types/notification'

const PAGE_SIZE = 20

const MINE_STATUS_FILTERS: ReadonlyArray<{ value: OrderStatus | ''; label: string }> = [
  { value: '', label: 'Tất cả' },
  { value: 'SHIPPING', label: ORDER_STATUS_LABELS.SHIPPING },
  { value: 'DELIVERY_FAILED', label: 'Giao thất bại' },
  { value: 'COMPLETED', label: ORDER_STATUS_LABELS.COMPLETED },
]

const QUICK_FAILURE_REASONS = [
  'Khách không có nhà',
  'Thuê bao không liên lạc được',
  'Khách hẹn giao lại ngày khác',
] as const

function renderCodCollectionBanner(detail: OrderDetailResponse) {
  if (detail.paymentMethod === 'COD' && detail.paymentStatus === 'PENDING') {
    return (
      <div className="rounded-xl border border-[#F59E0B]/40 bg-[#FFF7E0] p-3 text-xs font-bold text-[#78350F]">
        Thu hộ COD: {formatVnd(detail.total)}
      </div>
    )
  }
  if (detail.paymentMethod === 'COD' && detail.paymentStatus === 'PAID') {
    return (
      <div className="rounded-xl border border-[#047857]/25 bg-[#ECFDF5] p-3 text-xs font-bold text-[#047857]">
        Đã thu hộ COD: {formatVnd(detail.total)}
      </div>
    )
  }
  if (detail.paymentMethod === 'PAYOS' && detail.paymentStatus === 'PAID') {
    return (
      <div className="rounded-xl border border-[#0B6B6A]/25 bg-[var(--color-surface)] p-3 text-xs font-bold text-[#0B6B6A]">
        Đã thanh toán PayOS (0 ₫ thu hộ)
      </div>
    )
  }
  return (
    <div className="rounded-xl border border-[#12303A]/15 bg-[#F8FAFB] p-3 text-xs font-semibold text-[#12303A]">
      {PAYMENT_METHOD_LABELS[detail.paymentMethod]} ·{' '}
      {PAYMENT_STATUS_LABELS[detail.paymentStatus]}
    </div>
  )
}

/**
 * Shipper operational workspace for picking up READY_FOR_SHIPPING orders
 * and completing active deliveries.
 */
export function ShipperOrdersPage() {
  const queryClient = useQueryClient()
  const currentUser = useAuthStore((state) => state.user)

  const [searchParams] = useSearchParams()
  const codeFromQuery = searchParams.get('code')

  const [scope, setScope] = useState<ShipperOrderScope>('AVAILABLE')
  const [mineStatusFilter, setMineStatusFilter] = useState<OrderStatus | ''>('')
  const [searchText, setSearchText] = useState('')
  const [page, setPage] = useState(0)
  const [selectedCode, setSelectedCode] = useState<string | null>(codeFromQuery)
  const [copiedPhone, setCopiedPhone] = useState(false)
  const [showFailForm, setShowFailForm] = useState(false)
  const [failureReason, setFailureReason] = useState('')
  const [failureFormErr, setFailureFormErr] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [gpsSharing, setGpsSharing] = useState(false)
  const [activeRoute, setActiveRoute] = useState<OsrmRouteResult | null>(null)
  const [simStepIndex, setSimStepIndex] = useState(0)
  const gpsWatchIdRef = useRef<number | null>(null)

  useEffect(() => {
    if (codeFromQuery) {
      setSelectedCode(codeFromQuery)
    }
  }, [codeFromQuery])

  useEffect(() => {
    setCopiedPhone(false)
    setShowFailForm(false)
    setFailureReason('')
    setFailureFormErr(null)
    setGpsSharing(false)
    setActiveRoute(null)
    setSimStepIndex(0)
  }, [selectedCode])

  useWebSocketSubscription<NotificationItem>('/user/queue/notifications', (notification) => {
    if (notification?.type === 'ORDER') {
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
      if (selectedCode) {
        void queryClient.invalidateQueries({ queryKey: ['shipper', 'order', selectedCode] })
      }
    }
  })

  const effectiveStatus = scope === 'MINE' ? mineStatusFilter : ''

  const ordersQuery = useQuery({
    queryKey: [
      'shipper',
      'orders',
      { scope, status: effectiveStatus, q: searchText, page },
    ],
    queryFn: () =>
      orderApi.listShipperOrders({
        scope,
        status: effectiveStatus,
        q: searchText,
        page,
        size: PAGE_SIZE,
      }),
  })

  const detailQuery = useQuery({
    queryKey: ['shipper', 'order', selectedCode],
    queryFn: () => orderApi.getShipperOrder(selectedCode!),
    enabled: Boolean(selectedCode),
  })

  const acceptMutation = useMutation({
    mutationFn: (code: string) => orderApi.acceptShipperOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['shipper', 'order', updated.code], updated)
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(
        `Đã nhận đơn giao ${updated.code}. Đơn hàng đã chuyển sang trạng thái "${ORDER_STATUS_LABELS[updated.status]}".`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể nhận đơn giao hàng này. Vui lòng thử lại.'),
      )
    },
  })

  const completeMutation = useMutation({
    mutationFn: (code: string) => orderApi.completeShipperOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['shipper', 'order', updated.code], updated)
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(
        updated.paymentMethod === 'COD'
          ? `Đã xác nhận giao hàng thành công cho đơn ${updated.code} và ghi nhận đã thu hộ COD ${formatVnd(updated.total)}.`
          : `Đã xác nhận giao hàng thành công cho đơn ${updated.code}.`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể xác nhận hoàn tất giao hàng.'),
      )
    },
  })

  const failMutation = useMutation({
    mutationFn: ({ code, reason }: { code: string; reason: string }) =>
      orderApi.failShipperOrder(code, reason),
    onSuccess: (updated) => {
      queryClient.setQueryData(['shipper', 'order', updated.code], updated)
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setShowFailForm(false)
      setFailureReason('')
      setFailureFormErr(null)
      setActionErr(null)
      setActionMsg(`Đã ghi nhận giao không thành công cho đơn ${updated.code}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể ghi nhận giao không thành công.'),
      )
    },
  })

  const redeliverMutation = useMutation({
    mutationFn: (code: string) => orderApi.redeliverShipperOrder(code),
    onSuccess: (updated) => {
      queryClient.setQueryData(['shipper', 'order', updated.code], updated)
      void queryClient.invalidateQueries({ queryKey: ['shipper', 'orders'] })
      void queryClient.invalidateQueries({ queryKey: ['navigation', 'badges'] })
      setActionErr(null)
      setActionMsg(`Đã chuyển đơn hàng ${updated.code} sang giao lại.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(
        getCommerceErrorMessage(err, 'Không thể chuyển đơn hàng sang giao lại.'),
      )
    },
  })

  const locationMutation = useMutation({
    mutationFn: ({
      code,
      latitude,
      longitude,
      currentRoad,
    }: {
      code: string
      latitude: number
      longitude: number
      currentRoad?: string | null
    }) =>
      orderApi.updateShipperLocation(
        code,
        currentRoad ? { latitude, longitude, currentRoad } : { latitude, longitude },
      ),
    onSuccess: (updated) => {
      queryClient.setQueryData(['shipper', 'order', updated.code], updated)
      setActionErr(null)
      const roadSuffix = updated.shipperCurrentRoad ? ` · ${updated.shipperCurrentRoad}` : ''
      setActionMsg(
        `Đã cập nhật vị trí giao hàng (${updated.shipperLat?.toFixed(4)}, ${updated.shipperLng?.toFixed(4)}${roadSuffix}).`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getCommerceErrorMessage(err, 'Không thể cập nhật vị trí shipper.'))
    },
  })

  const findNearestRoadName = (lat: number, lng: number): string | null => {
    if (!activeRoute || activeRoute.steps.length === 0) {
      return null
    }
    let bestRoad: string | null = null
    let bestDist = 0.25 // 250m max snap
    for (const step of activeRoute.steps) {
      if (!step.roadName) continue
      const km = computeHaversineKm(lat, lng, step.location[0], step.location[1])
      if (km < bestDist) {
        bestDist = km
        bestRoad = step.roadName
      }
    }
    return bestRoad
  }

  const handleAdvanceRouteStep = (code: string) => {
    if (!activeRoute || activeRoute.steps.length === 0) {
      return
    }
    const nextIdx = Math.min(activeRoute.steps.length - 1, simStepIndex + 1)
    const step = activeRoute.steps[nextIdx]
    setSimStepIndex(nextIdx)
    locationMutation.mutate({
      code,
      latitude: Number(step.location[0].toFixed(6)),
      longitude: Number(step.location[1].toFixed(6)),
      currentRoad: step.roadName || null,
    })
  }

  const detailStatus = detailQuery.data?.status
  const detailCode = detailQuery.data?.code

  useEffect(() => {
    if (!gpsSharing || !detailCode || detailStatus !== 'SHIPPING') {
      if (
        gpsWatchIdRef.current !== null &&
        typeof navigator !== 'undefined' &&
        navigator.geolocation?.clearWatch
      ) {
        navigator.geolocation.clearWatch(gpsWatchIdRef.current)
        gpsWatchIdRef.current = null
      }
      return
    }
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setActionErr('Thiết bị hoặc trình duyệt không hỗ trợ định vị GPS.')
      setGpsSharing(false)
      return
    }

    const pushPos = (pos: GeolocationPosition) => {
      locationMutation.mutate({
        code: detailCode,
        latitude: Number(pos.coords.latitude.toFixed(6)),
        longitude: Number(pos.coords.longitude.toFixed(6)),
      })
    }

    navigator.geolocation.getCurrentPosition(
      pushPos,
      () => {
        setActionErr('Không thể lấy GPS. Bạn có thể nhấn trực tiếp lên bản đồ để cập nhật vị trí.')
        setGpsSharing(false)
      },
      { enableHighAccuracy: true, timeout: 10000 },
    )

    gpsWatchIdRef.current = navigator.geolocation.watchPosition(
      pushPos,
      () => {
        // Keep sharing button active if transient GPS read fails after initial lock
      },
      { enableHighAccuracy: true, maximumAge: 5000, timeout: 15000 },
    )

    return () => {
      if (
        gpsWatchIdRef.current !== null &&
        typeof navigator !== 'undefined' &&
        navigator.geolocation?.clearWatch
      ) {
        navigator.geolocation.clearWatch(gpsWatchIdRef.current)
        gpsWatchIdRef.current = null
      }
    }
  }, [detailCode, detailStatus, gpsSharing])

  const handleFailSubmit = (e: FormEvent, code: string) => {
    e.preventDefault()
    const trimmedReason = failureReason.trim()
    if (!trimmedReason) {
      setFailureFormErr('Vui lòng nhập lý do giao không thành công.')
      return
    }
    setFailureFormErr(null)
    failMutation.mutate({ code, reason: trimmedReason })
  }

  const handleCopyPhone = async (phone: string) => {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(phone)
      }
      setCopiedPhone(true)
    } catch {
      setCopiedPhone(false)
    }
  }

  const switchScope = (nextScope: ShipperOrderScope) => {
    setScope(nextScope)
    setPage(0)
    setSelectedCode(null)
    if (nextScope === 'AVAILABLE') {
      setMineStatusFilter('')
    }
  }

  const orders = ordersQuery.data?.items ?? []
  const meta = ordersQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1
  const detail = detailQuery.data ?? null

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Truck className="h-5 w-5" />
          </span>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-2xl font-bold text-[#12303A]">Kênh giao hàng (Shipper)</h1>
              {currentUser?.role && (
                <span className="rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-xs font-bold text-[#12303A]">
                  {currentUser.role}
                </span>
              )}
            </div>
            <p className="text-sm text-[#4A636C]">
              Nhận đơn hàng đã đóng gói, liên hệ người nhận và xác nhận giao hàng thành công.
            </p>
          </div>
        </div>
      </div>

      {/* Scope Tabs */}
      <div className="flex flex-wrap items-center gap-2">
        <button
          type="button"
          onClick={() => switchScope('AVAILABLE')}
          className={`inline-flex h-10 items-center gap-2 rounded-xl px-4 text-xs font-semibold transition-colors ${
            scope === 'AVAILABLE'
              ? 'bg-[var(--color-primary)] text-white'
              : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
          }`}
        >
          <PackageCheck className="h-4 w-4" />
          <span>Đơn chờ nhận</span>
        </button>

        <button
          type="button"
          onClick={() => switchScope('MINE')}
          className={`inline-flex h-10 items-center gap-2 rounded-xl px-4 text-xs font-semibold transition-colors ${
            scope === 'MINE'
              ? 'bg-[var(--color-primary)] text-white'
              : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
          }`}
        >
          <Truck className="h-4 w-4" />
          <span>Đơn của tôi</span>
        </button>
      </div>

      {actionErr && (
        <div
          role="alert"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <div className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{actionErr}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo lỗi"
            onClick={() => setActionErr(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]"
        >
          <div className="flex items-start gap-2">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
            <span>{actionMsg}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo"
            onClick={() => setActionMsg(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {/* Search & Filter Bar */}
      <section className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="relative min-w-[220px] flex-1">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
          <input
            type="search"
            aria-label="Tìm kiếm đơn giao hàng"
            value={searchText}
            onChange={(e) => {
              setSearchText(e.target.value)
              setPage(0)
            }}
            placeholder="Tìm theo mã đơn, tên hoặc SĐT người nhận..."
            className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
          />
        </div>

        {scope === 'MINE' && (
          <div className="flex flex-wrap items-center gap-2">
            {MINE_STATUS_FILTERS.map((pill) => {
              const active = mineStatusFilter === pill.value
              return (
                <button
                  key={pill.value || 'ALL'}
                  type="button"
                  onClick={() => {
                    setMineStatusFilter(pill.value)
                    setPage(0)
                  }}
                  className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                    active
                      ? 'bg-[#12303A] text-white'
                      : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                  }`}
                >
                  {pill.label}
                </button>
              )
            })}
          </div>
        )}
      </section>

      {/* Order List */}
      {ordersQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách đơn giao hàng...
        </div>
      ) : ordersQuery.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          {getCommerceErrorMessage(
            ordersQuery.error,
            'Không thể tải danh sách đơn giao hàng.',
          )}
        </div>
      ) : orders.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          {scope === 'AVAILABLE'
            ? 'Hiện chưa có đơn hàng nào đang chờ shipper nhận.'
            : 'Bạn chưa có đơn giao hàng nào phù hợp bộ lọc.'}
        </div>
      ) : (
        <div className="space-y-3">
          {orders.map((order) => {
            const selected = selectedCode === order.code
            const codDue =
              order.paymentMethod === 'COD' && order.paymentStatus === 'PENDING'
            return (
              <article
                key={order.id}
                className={`rounded-3xl border bg-white p-5 shadow-xs transition-colors ${
                  selected
                    ? 'border-[var(--color-primary)] ring-1 ring-[var(--color-primary)]'
                    : 'border-[#12303A]/10'
                }`}
              >
                <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="font-mono text-sm font-bold text-[#12303A]">
                        {order.code}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          ORDER_STATUS_BADGE_CLASSES[order.status]
                        }`}
                      >
                        {ORDER_STATUS_LABELS[order.status]}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                          PAYMENT_STATUS_BADGE_CLASSES[order.paymentStatus]
                        }`}
                      >
                        {PAYMENT_STATUS_LABELS[order.paymentStatus]}
                      </span>
                      {codDue ? (
                        <span className="rounded-full bg-[#FFF7E0] px-2.5 py-0.5 text-[11px] font-bold text-[#78350F]">
                          Thu hộ COD
                        </span>
                      ) : (
                        order.paymentMethod === 'PAYOS' &&
                        order.paymentStatus === 'PAID' && (
                          <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[11px] font-bold text-[#0B6B6A]">
                            0 ₫ thu hộ
                          </span>
                        )
                      )}
                    </div>
                    <p className="text-xs text-[#4A636C]">
                      {order.receiverName} ({order.receiverPhone}) ·{' '}
                      {PAYMENT_METHOD_LABELS[order.paymentMethod]} · {order.itemCount} sản phẩm ·{' '}
                      {formatDateTimeVi(order.createdAt)}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-3">
                    <span className="text-base font-bold text-[var(--color-primary)]">
                      {formatVnd(order.total)}
                    </span>
                    <button
                      type="button"
                      onClick={() =>
                        setSelectedCode((prev) => (prev === order.code ? null : order.code))
                      }
                      className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                    >
                      <Eye className="h-3.5 w-3.5" />
                      <span>Chi tiết</span>
                    </button>
                  </div>
                </div>
              </article>
            )
          })}
        </div>
      )}

      {/* Detail Panel */}
      {selectedCode && (
        <section className="space-y-5 rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-6">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="font-mono text-lg font-bold text-[#12303A]">
                Chi tiết giao hàng #{selectedCode}
              </h2>
              {detail && (
                <span
                  className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                    ORDER_STATUS_BADGE_CLASSES[detail.status]
                  }`}
                >
                  {ORDER_STATUS_LABELS[detail.status]}
                </span>
              )}
            </div>
            <button
              type="button"
              onClick={() => setSelectedCode(null)}
              className="rounded-xl border border-[#12303A]/15 bg-white px-3 py-1.5 text-xs font-semibold text-[#12303A]"
            >
              Đóng chi tiết
            </button>
          </div>

          {detailQuery.isLoading ? (
            <p className="text-sm text-[#4A636C]">Đang tải chi tiết đơn giao hàng...</p>
          ) : detailQuery.isError || !detail ? (
            <div role="alert" className="rounded-xl bg-[#FFF0EB] p-3 text-xs text-[#9A3412]">
              {getCommerceErrorMessage(detailQuery.error, 'Không thể tải chi tiết đơn hàng.')}
            </div>
          ) : (
            <div className="space-y-5">
              <div className="grid gap-4 md:grid-cols-2">
                <div className="space-y-2 rounded-2xl border border-[#12303A]/10 bg-white p-4 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <MapPin className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Thông tin người nhận</span>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-bold text-[#12303A]">{detail.receiverName}</span>
                    <span>·</span>
                    <a
                      href={`tel:${detail.receiverPhone}`}
                      className="inline-flex items-center gap-1 font-mono font-bold text-[var(--color-primary)] hover:underline"
                    >
                      <Phone className="h-3.5 w-3.5" />
                      <span>{detail.receiverPhone}</span>
                    </a>
                    <button
                      type="button"
                      onClick={() => handleCopyPhone(detail.receiverPhone)}
                      className="inline-flex items-center gap-1 rounded-lg border border-[#12303A]/15 px-2 py-0.5 text-[11px] font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                    >
                      <Copy className="h-3 w-3" />
                      <span>{copiedPhone ? 'Đã chép' : 'Sao chép SĐT'}</span>
                    </button>
                  </div>
                  <p className="text-sm font-medium text-[#12303A]">{detail.shippingAddress}</p>
                  {detail.note && (
                    <p className="rounded-xl bg-[#FAFCFC] p-2.5 text-[#4A636C]">
                      <strong className="text-[#12303A]">Ghi chú: </strong>
                      {detail.note}
                    </p>
                  )}
                  {detail.shipperName && (
                    <p className="text-[#4A636C]">
                      Shipper phụ trách:{' '}
                      <strong className="text-[#12303A]">{detail.shipperName}</strong>
                    </p>
                  )}
                  {detail.shipperAssignedAt && (
                    <p className="text-[#4A636C]">
                      Nhận đơn lúc: {formatDateTimeVi(detail.shipperAssignedAt)}
                    </p>
                  )}
                  {detail.deliveredAt && (
                    <p className="font-semibold text-[#047857]">
                      Hoàn tất giao lúc: {formatDateTimeVi(detail.deliveredAt)}
                    </p>
                  )}
                </div>

                <div className="space-y-2.5 rounded-2xl border border-[#12303A]/10 bg-white p-4 text-xs">
                  <div className="flex items-center gap-1.5 font-bold text-[#12303A]">
                    <CreditCard className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Thu hộ &amp; Thanh toán</span>
                  </div>

                  {renderCodCollectionBanner(detail)}

                  <div className="space-y-1 border-t border-[#12303A]/10 pt-2">
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Tạm tính</span>
                      <span className="font-semibold text-[#12303A]">
                        {formatVnd(detail.subtotal)}
                      </span>
                    </div>
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Phí vận chuyển</span>
                      <span className="font-semibold text-[#12303A]">
                        {detail.shippingFee === 0 ? 'Miễn phí' : formatVnd(detail.shippingFee)}
                      </span>
                    </div>
                    {detail.discount > 0 && (
                      <div className="flex justify-between text-[#4A636C]">
                        <span>
                          Giảm giá{detail.voucherCode ? ` (${detail.voucherCode})` : ''}
                        </span>
                        <span className="font-semibold text-[#0B6B6A]">
                          -{formatVnd(detail.discount)}
                        </span>
                      </div>
                    )}
                    <div className="flex justify-between pt-1 text-sm font-bold text-[#12303A]">
                      <span>Tổng đơn hàng</span>
                      <span className="text-[var(--color-primary)]">
                        {formatVnd(detail.total)}
                      </span>
                    </div>
                  </div>
                </div>
              </div>

              {(detail.status === 'SHIPPING' ||
                detail.shippingLat != null ||
                detail.shipperLat != null) && (
                <OrderTrackingMapSection
                  order={detail}
                  interactiveShipperPick={detail.status === 'SHIPPING'}
                  showDirectionsPanel={detail.status === 'SHIPPING'}
                  testId="shipper-order-tracking-map"
                  onRouteResolved={setActiveRoute}
                  onPickShipperLocation={(lat, lng) => {
                    locationMutation.mutate({
                      code: detail.code,
                      latitude: Number(lat.toFixed(6)),
                      longitude: Number(lng.toFixed(6)),
                      currentRoad: findNearestRoadName(lat, lng),
                    })
                  }}
                  headerActions={
                    detail.status === 'SHIPPING' ? (
                      <div className="flex flex-wrap items-center gap-2">
                        {activeRoute && activeRoute.steps.length > 1 && (
                          <button
                            type="button"
                            disabled={locationMutation.isPending}
                            onClick={() => handleAdvanceRouteStep(detail.code)}
                            className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-50"
                          >
                            <LocateFixed className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                            <span>Đi chặng tiếp theo</span>
                          </button>
                        )}
                        <button
                          type="button"
                          onClick={() => setGpsSharing((prev) => !prev)}
                          className={`inline-flex h-9 items-center gap-1.5 rounded-xl px-3.5 text-xs font-semibold transition-colors ${
                            gpsSharing
                              ? 'bg-[#ECFDF5] text-[#047857] border border-[#047857]/30'
                              : 'bg-[#12303A] text-white hover:bg-[#0B6B6A]'
                          }`}
                        >
                          <LocateFixed className="h-3.5 w-3.5" />
                          <span>
                            {gpsSharing ? 'Đang chia sẻ GPS (Tắt)' : 'Bật chia sẻ vị trí GPS'}
                          </span>
                        </button>
                      </div>
                    ) : undefined
                  }
                />
              )}

              <div className="space-y-2 rounded-2xl border border-[#12303A]/10 bg-white p-4">
                <h3 className="text-xs font-bold uppercase text-[#12303A]">
                  Danh sách sản phẩm ({detail.items.length})
                </h3>
                <div className="divide-y divide-[#12303A]/10 text-xs">
                  {detail.items.map((item) => (
                    <div key={item.id} className="flex items-center justify-between gap-2 py-2">
                      <div>
                        <span className="font-bold text-[#12303A]">{item.productName}</span> ·{' '}
                        <span>{item.variantName}</span>{' '}
                        <span className="font-mono text-[#4A636C]">({item.sku})</span>
                        <div className="text-[#4A636C]">
                          {formatVnd(item.unitPrice)} × {item.quantity}
                        </div>
                      </div>
                      <span className="font-bold text-[#12303A]">{formatVnd(item.lineTotal)}</span>
                    </div>
                  ))}
                </div>
              </div>

              {detail.deliveryFailureReason && (
                <DeliveryFailureAlert
                  reason={detail.deliveryFailureReason}
                  failedAt={detail.deliveryFailedAt}
                  attemptCount={detail.deliveryAttemptCount}
                />
              )}

              <div className="flex flex-wrap items-center gap-2.5">
                {detail.status === 'READY_FOR_SHIPPING' && (
                  <button
                    type="button"
                    disabled={acceptMutation.isPending}
                    onClick={() => acceptMutation.mutate(detail.code)}
                    className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white disabled:opacity-50"
                  >
                    <Truck className="h-4 w-4" />
                    <span>{acceptMutation.isPending ? 'Đang nhận đơn...' : 'Nhận đơn giao'}</span>
                  </button>
                )}

                {detail.status === 'SHIPPING' && (
                  <>
                    <button
                      type="button"
                      disabled={completeMutation.isPending}
                      onClick={() => completeMutation.mutate(detail.code)}
                      className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-accent)] px-5 text-xs font-semibold text-white disabled:opacity-50"
                    >
                      <CheckCircle2 className="h-4 w-4" />
                      <span>
                        {completeMutation.isPending
                          ? 'Đang xác nhận...'
                          : 'Xác nhận đã giao hàng'}
                      </span>
                    </button>

                    <button
                      type="button"
                      disabled={failMutation.isPending}
                      onClick={() => {
                        setFailureFormErr(null)
                        setShowFailForm((prev) => !prev)
                      }}
                      className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#FF7A59]/40 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA] disabled:opacity-50"
                    >
                      <AlertTriangle className="h-4 w-4" />
                      <span>Báo giao thất bại</span>
                    </button>
                  </>
                )}

                {detail.status === 'DELIVERY_FAILED' && (
                  <button
                    type="button"
                    disabled={redeliverMutation.isPending}
                    onClick={() => redeliverMutation.mutate(detail.code)}
                    className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white disabled:opacity-50"
                  >
                    <RefreshCw className="h-4 w-4" />
                    <span>
                      {redeliverMutation.isPending ? 'Đang xử lý...' : 'Giao lại đơn hàng'}
                    </span>
                  </button>
                )}
              </div>

              {detail.status === 'SHIPPING' && showFailForm && (
                <form
                  noValidate
                  onSubmit={(e) => handleFailSubmit(e, detail.code)}
                  className="space-y-3 rounded-2xl border border-[#FF7A59]/35 bg-white p-4"
                >
                  <div className="space-y-1.5">
                    <p className="text-xs font-bold text-[#12303A]">Chọn nhanh lý do:</p>
                    <div className="flex flex-wrap gap-2">
                      {QUICK_FAILURE_REASONS.map((preset) => (
                        <button
                          key={preset}
                          type="button"
                          onClick={() => {
                            setFailureReason(preset)
                            setFailureFormErr(null)
                          }}
                          className={`rounded-full border px-3 py-1 text-xs font-medium transition-colors ${
                            failureReason === preset
                              ? 'border-[#9A3412] bg-[#FFF0EB] text-[#9A3412]'
                              : 'border-[#12303A]/15 bg-[#FAFCFC] text-[#12303A] hover:bg-[var(--color-surface)]'
                          }`}
                        >
                          {preset}
                        </button>
                      ))}
                    </div>
                  </div>

                  <div className="space-y-1.5">
                    <label
                      htmlFor="shipper-failure-reason"
                      className="block text-xs font-bold text-[#12303A]"
                    >
                      Lý do giao không thành công
                    </label>
                    <input
                      id="shipper-failure-reason"
                      type="text"
                      required
                      maxLength={500}
                      value={failureReason}
                      onChange={(e) => {
                        setFailureReason(e.target.value)
                        if (failureFormErr) setFailureFormErr(null)
                      }}
                      placeholder="Nhập lý do giao không thành công (tối đa 500 ký tự)..."
                      className="h-10 w-full rounded-xl border border-[#12303A]/15 px-3 text-sm"
                    />
                    {failureFormErr && (
                      <p role="alert" className="text-xs font-medium text-[#9A3412]">
                        {failureFormErr}
                      </p>
                    )}
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="submit"
                      disabled={failMutation.isPending}
                      className="inline-flex h-9 items-center rounded-xl bg-[#9A3412] px-4 text-xs font-semibold text-white disabled:opacity-50"
                    >
                      {failMutation.isPending ? 'Đang gửi...' : 'Xác nhận giao thất bại'}
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setShowFailForm(false)
                        setFailureFormErr(null)
                      }}
                      className="inline-flex h-9 items-center rounded-xl border border-[#12303A]/15 px-4 text-xs font-semibold text-[#12303A]"
                    >
                      Hủy
                    </button>
                  </div>
                </form>
              )}
            </div>
          )}
        </section>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-between rounded-2xl border border-[#12303A]/10 bg-white px-4 py-3 text-xs">
          <span>
            Trang {page + 1} / {totalPages} ({meta?.total ?? 0} đơn hàng)
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang sau
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
