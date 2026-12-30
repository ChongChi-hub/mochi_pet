import { useState } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowRight,
  Minus,
  Plus,
  ShoppingBag,
  Tag,
  Trash2,
  Truck,
} from 'lucide-react'
import { cartApi } from '../../lib/cartApi'
import { MochiMascot } from '../../components/MochiMascot'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { voucherApi } from '../../lib/voucherApi'
import { formatVnd } from '../../types/catalog'
import {
  calculateShippingFee,
  FREE_SHIPPING_THRESHOLD,
  getCommerceErrorMessage,
  type CartResponse,
} from '../../types/commerce'

export function CartPage() {
  const queryClient = useQueryClient()
  const [actionError, setActionError] = useState<string | null>(null)

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
  })

  const availableVouchersQuery = useQuery({
    queryKey: ['vouchers', 'available'],
    queryFn: voucherApi.listAvailableVouchers,
    staleTime: 0,
    refetchOnMount: 'always',
  })
  const availableVouchers = availableVouchersQuery.data ?? []

  const syncCart = (updated: CartResponse) => {
    queryClient.setQueryData(['cart'], updated)
    setActionError(null)
  }

  const updateQtyMutation = useMutation({
    mutationFn: ({ itemId, quantity }: { itemId: number; quantity: number }) =>
      cartApi.updateItemQuantity(itemId, quantity),
    onSuccess: syncCart,
    onError: (err) => {
      setActionError(getCommerceErrorMessage(err, 'Không thể cập nhật số lượng sản phẩm.'))
    },
  })

  const removeItemMutation = useMutation({
    mutationFn: (itemId: number) => cartApi.removeItem(itemId),
    onSuccess: syncCart,
    onError: (err) => {
      setActionError(getCommerceErrorMessage(err, 'Không thể xóa sản phẩm khỏi giỏ hàng.'))
    },
  })

  const clearCartMutation = useMutation({
    mutationFn: () => cartApi.clearCart(),
    onSuccess: syncCart,
    onError: (err) => {
      setActionError(getCommerceErrorMessage(err, 'Không thể xóa toàn bộ giỏ hàng.'))
    },
  })

  if (cartQuery.isLoading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải giỏ hàng...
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
  const isMutating =
    updateQtyMutation.isPending || removeItemMutation.isPending || clearCartMutation.isPending

  if (cart.items.length === 0) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center shadow-xs">
          <div className="mx-auto flex h-24 w-24 items-center justify-center rounded-3xl bg-[var(--color-surface)] p-2">
            <MochiMascot variant="eat" className="h-20 w-16" />
          </div>
          <h1 className="mt-4 text-2xl font-bold text-[#12303A]">Giỏ hàng của Sen đang trống</h1>
          <p className="mt-2 text-sm text-[#4A636C]">
            Sen hãy chọn thức ăn, phụ kiện hoặc đồ dùng chăm sóc phù hợp cho Boss nhé.
          </p>
          <Link
            to="/products"
            className="btn-press mt-6 inline-flex h-11 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white"
          >
            <ShoppingBag className="h-4 w-4" />
            <span>Khám phá cửa hàng</span>
          </Link>
        </div>
      </div>
    )
  }

  const hasInvalidItem = cart.items.some(
    (item) => !item.available || item.stockQty <= 0 || item.quantity > item.stockQty,
  )
  const estimatedShipping = calculateShippingFee(cart.subtotal)
  const estimatedTotal = cart.subtotal + estimatedShipping
  const remainingForFreeShip = Math.max(0, FREE_SHIPPING_THRESHOLD - cart.subtotal)
  const freeShipPercent = Math.min(
    100,
    Math.round((cart.subtotal / FREE_SHIPPING_THRESHOLD) * 100),
  )

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">Giỏ hàng của bạn</h1>
          <p className="mt-1 text-sm text-[#4A636C]">
            Hiện có {cart.totalQuantity} sản phẩm trong giỏ hàng.
          </p>
        </div>
        <button
          type="button"
          disabled={isMutating}
          onClick={() => clearCartMutation.mutate()}
          className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#FF7A59]/35 bg-[#FFF0EB] px-4 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA] disabled:opacity-50"
        >
          <Trash2 className="h-4 w-4" />
          <span>Xóa toàn bộ giỏ hàng</span>
        </button>
      </div>

      {actionError && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{actionError}</span>
        </div>
      )}

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Cart Items */}
        <section className="space-y-4 lg:col-span-8">
          {cart.items.map((item) => {
            const isUnavailable = !item.available
            const isOutOfStock = item.stockQty <= 0
            const exceedsStock = item.quantity > item.stockQty

            return (
              <article
                key={item.id}
                className="flex flex-col gap-4 rounded-3xl border border-[#12303A]/10 bg-white p-4 shadow-xs sm:flex-row sm:items-center sm:justify-between"
              >
                <div className="flex items-start gap-4">
                  <Link
                    to={`/products/${item.productSlug}`}
                    className="flex h-20 w-20 shrink-0 items-center justify-center overflow-hidden rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]"
                  >
                    {item.imageUrl ? (
                      <img
                        src={optimizeCloudinaryImageUrl(item.imageUrl, 200) ?? item.imageUrl}
                        alt={item.productName}
                        width={80}
                        height={80}
                        loading="lazy"
                        decoding="async"
                        className="h-full w-full object-cover"
                      />
                    ) : (
                      <ShoppingBag className="h-7 w-7 opacity-70" />
                    )}
                  </Link>

                  <div className="space-y-1">
                    <Link
                      to={`/products/${item.productSlug}`}
                      className="text-base font-bold text-[#12303A] hover:text-[var(--color-primary)]"
                    >
                      {item.productName}
                    </Link>
                    <p className="text-xs text-[#4A636C]">
                      Phân loại: <span className="font-semibold text-[#12303A]">{item.variantName}</span>{' '}
                      · SKU: <span className="font-mono">{item.sku}</span>
                    </p>
                    <p className="text-sm font-bold text-[var(--color-primary)]">
                      {formatVnd(item.unitPrice)}
                    </p>

                    <div className="pt-1">
                      {isUnavailable ? (
                        <span className="inline-flex rounded-full bg-[#FFF0EB] px-2.5 py-0.5 text-[11px] font-bold text-[#9A3412]">
                          Ngừng kinh doanh
                        </span>
                      ) : isOutOfStock ? (
                        <span className="inline-flex rounded-full bg-[#FFF0EB] px-2.5 py-0.5 text-[11px] font-bold text-[#9A3412]">
                          Hết hàng
                        </span>
                      ) : exceedsStock ? (
                        <span className="inline-flex rounded-full bg-[#FFF7E0] px-2.5 py-0.5 text-[11px] font-bold text-[#78350F]">
                          Vượt tồn kho (chỉ còn {item.stockQty})
                        </span>
                      ) : (
                        <span className="inline-flex rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[11px] font-semibold text-[#0B6B6A]">
                          Còn {item.stockQty} sản phẩm
                        </span>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                  <div className="flex items-center gap-2">
                    <div className="flex items-center rounded-xl border border-[#12303A]/15 bg-[#FAFCFC]">
                      <button
                        type="button"
                        aria-label={`Giảm số lượng ${item.productName}`}
                        disabled={isMutating}
                        onClick={() =>
                          updateQtyMutation.mutate({
                            itemId: item.id,
                            quantity: Math.max(0, item.quantity - 1),
                          })
                        }
                        className="inline-flex h-9 w-9 items-center justify-center text-[#12303A] disabled:opacity-40"
                      >
                        <Minus className="h-3.5 w-3.5" />
                      </button>
                      <span className="min-w-[2.25rem] text-center text-sm font-bold text-[#12303A]">
                        {item.quantity}
                      </span>
                      <button
                        type="button"
                        aria-label={`Tăng số lượng ${item.productName}`}
                        disabled={isMutating || isUnavailable || item.quantity >= item.stockQty}
                        onClick={() =>
                          updateQtyMutation.mutate({
                            itemId: item.id,
                            quantity: item.quantity + 1,
                          })
                        }
                        className="inline-flex h-9 w-9 items-center justify-center text-[#12303A] disabled:opacity-40"
                      >
                        <Plus className="h-3.5 w-3.5" />
                      </button>
                    </div>

                    <button
                      type="button"
                      aria-label={`Xóa ${item.productName}`}
                      disabled={isMutating}
                      onClick={() => removeItemMutation.mutate(item.id)}
                      className="inline-flex h-9 w-9 items-center justify-center rounded-xl border border-[#FF7A59]/30 text-[#9A3412] hover:bg-[#FFF0EB] disabled:opacity-40"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>

                  <p className="text-base font-bold text-[#12303A]">
                    {formatVnd(item.lineTotal)}
                  </p>
                </div>
              </article>
            )
          })}
        </section>

        {/* Order Summary */}
        <aside className="space-y-4 lg:col-span-4">
          <div className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5">
            <h2 className="text-lg font-bold text-[#12303A]">Tóm tắt đơn hàng</h2>

            {/* Free shipping progress */}
            <div className="rounded-2xl border border-[var(--color-primary)]/20 bg-[var(--color-surface-alt)] p-4 space-y-2.5">
              <div className="flex items-start gap-2 text-xs font-semibold text-[#12303A]">
                <Truck className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
                {remainingForFreeShip > 0 ? (
                  <span>
                    Mua thêm{' '}
                    <strong className="text-[var(--color-primary)]">
                      {formatVnd(remainingForFreeShip)}
                    </strong>{' '}
                    để được miễn phí vận chuyển (từ {formatVnd(FREE_SHIPPING_THRESHOLD)}).
                  </span>
                ) : (
                  <span className="text-[#0B6B6A]">
                    Đã đạt điều kiện miễn phí vận chuyển cho đơn từ{' '}
                    {formatVnd(FREE_SHIPPING_THRESHOLD)}.
                  </span>
                )}
              </div>
              <div className="h-2 w-full overflow-hidden rounded-full bg-white">
                <div
                  className="h-full rounded-full bg-[var(--color-primary)] transition-all"
                  style={{ width: `${freeShipPercent}%` }}
                />
              </div>
            </div>

            <div aria-live="polite" className="space-y-2.5 border-t border-[#12303A]/10 pt-4 text-sm">
              <div className="flex justify-between text-[#4A636C]">
                <span>Tạm tính</span>
                <span className="font-semibold text-[#12303A]">{formatVnd(cart.subtotal)}</span>
              </div>
              <div className="flex justify-between text-[#4A636C]">
                <span>Phí vận chuyển ước tính</span>
                <span className="font-semibold text-[#12303A]">
                  {estimatedShipping === 0 ? 'Miễn phí' : formatVnd(estimatedShipping)}
                </span>
              </div>
              <div className="flex justify-between border-t border-[#12303A]/10 pt-3 text-base font-bold text-[#12303A]">
                <span>Tổng cộng dự kiến</span>
                <span className="text-[var(--color-primary)]">{formatVnd(estimatedTotal)}</span>
              </div>
            </div>

            {availableVouchers.length > 0 && (
              <div className="rounded-2xl border border-[#0B6B6A]/20 bg-[#FAFCFC] p-3.5 space-y-2">
                <div className="flex items-center gap-1.5 text-xs font-bold text-[#12303A]">
                  <Tag className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                  <span>Coupon hiện có ({availableVouchers.length})</span>
                </div>
                <div className="space-y-1.5">
                  {availableVouchers.map((v) => {
                    const discountText =
                      v.discountType === 'PERCENT'
                        ? `Giảm ${v.discountValue}%${
                            v.maxDiscountAmount ? ` (tối đa ${formatVnd(v.maxDiscountAmount)})` : ''
                          }`
                        : `Giảm ${formatVnd(v.discountValue)}`
                    return (
                      <div
                        key={v.id}
                        className="flex items-center justify-between gap-2 rounded-xl border border-[#12303A]/10 bg-white px-2.5 py-2 text-[11px]"
                      >
                        <div className="min-w-0">
                          <span className="font-mono font-bold text-[var(--color-primary)]">
                            {v.code}
                          </span>{' '}
                          <span className="text-[#4A636C]">· {discountText}</span>
                          <p className="text-[10px] text-[#4A636C]">
                            {v.minOrderAmount != null && v.minOrderAmount > 0
                              ? `Đơn từ ${formatVnd(v.minOrderAmount)} · Số lượng: ${v.remainingCount}`
                              : `Số lượng: ${v.remainingCount}`}
                          </p>
                        </div>
                        {!hasInvalidItem && (
                          <Link
                            to={`/checkout?voucher=${encodeURIComponent(v.code)}`}
                            className="shrink-0 rounded-lg bg-[var(--color-surface)] px-2.5 py-1 text-[10px] font-bold text-[var(--color-primary)] hover:bg-[#CBEAE5]"
                          >
                            Dùng mã
                          </Link>
                        )}
                      </div>
                    )
                  })}
                </div>
              </div>
            )}

            {hasInvalidItem ? (
              <div className="space-y-2.5">
                <button
                  type="button"
                  disabled
                  className="inline-flex h-11 w-full items-center justify-center rounded-xl bg-[#12303A]/20 px-5 text-sm font-semibold text-[#12303A]/60"
                >
                  Tiến hành thanh toán
                </button>
                <p className="text-xs font-medium text-[#9A3412]">
                  Vui lòng xóa hoặc điều chỉnh các sản phẩm hết hàng / vượt tồn kho trước khi thanh
                  toán.
                </p>
              </div>
            ) : (
              <Link
                to="/checkout"
                className="btn-press inline-flex h-11 w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
              >
                <span>Tiến hành thanh toán</span>
                <ArrowRight className="h-4 w-4" />
              </Link>
            )}
          </div>
        </aside>
      </div>
    </div>
  )
}
