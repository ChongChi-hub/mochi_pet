import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  Minus,
  Package,
  Plus,
  ShieldAlert,
  ShoppingBag,
  ShoppingCart,
} from 'lucide-react'
import { getApiErrorMessage } from '../lib/api'
import { cartApi } from '../lib/cartApi'
import { catalogApi } from '../lib/catalogApi'
import { useAuthStore } from '../stores/authStore'
import {
  formatPriceRange,
  formatVnd,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
} from '../types/catalog'
import { getCommerceErrorMessage } from '../types/commerce'
import { ALLERGEN_LABELS } from '../types/pet'

export function ProductDetailPage() {
  const { slug = '' } = useParams()
  const queryClient = useQueryClient()
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  const isAuthenticated = Boolean(accessToken && user)
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER'

  const [selectedVariantId, setSelectedVariantId] = useState<number | null>(null)
  const [activeImageId, setActiveImageId] = useState<number | null>(null)
  const [quantity, setQuantity] = useState(1)
  const [cartSuccess, setCartSuccess] = useState<string | null>(null)
  const [cartError, setCartError] = useState<string | null>(null)

  const productQuery = useQuery({
    queryKey: ['catalog', 'product', slug],
    queryFn: () => catalogApi.getProductBySlug(slug),
    enabled: Boolean(slug),
  })

  const product = productQuery.data

  useEffect(() => {
    if (!product) return
    if (product.variants.length > 0) {
      const firstAvailable = product.variants.find((v) => v.stockQty > 0) ?? product.variants[0]
      setSelectedVariantId(firstAvailable.id)
    } else {
      setSelectedVariantId(null)
    }
    setActiveImageId(product.images[0]?.id ?? null)
    setQuantity(1)
    setCartSuccess(null)
    setCartError(null)
  }, [product])

  const addToCartMutation = useMutation({
    mutationFn: (payload: { variantId: number; quantity: number }) => cartApi.addItem(payload),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['cart'] })
      setCartError(null)
      setCartSuccess('Đã thêm sản phẩm vào giỏ hàng.')
    },
    onError: (err) => {
      setCartSuccess(null)
      setCartError(getCommerceErrorMessage(err, 'Không thể thêm sản phẩm vào giỏ hàng.'))
    },
  })

  if (productQuery.isLoading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải chi tiết sản phẩm...
        </div>
      </div>
    )
  }

  if (productQuery.isError || !product) {
    return (
      <div className="mx-auto max-w-4xl space-y-4 px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            {getApiErrorMessage(productQuery.error, 'Không tìm thấy sản phẩm bạn yêu cầu.')}
          </span>
        </div>
        <Link
          to="/products"
          className="inline-flex items-center gap-2 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại cửa hàng
        </Link>
      </div>
    )
  }

  const activeVariant =
    product.variants.find((v) => v.id === selectedVariantId) ?? product.variants[0] ?? null
  const activeImage =
    product.images.find((img) => img.id === activeImageId) ?? product.images[0] ?? null
  const displayImage = activeImage?.url ?? null

  return (
    <div className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/products"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại danh mục cửa hàng
      </Link>

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Image Gallery */}
        <div className="space-y-3 lg:col-span-6">
          <div className="overflow-hidden rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)]">
            {displayImage ? (
              <img
                src={displayImage}
                alt={product.name}
                className="aspect-[4/3] w-full object-cover"
              />
            ) : (
              <div className="flex aspect-[4/3] w-full items-center justify-center bg-[var(--color-surface)] text-[var(--color-primary)]">
                <ShoppingBag className="h-16 w-16 opacity-60" />
              </div>
            )}
          </div>

          {product.images.length > 1 && (
            <div className="grid grid-cols-4 gap-3">
              {product.images.map((img) => {
                const active = activeImage?.id === img.id
                return (
                  <button
                    key={img.id}
                    type="button"
                    onClick={() => setActiveImageId(img.id)}
                    className={`overflow-hidden rounded-2xl border-2 transition-all ${
                      active
                        ? 'border-[var(--color-primary)] ring-2 ring-[var(--color-primary)]/20'
                        : 'border-transparent opacity-75 hover:opacity-100'
                    }`}
                  >
                    <img
                      src={img.url}
                      alt={`${product.name} - ảnh ${img.sortOrder + 1}`}
                      className="aspect-square w-full object-cover"
                    />
                  </button>
                )
              })}
            </div>
          )}
        </div>

        {/* Product Details */}
        <div className="space-y-6 lg:col-span-6">
          <div>
            <div className="flex flex-wrap items-center gap-2 text-xs font-bold">
              {product.brandName && (
                <span className="rounded-full bg-[var(--color-surface)] px-3 py-1 text-[var(--color-primary)]">
                  {product.brandName}
                </span>
              )}
              <span className="rounded-full bg-[#F3F6F7] px-3 py-1 text-[#12303A]">
                {product.categoryName}
              </span>
              <span className="rounded-full bg-[#FFF7E0] px-3 py-1 text-[#9A6B00]">
                {TARGET_SPECIES_LABELS[product.targetSpecies]} ·{' '}
                {TARGET_AGE_LABELS[product.targetAgeGroup]}
              </span>
            </div>

            <h1 className="mt-3 text-2xl font-bold text-[#12303A] sm:text-3xl">
              {product.name}
            </h1>

            <p className="mt-3 text-2xl font-bold text-[var(--color-primary)]">
              {activeVariant
                ? formatVnd(activeVariant.price)
                : formatPriceRange(product.minPrice, product.maxPrice)}
            </p>
          </div>

          {/* Interactive Variant Selector */}
          <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-bold tracking-wide text-[#12303A] uppercase">
                Chọn quy cách / biến thể
              </span>
              {activeVariant && (
                <span className="font-mono text-xs text-[#4A636C]">SKU: {activeVariant.sku}</span>
              )}
            </div>

            {product.variants.length === 0 ? (
              <p className="mt-2 text-sm text-[#4A636C]">Sản phẩm chưa có biến thể mở bán.</p>
            ) : (
              <div className="mt-3 flex flex-wrap gap-2">
                {product.variants.map((variant) => {
                  const selected = activeVariant?.id === variant.id
                  const soldOut = variant.stockQty <= 0
                  return (
                    <button
                      key={variant.id}
                      type="button"
                      onClick={() => {
                        setSelectedVariantId(variant.id)
                        setQuantity(1)
                        setCartError(null)
                        setCartSuccess(null)
                      }}
                      className={`rounded-xl border px-3.5 py-2 text-left text-xs transition-colors ${
                        selected
                          ? 'border-[var(--color-primary)] bg-[var(--color-surface)] text-[#12303A] ring-1 ring-[var(--color-primary)]'
                          : 'border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[#FAFCFC]'
                      } ${soldOut ? 'opacity-65' : ''}`}
                    >
                      <div className="font-bold">{variant.name}</div>
                      <div className="mt-0.5 text-[11px] font-semibold text-[var(--color-primary)]">
                        {formatVnd(variant.price)}
                      </div>
                    </button>
                  )
                })}
              </div>
            )}

            {activeVariant && (
              <div className="mt-3 flex items-center gap-2 border-t border-[#12303A]/10 pt-3 text-sm font-semibold">
                <Package className="h-4 w-4 text-[var(--color-primary)]" />
                {activeVariant.stockQty > 0 ? (
                  <span className="text-[#0E7C7B]">
                    Còn {activeVariant.stockQty} sản phẩm trong kho
                  </span>
                ) : (
                  <span className="text-[#9A3412]">Hết hàng tạm thời</span>
                )}
              </div>
            )}
          </div>

          {/* Add to Cart Actions */}
          {activeVariant && (
            <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4 space-y-3">
              {!isAuthenticated ? (
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-[var(--color-surface-alt)] px-4 py-3 text-sm">
                  <span className="font-medium text-[#12303A]">
                    Vui lòng đăng nhập tài khoản khách hàng để thêm sản phẩm vào giỏ hàng.
                  </span>
                  <Link
                    to="/login"
                    className="btn-press inline-flex h-9 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                  >
                    Đăng nhập
                  </Link>
                </div>
              ) : (
                <>
                  <div className="flex flex-wrap items-center gap-3">
                    <div className="flex items-center rounded-xl border border-[#12303A]/15 bg-[#FAFCFC]">
                      <button
                        type="button"
                        aria-label="Giảm số lượng"
                        disabled={quantity <= 1 || activeVariant.stockQty <= 0 || !isCustomer}
                        onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                        className="inline-flex h-10 w-10 items-center justify-center text-[#12303A] disabled:opacity-40"
                      >
                        <Minus className="h-4 w-4" />
                      </button>
                      <input
                        type="number"
                        aria-label="Số lượng"
                        min={1}
                        max={Math.max(1, activeVariant.stockQty)}
                        disabled={activeVariant.stockQty <= 0 || !isCustomer}
                        value={quantity}
                        onChange={(e) => {
                          const parsed = Number.parseInt(e.target.value, 10)
                          if (Number.isNaN(parsed)) {
                            setQuantity(1)
                            return
                          }
                          setQuantity(
                            Math.min(Math.max(1, parsed), Math.max(1, activeVariant.stockQty)),
                          )
                        }}
                        className="h-10 w-14 bg-transparent text-center text-sm font-bold text-[#12303A] outline-none"
                      />
                      <button
                        type="button"
                        aria-label="Tăng số lượng"
                        disabled={
                          quantity >= activeVariant.stockQty ||
                          activeVariant.stockQty <= 0 ||
                          !isCustomer
                        }
                        onClick={() =>
                          setQuantity((q) => Math.min(activeVariant.stockQty, q + 1))
                        }
                        className="inline-flex h-10 w-10 items-center justify-center text-[#12303A] disabled:opacity-40"
                      >
                        <Plus className="h-4 w-4" />
                      </button>
                    </div>

                    <button
                      type="button"
                      disabled={
                        !isCustomer ||
                        activeVariant.stockQty <= 0 ||
                        addToCartMutation.isPending
                      }
                      onClick={() =>
                        addToCartMutation.mutate({
                          variantId: activeVariant.id,
                          quantity,
                        })
                      }
                      className="btn-press inline-flex h-10 flex-1 items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-50"
                    >
                      <ShoppingCart className="h-4 w-4" />
                      <span>
                        {addToCartMutation.isPending ? 'Đang thêm...' : 'Thêm vào giỏ hàng'}
                      </span>
                    </button>
                  </div>

                  {!isCustomer && (
                    <p className="text-xs font-medium text-[#9A3412]">
                      Chỉ tài khoản khách hàng mới có thể đặt mua.
                    </p>
                  )}
                </>
              )}

              {cartSuccess && (
                <div
                  role="status"
                  className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] px-3.5 py-2.5 text-xs font-semibold text-[#12303A]"
                >
                  <span>{cartSuccess}</span>
                  <Link
                    to="/cart"
                    className="font-bold text-[var(--color-primary)] underline-offset-2 hover:underline"
                  >
                    Xem giỏ hàng
                  </Link>
                </div>
              )}

              {cartError && (
                <div
                  role="alert"
                  className="flex items-start gap-2 rounded-xl border border-[#FF7A59]/35 bg-[#FFF0EB] px-3.5 py-2.5 text-xs font-medium text-[#9A3412]"
                >
                  <AlertTriangle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
                  <span>{cartError}</span>
                </div>
              )}
            </div>
          )}

          {/* Allergen & Ingredients Warning Box */}
          <div className="rounded-2xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-4 space-y-3">
            <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
              {product.allergenTags.length > 0 ? (
                <ShieldAlert className="h-4 w-4 text-[var(--color-accent)]" />
              ) : (
                <CheckCircle2 className="h-4 w-4 text-[var(--color-primary)]" />
              )}
              <span>Thông tin thành phần &amp; dị ứng</span>
            </div>

            {product.allergenTags.length > 0 ? (
              <div className="flex flex-wrap gap-1.5">
                {product.allergenTags.map((tag) => (
                  <span
                    key={tag}
                    className="rounded-full bg-[#FFF0EB] px-2.5 py-1 text-xs font-bold text-[var(--color-accent)]"
                  >
                    Chứa: {ALLERGEN_LABELS[tag] ?? tag}
                  </span>
                ))}
              </div>
            ) : (
              <p className="text-xs font-semibold text-[#0E7C7B]">
                Không gắn thẻ thành phần dị ứng phổ biến.
              </p>
            )}

            {product.ingredients && (
              <p className="text-xs leading-relaxed text-[#4A636C]">
                <span className="font-bold text-[#12303A]">Thành phần chi tiết: </span>
                {product.ingredients}
              </p>
            )}
          </div>

          {product.description && (
            <div className="rounded-2xl border border-[#12303A]/10 bg-white p-4">
              <h2 className="text-sm font-bold text-[#12303A]">Mô tả sản phẩm</h2>
              <p className="mt-2 whitespace-pre-line text-sm leading-relaxed text-[#4A636C]">
                {product.description}
              </p>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
