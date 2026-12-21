import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CreditCard,
  MapPin,
  ShoppingBag,
  Truck,
} from 'lucide-react'
import { browserNavigation, userApi } from '../lib/api'
import { cartApi } from '../lib/cartApi'
import { orderApi } from '../lib/orderApi'
import { paymentApi } from '../lib/paymentApi'
import { useAuthStore } from '../stores/authStore'
import { formatVnd } from '../types/catalog'
import {
  calculateShippingFee,
  getCommerceErrorMessage,
  PAYMENT_METHOD_LABELS,
  type CheckoutRequest,
  type PaymentMethod,
} from '../types/commerce'

export function CheckoutPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const user = useAuthStore((state) => state.user)

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
  })

  const addressesQuery = useQuery({
    queryKey: ['users', 'me', 'addresses'],
    queryFn: userApi.listAddresses,
  })

  const addresses = addressesQuery.data ?? []
  const [addressMode, setAddressMode] = useState<'saved' | 'manual'>('manual')
  const [selectedAddressId, setSelectedAddressId] = useState<number | null>(null)
  const [addressInitialized, setAddressInitialized] = useState(false)

  const [receiverName, setReceiverName] = useState(user?.fullName ?? '')
  const [receiverPhone, setReceiverPhone] = useState(user?.phone ?? '')
  const [shippingAddress, setShippingAddress] = useState('')
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('COD')
  const [note, setNote] = useState('')
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [redirecting, setRedirecting] = useState(false)

  useEffect(() => {
    if (addressInitialized || !addressesQuery.isSuccess) return
    if (addresses.length > 0) {
      const defaultAddr = addresses.find((addr) => addr.isDefault) ?? addresses[0]
      setAddressMode('saved')
      setSelectedAddressId(defaultAddr.id)
    } else {
      setAddressMode('manual')
      setSelectedAddressId(null)
    }
    setAddressInitialized(true)
  }, [addresses, addressesQuery.isSuccess, addressInitialized])

  const checkoutMutation = useMutation({
    mutationFn: async (payload: CheckoutRequest) => {
      const order = await orderApi.checkout(payload)
      queryClient.invalidateQueries({ queryKey: ['cart'] })
      queryClient.invalidateQueries({ queryKey: ['orders'] })

      if (payload.paymentMethod === 'PAYOS') {
        setRedirecting(true)
        try {
          const payos = await paymentApi.createPayosPayment(order.code)
          browserNavigation.assign(payos.checkoutUrl)
        } catch (err) {
          setRedirecting(false)
          navigate(`/orders/${order.code}`, { replace: true })
          throw err
        }
        return
      }

      navigate(`/orders/${order.code}`, { replace: true })
    },
    onError: (err) => {
      setSubmitError(
        getCommerceErrorMessage(err, 'Không thể hoàn tất đặt hàng. Vui lòng thử lại.'),
      )
    },
  })

  if (cartQuery.isLoading || addressesQuery.isLoading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang chuẩn bị thông tin thanh toán...
        </div>
      </div>
    )
  }

  if (cartQuery.isError) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getCommerceErrorMessage(cartQuery.error, 'Không thể tải giỏ hàng.')}</span>
        </div>
      </div>
    )
  }

  const cart = cartQuery.data ?? { items: [], totalQuantity: 0, subtotal: 0 }

  if (cart.items.length === 0 && !redirecting && !checkoutMutation.isPending) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center shadow-xs">
          <ShoppingBag className="mx-auto h-12 w-12 text-[var(--color-primary)] opacity-70" />
          <h1 className="mt-4 text-2xl font-bold text-[#12303A]">Giỏ hàng đang trống</h1>
          <p className="mt-2 text-sm text-[#4A636C]">
            Vui lòng thêm sản phẩm vào giỏ hàng trước khi tiến hành thanh toán.
          </p>
          <Link
            to="/products"
            className="btn-press mt-6 inline-flex h-11 items-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white"
          >
            Quay lại cửa hàng
          </Link>
        </div>
      </div>
    )
  }

  const shippingFee = calculateShippingFee(cart.subtotal)
  const total = cart.subtotal + shippingFee

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setSubmitError(null)

    const trimmedNote = note.trim() || undefined

    if (addressMode === 'saved' && selectedAddressId !== null) {
      checkoutMutation.mutate({
        addressId: selectedAddressId,
        paymentMethod,
        note: trimmedNote,
      })
      return
    }

    if (!receiverName.trim() || !receiverPhone.trim() || !shippingAddress.trim()) {
      setSubmitError('Vui lòng nhập đầy đủ tên người nhận, số điện thoại và địa chỉ giao hàng.')
      return
    }

    checkoutMutation.mutate({
      receiverName: receiverName.trim(),
      receiverPhone: receiverPhone.trim(),
      shippingAddress: shippingAddress.trim(),
      paymentMethod,
      note: trimmedNote,
    })
  }

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/cart"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại giỏ hàng
      </Link>

      <div>
        <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">Thanh toán đơn hàng</h1>
        <p className="mt-1 text-sm text-[#4A636C]">
          Chọn địa chỉ nhận hàng và phương thức thanh toán phù hợp.
        </p>
      </div>

      {submitError && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{submitError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid gap-8 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          {/* Shipping Address */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center justify-between gap-2 border-b border-[#12303A]/10 pb-3">
              <div className="flex items-center gap-2">
                <MapPin className="h-5 w-5 text-[var(--color-primary)]" />
                <h2 className="text-lg font-bold text-[#12303A]">Thông tin giao hàng</h2>
              </div>
              <Link
                to="/profile"
                className="text-xs font-semibold text-[var(--color-primary)] hover:underline"
              >
                Quản lý sổ địa chỉ
              </Link>
            </div>

            {addresses.length > 0 && (
              <div className="space-y-2.5">
                {addresses.map((addr) => {
                  const checked = addressMode === 'saved' && selectedAddressId === addr.id
                  return (
                    <label
                      key={addr.id}
                      className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-3.5 transition-colors ${
                        checked
                          ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                          : 'border-[#12303A]/12 bg-white hover:bg-[#FAFCFC]'
                      }`}
                    >
                      <input
                        type="radio"
                        name="shipping-source"
                        checked={checked}
                        onChange={() => {
                          setAddressMode('saved')
                          setSelectedAddressId(addr.id)
                        }}
                        className="mt-1 h-4 w-4 accent-[var(--color-primary)]"
                      />
                      <div className="flex-1 text-sm">
                        <div className="flex flex-wrap items-center gap-2 font-bold text-[#12303A]">
                          <span>{addr.receiverName}</span>
                          <span>· {addr.phone}</span>
                          {addr.isDefault && (
                            <span className="rounded-full bg-[var(--color-badge)] px-2 py-0.5 text-[10px] font-bold text-[#12303A]">
                              Mặc định
                            </span>
                          )}
                        </div>
                        <p className="mt-1 text-xs text-[#4A636C]">
                          {addr.street}, {addr.ward}, {addr.district}, {addr.province}
                        </p>
                      </div>
                    </label>
                  )
                })}

                <label
                  className={`flex cursor-pointer items-center gap-3 rounded-2xl border p-3.5 text-sm font-semibold transition-colors ${
                    addressMode === 'manual'
                      ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)] text-[#12303A]'
                      : 'border-[#12303A]/12 bg-white text-[#4A636C]'
                  }`}
                >
                  <input
                    type="radio"
                    name="shipping-source"
                    checked={addressMode === 'manual'}
                    onChange={() => setAddressMode('manual')}
                    className="h-4 w-4 accent-[var(--color-primary)]"
                  />
                  <span>Nhập địa chỉ giao hàng khác</span>
                </label>
              </div>
            )}

            {addressMode === 'manual' && (
              <div className="grid gap-4 sm:grid-cols-2">
                <div>
                  <label
                    htmlFor="checkout-receiver-name"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Tên người nhận
                  </label>
                  <input
                    id="checkout-receiver-name"
                    type="text"
                    required
                    maxLength={150}
                    value={receiverName}
                    onChange={(e) => setReceiverName(e.target.value)}
                    placeholder="Nguyễn Văn An"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
                <div>
                  <label
                    htmlFor="checkout-receiver-phone"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Số điện thoại nhận hàng
                  </label>
                  <input
                    id="checkout-receiver-phone"
                    type="tel"
                    required
                    maxLength={30}
                    value={receiverPhone}
                    onChange={(e) => setReceiverPhone(e.target.value)}
                    placeholder="0901234567"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label
                    htmlFor="checkout-shipping-address"
                    className="mb-1.5 block text-xs font-bold text-[#12303A]"
                  >
                    Địa chỉ giao hàng
                  </label>
                  <input
                    id="checkout-shipping-address"
                    type="text"
                    required
                    maxLength={500}
                    value={shippingAddress}
                    onChange={(e) => setShippingAddress(e.target.value)}
                    placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành"
                    className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                  />
                </div>
              </div>
            )}

            <div>
              <label
                htmlFor="checkout-note"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Ghi chú đơn hàng (tùy chọn)
              </label>
              <textarea
                id="checkout-note"
                rows={2}
                maxLength={1000}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="VD: Giao giờ hành chính, gọi trước khi tới..."
                className="w-full rounded-xl border border-[#12303A]/18 p-3 text-sm"
              />
            </div>
          </section>

          {/* Payment Method */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <CreditCard className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">Phương thức thanh toán</h2>
            </div>

            <div className="space-y-3">
              {(['COD', 'PAYOS'] as PaymentMethod[]).map((method) => {
                const selected = paymentMethod === method
                return (
                  <label
                    key={method}
                    className={`flex cursor-pointer items-start gap-3 rounded-2xl border p-4 transition-colors ${
                      selected
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface-alt)]'
                        : 'border-[#12303A]/12 bg-white hover:bg-[#FAFCFC]'
                    }`}
                  >
                    <input
                      type="radio"
                      name="payment-method"
                      value={method}
                      checked={selected}
                      onChange={() => setPaymentMethod(method)}
                      className="mt-1 h-4 w-4 accent-[var(--color-primary)]"
                    />
                    <div>
                      <p className="text-sm font-bold text-[#12303A]">
                        {PAYMENT_METHOD_LABELS[method]}
                      </p>
                      <p className="mt-0.5 text-xs text-[#4A636C]">
                        {method === 'COD'
                          ? 'Đơn hàng được xác nhận ngay, thanh toán tiền mặt khi nhận hàng.'
                          : 'Chuyển hướng sang cổng thanh toán PayOS (VietQR) để quét mã thanh toán trực tuyến.'}
                      </p>
                    </div>
                  </label>
                )
              })}
            </div>
          </section>
        </div>

        {/* Summary */}
        <aside className="lg:col-span-5">
          <div className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5">
            <h2 className="text-lg font-bold text-[#12303A]">
              Đơn hàng của bạn ({cart.totalQuantity} sản phẩm)
            </h2>

            <div className="max-h-72 space-y-3 overflow-y-auto pr-1">
              {cart.items.map((item) => (
                <div
                  key={item.id}
                  className="flex items-start justify-between gap-3 rounded-2xl bg-[#FAFCFC] p-3 text-xs"
                >
                  <div>
                    <p className="font-bold text-[#12303A]">{item.productName}</p>
                    <p className="mt-0.5 text-[#4A636C]">
                      {item.variantName} × {item.quantity}
                    </p>
                  </div>
                  <span className="font-bold text-[#12303A]">{formatVnd(item.lineTotal)}</span>
                </div>
              ))}
            </div>

            <div className="space-y-2.5 border-t border-[#12303A]/10 pt-4 text-sm">
              <div className="flex justify-between text-[#4A636C]">
                <span>Tạm tính</span>
                <span className="font-semibold text-[#12303A]">{formatVnd(cart.subtotal)}</span>
              </div>
              <div className="flex items-center justify-between text-[#4A636C]">
                <span className="inline-flex items-center gap-1.5">
                  <Truck className="h-4 w-4 text-[var(--color-primary)]" />
                  Phí vận chuyển
                </span>
                <span className="font-semibold text-[#12303A]">
                  {shippingFee === 0 ? 'Miễn phí' : formatVnd(shippingFee)}
                </span>
              </div>
              <div className="flex justify-between border-t border-[#12303A]/10 pt-3 text-base font-bold text-[#12303A]">
                <span>Tổng thanh toán</span>
                <span className="text-[var(--color-primary)]">{formatVnd(total)}</span>
              </div>
            </div>

            <button
              type="submit"
              disabled={checkoutMutation.isPending || redirecting}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white disabled:opacity-60"
            >
              {checkoutMutation.isPending || redirecting
                ? 'Đang xử lý đơn hàng...'
                : paymentMethod === 'PAYOS'
                  ? 'Đặt hàng & Thanh toán PayOS'
                  : 'Đặt hàng'}
            </button>
          </div>
        </aside>
      </form>
    </div>
  )
}
