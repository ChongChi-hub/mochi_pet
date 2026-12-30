import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  Heart,
  Minus,
  Package,
  Plus,
  ShieldAlert,
  ShoppingBag,
  ShoppingCart,
  Star,
} from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { useWishlist } from '../../hooks/useWishlist'
import { cartApi } from '../../lib/cartApi'
import { catalogApi } from '../../lib/catalogApi'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { buildProductJsonLd, useDocumentMeta } from '../../lib/seo'
import { useAuthStore } from '../../stores/authStore'
import {
  formatPriceRange,
  formatVnd,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
} from '../../types/catalog'
import { formatDateTimeVi, getCommerceErrorMessage } from '../../types/commerce'
import { ALLERGEN_LABELS } from '../../types/pet'

export function ProductDetailPage() {
  const { slug = '' } = useParams()
  const queryClient = useQueryClient()
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  const isAuthenticated = Boolean(accessToken && user)
  const isCustomer = isAuthenticated && user?.role === 'CUSTOMER'
  const isAdmin = isAuthenticated && user?.role === 'ADMIN'

  const [selectedVariantId, setSelectedVariantId] = useState<number | null>(null)
  const [activeImageId, setActiveImageId] = useState<number | null>(null)
  const [quantity, setQuantity] = useState(1)
  const [cartSuccess, setCartSuccess] = useState<string | null>(null)
  const [cartError, setCartError] = useState<string | null>(null)
  const [reviewRating, setReviewRating] = useState(5)
  const [reviewComment, setReviewComment] = useState('')
  const [reviewMsg, setReviewMsg] = useState<string | null>(null)
  const [reviewErr, setReviewErr] = useState<string | null>(null)
  const [replyingReviewId, setReplyingReviewId] = useState<number | null>(null)
  const [adminReplyText, setAdminReplyText] = useState('')
  const [adminReplyErr, setAdminReplyErr] = useState<string | null>(null)
  const { isWishlisted, toggleWishlist } = useWishlist()

  const productQuery = useQuery({
    queryKey: ['catalog', 'product', slug],
    queryFn: () => catalogApi.getProductBySlug(slug),
    enabled: Boolean(slug),
  })

  const reviewsQuery = useQuery({
    queryKey: ['catalog', 'product', slug, 'reviews'],
    queryFn: () => catalogApi.getProductReviews(slug),
    enabled: Boolean(slug),
    retry: false,
  })

  const product = productQuery.data
  const reviewsAverage = reviewsQuery.data?.averageRating ?? product?.averageRating ?? 5.0
  const reviewsTotal = reviewsQuery.data?.reviewCount ?? product?.reviewCount ?? 0
  const productJsonLd = useMemo(
    () => (product ? buildProductJsonLd(product, reviewsAverage, reviewsTotal) : null),
    [product, reviewsAverage, reviewsTotal],
  )

  useDocumentMeta({
    title: product ? `${product.name} — Mochi Pet` : 'Chi tiết sản phẩm — Mochi Pet',
    description:
      product?.description?.slice(0, 155) ??
      'Thông tin chi tiết sản phẩm dinh dưỡng & phụ kiện thú cưng chính hãng tại Mochi Pet.',
    robots: 'index, follow',
    canonicalPath: slug ? `/products/${slug}` : '/products',
    jsonLd: productJsonLd,
  })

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

  const reviewMutation = useMutation({
    mutationFn: () =>
      catalogApi.submitProductReview(slug, {
        rating: reviewRating,
        comment: reviewComment.trim() || undefined,
      }),
    onSuccess: (updatedSummary) => {
      queryClient.setQueryData(['catalog', 'product', slug, 'reviews'], updatedSummary)
      void queryClient.invalidateQueries({ queryKey: ['catalog', 'product', slug] })
      void queryClient.invalidateQueries({ queryKey: ['catalog', 'products'] })
      setReviewErr(null)
      setReviewMsg('Đã lưu đánh giá của bạn cho sản phẩm.')
    },
    onError: (err) => {
      setReviewMsg(null)
      setReviewErr(getApiErrorMessage(err, 'Không thể gửi đánh giá lúc này.'))
    },
  })

  const adminReplyMutation = useMutation({
    mutationFn: ({ reviewId, reply }: { reviewId: number; reply: string }) =>
      catalogApi.replyToProductReview(reviewId, { reply }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['catalog', 'product', slug, 'reviews'] })
      void queryClient.invalidateQueries({ queryKey: ['admin', 'reviews'] })
      setReplyingReviewId(null)
      setAdminReplyText('')
      setAdminReplyErr(null)
    },
    onError: (err) => {
      setAdminReplyErr(getApiErrorMessage(err, 'Không thể gửi phản hồi đánh giá.'))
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
  const averageRating = reviewsQuery.data?.averageRating ?? product.averageRating ?? 5.0
  const reviewCount = reviewsQuery.data?.reviewCount ?? product.reviewCount ?? 0
  const reviewsList = reviewsQuery.data?.reviews ?? []
  const ratingCounts = reviewsQuery.data?.ratingCounts ?? {}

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
                src={optimizeCloudinaryImageUrl(displayImage, 640) ?? displayImage}
                srcSet={
                  optimizeCloudinaryImageUrl(displayImage, 480)
                    ? `${optimizeCloudinaryImageUrl(displayImage, 480)} 480w, ${optimizeCloudinaryImageUrl(displayImage, 640)} 640w, ${optimizeCloudinaryImageUrl(displayImage, 900)} 900w`
                    : undefined
                }
                sizes="(max-width: 1024px) 92vw, 560px"
                alt={product.name}
                width={600}
                height={450}
                {...({ fetchpriority: 'high' } as Record<string, string>)}
                decoding="async"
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
                      src={optimizeCloudinaryImageUrl(img.url, 160) ?? img.url}
                      alt={`${product.name} - ảnh ${img.sortOrder + 1}`}
                      width={140}
                      height={140}
                      loading="lazy"
                      decoding="async"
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
              <span className="rounded-full bg-[#FFF7E0] px-3 py-1 text-[#78350F]">
                {TARGET_SPECIES_LABELS[product.targetSpecies]} ·{' '}
                {TARGET_AGE_LABELS[product.targetAgeGroup]}
              </span>
            </div>

            <h1 className="mt-3 text-2xl font-bold text-[#12303A] sm:text-3xl">
              {product.name}
            </h1>

            <div className="mt-2.5 flex flex-wrap items-center gap-2 text-xs">
              <span className="inline-flex items-center gap-1 rounded-full bg-[#FEF3C7] px-3 py-1 font-bold text-[#92400E]">
                <Star className="h-3.5 w-3.5 fill-[#F59E0B] text-[#F59E0B]" />
                <span>{averageRating.toFixed(1)}</span>
              </span>
              <span className="font-medium text-[#4A636C]">
                {reviewCount > 0
                  ? `${reviewCount} đánh giá thực tế`
                  : 'Chưa có đánh giá'}
              </span>
            </div>

            <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
              <p className="text-2xl font-bold text-[var(--color-primary)]">
                {activeVariant
                  ? formatVnd(activeVariant.price)
                  : formatPriceRange(product.minPrice, product.maxPrice)}
              </p>
              <button
                type="button"
                onClick={() => toggleWishlist(product.id)}
                className={`btn-press inline-flex h-10 items-center gap-1.5 rounded-full border px-4 text-xs font-semibold ${
                  isWishlisted(product.id)
                    ? 'border-[#E11D48]/30 bg-[#FFF0EB] text-[#E11D48]'
                    : 'border-[#7C3A1D]/15 bg-white text-[#3D1E10] hover:bg-[var(--color-surface)]'
                }`}
              >
                <Heart
                  className={`h-4 w-4 ${isWishlisted(product.id) ? 'fill-current' : ''}`}
                />
                <span>{isWishlisted(product.id) ? 'Đã thích' : 'Yêu thích'}</span>
              </button>
            </div>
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
                  <span className="text-[#0B6B6A]">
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
                    className="rounded-full bg-[#FFF0EB] px-2.5 py-1 text-xs font-bold text-[#9A3412]"
                  >
                    Chứa: {ALLERGEN_LABELS[tag] ?? tag}
                  </span>
                ))}
              </div>
            ) : (
              <p className="text-xs font-semibold text-[#0B6B6A]">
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

      {/* Customer Product Ratings & Reviews */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs">
        <div className="grid gap-8 lg:grid-cols-12">
          <div className="space-y-4 lg:col-span-5">
            <div>
              <h2 className="text-lg font-bold text-[#12303A]">Đánh giá sản phẩm</h2>
              <p className="mt-1 text-xs text-[#4A636C]">
                Đánh giá thực tế từ khách hàng đã trải nghiệm sản phẩm tại Mochi Pet.
              </p>
            </div>

            <div className="flex items-center gap-4 rounded-2xl bg-[#FFFBEB] p-4 ring-1 ring-[#F59E0B]/25">
              <div className="text-center">
                <p className="text-3xl font-extrabold text-[#B45309]">
                  {averageRating.toFixed(1)}
                </p>
                <div className="mt-1 flex items-center justify-center gap-0.5">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <Star
                      key={star}
                      className={`h-3.5 w-3.5 ${
                        star <= Math.round(averageRating)
                          ? 'fill-[#F59E0B] text-[#F59E0B]'
                          : 'text-[#CBD5E1]'
                      }`}
                    />
                  ))}
                </div>
                <p className="mt-1 text-[11px] font-semibold text-[#78350F]">
                  {reviewCount > 0 ? `${reviewCount} lượt đánh giá` : 'Chưa có lượt đánh giá'}
                </p>
              </div>

              <div className="flex-1 space-y-1.5">
                {[5, 4, 3, 2, 1].map((star) => {
                  const cnt = Number(ratingCounts[String(star)] ?? 0)
                  const pct = reviewCount > 0 ? Math.round((cnt / reviewCount) * 100) : 0
                  return (
                    <div key={star} className="flex items-center gap-2 text-[11px]">
                      <span className="w-7 font-bold text-[#12303A]">{star}★</span>
                      <div className="h-2 flex-1 overflow-hidden rounded-full bg-[#FDE68A]/45">
                        <div
                          className="h-full rounded-full bg-[#F59E0B]"
                          style={{ width: `${pct}%` }}
                        />
                      </div>
                      <span className="w-6 text-right text-[#4A636C]">{cnt}</span>
                    </div>
                  )
                })}
              </div>
            </div>

            {isCustomer ? (
              <div className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4 space-y-3">
                <p className="text-xs font-bold text-[#12303A]">Gửi đánh giá của bạn</p>
                <div className="flex items-center gap-1.5" role="group" aria-label="Chọn số sao">
                  {[1, 2, 3, 4, 5].map((star) => (
                    <button
                      key={star}
                      type="button"
                      aria-label={`Chọn ${star} sao`}
                      onClick={() => setReviewRating(star)}
                      className="rounded-lg p-1 transition-transform hover:scale-110"
                    >
                      <Star
                        className={`h-6 w-6 ${
                          star <= reviewRating
                            ? 'fill-[#F59E0B] text-[#F59E0B]'
                            : 'text-[#CBD5E1]'
                        }`}
                      />
                    </button>
                  ))}
                  <span className="ml-2 text-xs font-bold text-[#12303A]">
                    {reviewRating} sao
                  </span>
                </div>

                <textarea
                  rows={2}
                  maxLength={1000}
                  value={reviewComment}
                  onChange={(e) => setReviewComment(e.target.value)}
                  placeholder="Chia sẻ trải nghiệm thực tế của bé cưng (tùy chọn)..."
                  className="w-full rounded-xl border border-[#12303A]/15 bg-white px-3 py-2 text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />

                {reviewMsg && (
                  <p role="status" className="text-xs font-semibold text-emerald-700">
                    {reviewMsg}
                  </p>
                )}
                {reviewErr && (
                  <p role="alert" className="text-xs font-semibold text-[#9A3412]">
                    {reviewErr}
                  </p>
                )}

                <button
                  type="button"
                  disabled={reviewMutation.isPending}
                  onClick={() => reviewMutation.mutate()}
                  className="btn-press inline-flex h-10 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
                >
                  {reviewMutation.isPending ? 'Đang lưu đánh giá...' : 'Gửi đánh giá'}
                </button>
              </div>
            ) : (
              <p className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-3.5 text-xs text-[#4A636C]">
                {isAuthenticated
                  ? 'Chỉ tài khoản Khách hàng mới có thể gửi đánh giá sản phẩm.'
                  : 'Đăng nhập bằng tài khoản Khách hàng để để lại đánh giá sao cho sản phẩm này.'}
              </p>
            )}
          </div>

          <div className="space-y-3 lg:col-span-7">
            <h3 className="text-sm font-bold text-[#12303A]">
              Nhận xét từ khách hàng ({reviewCount})
            </h3>

            {reviewsList.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#12303A]/15 bg-[#FAFCFC] p-6 text-center text-xs text-[#4A636C]">
                Chưa có nhận xét chi tiết nào cho sản phẩm này.
              </div>
            ) : (
              <div className="space-y-3">
                {reviewsList.map((rev) => (
                  <article
                    key={rev.id}
                    className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4 space-y-2"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-xs font-bold text-[#12303A]">
                          {rev.customerName}
                        </span>
                        {rev.verifiedPurchase && (
                          <span className="rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-bold text-emerald-800">
                            Đã mua tại Mochi Pet
                          </span>
                        )}
                        {rev.mine && (
                          <span className="rounded-full bg-[var(--color-surface)] px-2 py-0.5 text-[10px] font-bold text-[var(--color-primary)]">
                            Đánh giá của bạn
                          </span>
                        )}
                      </div>
                      <span className="text-[11px] text-[#4A636C]">
                        {formatDateTimeVi(rev.updatedAt)}
                      </span>
                    </div>

                    <div className="flex items-center gap-0.5">
                      {[1, 2, 3, 4, 5].map((star) => (
                        <Star
                          key={star}
                          className={`h-3.5 w-3.5 ${
                            star <= rev.rating
                              ? 'fill-[#F59E0B] text-[#F59E0B]'
                              : 'text-[#CBD5E1]'
                          }`}
                        />
                      ))}
                    </div>

                    {rev.comment && (
                      <p className="text-xs leading-relaxed text-[#46616A]">{rev.comment}</p>
                    )}

                    {rev.adminReply && (
                      <div className="rounded-xl border border-[var(--color-primary)]/20 bg-white p-3 text-xs">
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="font-bold text-[var(--color-primary)]">
                            Phản hồi từ Mochi Pet ({rev.adminReplyAuthorName ?? 'Quản trị viên'})
                          </span>
                          {rev.adminRepliedAt && (
                            <span className="text-[11px] text-[#4A636C]">
                              {formatDateTimeVi(rev.adminRepliedAt)}
                            </span>
                          )}
                        </div>
                        <p className="mt-1 leading-relaxed text-[#12303A]">{rev.adminReply}</p>
                      </div>
                    )}

                    {isAdmin && (
                      <div className="pt-1">
                        {replyingReviewId === rev.id ? (
                          <div className="space-y-2 rounded-xl border border-[#12303A]/15 bg-white p-3">
                            <textarea
                              rows={2}
                              maxLength={1000}
                              value={adminReplyText}
                              onChange={(e) => setAdminReplyText(e.target.value)}
                              placeholder="Nhập nội dung phản hồi tới khách hàng..."
                              className="w-full rounded-lg border border-[#12303A]/15 px-3 py-2 text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                            />
                            {adminReplyErr && (
                              <p role="alert" className="text-xs font-semibold text-[#9A3412]">
                                {adminReplyErr}
                              </p>
                            )}
                            <div className="flex items-center gap-2">
                              <button
                                type="button"
                                disabled={adminReplyMutation.isPending}
                                onClick={() => {
                                  if (!adminReplyText.trim()) {
                                    setAdminReplyErr('Vui lòng nhập nội dung phản hồi.')
                                    return
                                  }
                                  adminReplyMutation.mutate({
                                    reviewId: rev.id,
                                    reply: adminReplyText.trim(),
                                  })
                                }}
                                className="inline-flex h-8 items-center rounded-lg bg-[var(--color-primary)] px-3 text-xs font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
                              >
                                {adminReplyMutation.isPending ? 'Đang gửi...' : 'Gửi phản hồi'}
                              </button>
                              <button
                                type="button"
                                onClick={() => {
                                  setReplyingReviewId(null)
                                  setAdminReplyText('')
                                  setAdminReplyErr(null)
                                }}
                                className="inline-flex h-8 items-center rounded-lg border border-[#12303A]/15 px-3 text-xs font-semibold text-[#4A636C] hover:bg-[#F3F6F7]"
                              >
                                Hủy
                              </button>
                            </div>
                          </div>
                        ) : (
                          <button
                            type="button"
                            onClick={() => {
                              setReplyingReviewId(rev.id)
                              setAdminReplyText(rev.adminReply ?? '')
                              setAdminReplyErr(null)
                            }}
                            className="inline-flex items-center rounded-lg border border-[var(--color-primary)]/30 bg-white px-2.5 py-1 text-[11px] font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface-alt)]"
                          >
                            {rev.adminReply ? 'Sửa phản hồi' : 'Phản hồi đánh giá'}
                          </button>
                        )}
                      </div>
                    )}
                  </article>
                ))}
              </div>
            )}
          </div>
        </div>
      </section>
    </div>
  )
}
