import { useMemo } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  ArrowRight,
  Heart,
  PackageCheck,
  ShoppingBag,
  Star,
  Trash2,
} from 'lucide-react'
import { useWishlist } from '../../hooks/useWishlist'
import { catalogApi } from '../../lib/catalogApi'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { useDocumentMeta } from '../../lib/seo'
import { wishlistApi } from '../../lib/wishlistApi'
import {
  formatPriceRange,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
} from '../../types/catalog'

export function WishlistPage() {
  const { wishlistIds, toggleWishlist, isCustomer } = useWishlist()

  useDocumentMeta({
    title: 'Sản phẩm yêu thích (Wishlist) — Mochi Pet',
    description: 'Danh sách các sản phẩm dinh dưỡng, phụ kiện và chăm sóc thú cưng bạn đã lưu tại Mochi Pet.',
    robots: 'noindex, follow',
    canonicalPath: '/wishlist',
  })

  const customerWishlistQuery = useQuery({
    queryKey: ['wishlist', 'items'],
    queryFn: wishlistApi.listWishlist,
    enabled: isCustomer,
  })

  const guestCatalogQuery = useQuery({
    queryKey: ['catalog', 'products', 'wishlist-guest-lookup'],
    queryFn: () => catalogApi.listProducts({ size: 100 }),
    enabled: !isCustomer && wishlistIds.length > 0,
  })

  const products = useMemo(() => {
    if (isCustomer) {
      return customerWishlistQuery.data ?? []
    }
    const all = guestCatalogQuery.data?.items ?? []
    const idSet = new Set(wishlistIds)
    return all.filter((item) => idSet.has(item.id))
  }, [isCustomer, customerWishlistQuery.data, guestCatalogQuery.data?.items, wishlistIds])

  const isLoading = isCustomer
    ? customerWishlistQuery.isLoading
    : wishlistIds.length > 0 && guestCatalogQuery.isLoading

  return (
    <div className="mx-auto max-w-7xl space-y-8 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[#7C3A1D]/12 bg-[#FFFBF6] p-6 sm:p-8">
        <div className="flex items-center gap-3.5">
          <span className="inline-flex h-12 w-12 items-center justify-center rounded-2xl bg-[#FFF0EB] text-[#E11D48] ring-1 ring-[#E11D48]/15">
            <Heart className="h-6 w-6 fill-current" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#3D1E10] sm:text-3xl">
              Danh sách yêu thích
            </h1>
            <p className="mt-1 text-sm text-[#6B4E3D]">
              {products.length > 0
                ? `Bạn đang lưu ${products.length} sản phẩm yêu thích cho bé cưng.`
                : 'Lưu lại những sản phẩm bạn quan tâm để dễ dàng so sánh và đặt mua sau.'}
            </p>
          </div>
        </div>

        <Link
          to="/products"
          className="btn-press inline-flex h-10 items-center gap-2 rounded-full bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
        >
          <ShoppingBag className="h-4 w-4" />
          <span>Khám phá thêm sản phẩm</span>
        </Link>
      </div>

      {isLoading ? (
        <div className="rounded-3xl border border-[#7C3A1D]/10 bg-[#FAF6F0] p-12 text-center text-sm font-semibold text-[#6B4E3D]">
          Đang tải danh sách sản phẩm yêu thích...
        </div>
      ) : products.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#7C3A1D]/20 bg-[#FAF6F0] p-12 text-center">
          <Heart className="mx-auto h-10 w-10 text-[#E11D48]/60" />
          <h2 className="mt-3 text-lg font-bold text-[#3D1E10]">
            Chưa có sản phẩm yêu thích nào
          </h2>
          <p className="mt-1 text-sm text-[#6B4E3D]">
            Hãy bấm biểu tượng trái tim trên bất kỳ sản phẩm nào ở cửa hàng để lưu vào đây nhé.
          </p>
          <Link
            to="/products"
            className="btn-press mt-5 inline-flex h-10 items-center gap-2 rounded-full bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
          >
            <span>Đi tới cửa hàng</span>
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>
      ) : (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {products.map((product) => (
            <article
              key={product.id}
              className="card-lift group flex flex-col overflow-hidden rounded-3xl border border-[#7C3A1D]/12 bg-white transition-all hover:border-dashed hover:border-[var(--color-accent)]"
            >
              <div className="relative overflow-hidden bg-[var(--color-surface-alt)]">
                <Link to={`/products/${product.slug}`} className="block">
                  {product.thumbnailUrl ? (
                    <img
                      src={optimizeCloudinaryImageUrl(product.thumbnailUrl, 480) ?? product.thumbnailUrl}
                      alt={product.name}
                      width={400}
                      height={300}
                      loading="lazy"
                      decoding="async"
                      className="photo-zoom aspect-[4/3] w-full object-cover"
                    />
                  ) : (
                    <div className="flex aspect-[4/3] w-full items-center justify-center bg-[var(--color-surface)] text-[var(--color-primary)]">
                      <ShoppingBag className="h-10 w-10 opacity-60" />
                    </div>
                  )}
                </Link>

                <button
                  type="button"
                  aria-label={`Bỏ ${product.name} khỏi yêu thích`}
                  onClick={() => toggleWishlist(product.id)}
                  className="btn-press absolute top-3 right-3 z-20 inline-flex h-9 w-9 items-center justify-center rounded-full bg-white/95 text-[#E11D48] shadow-md ring-1 ring-[#12303A]/10 hover:bg-[#FFF0EB]"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>

              <div className="flex flex-1 flex-col p-5">
                <div className="flex flex-wrap gap-1.5 text-[11px] font-bold">
                  {product.brandName && (
                    <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[var(--color-primary)]">
                      {product.brandName}
                    </span>
                  )}
                  <span className="rounded-full bg-[#FAF6F0] px-2.5 py-0.5 text-[#6B4E3D]">
                    {TARGET_SPECIES_LABELS[product.targetSpecies]}
                  </span>
                </div>

                <h2 className="mt-2.5 line-clamp-2 text-base font-bold text-[#3D1E10]">
                  <Link
                    to={`/products/${product.slug}`}
                    className="hover:text-[var(--color-primary)]"
                  >
                    {product.name}
                  </Link>
                </h2>

                <p className="mt-1 text-xs text-[#6B4E3D]">
                  {product.categoryName} · {TARGET_AGE_LABELS[product.targetAgeGroup]}
                </p>

                <div className="mt-auto space-y-2 pt-4">
                  <div className="inline-flex items-center gap-1 rounded-full bg-[#FEF3C7] px-2 py-0.5 text-[11px] font-bold text-[#92400E]">
                    <Star className="h-3 w-3 fill-[#F59E0B] text-[#F59E0B]" />
                    <span>{(product.averageRating ?? 5.0).toFixed(1)}</span>
                    <span className="font-medium text-[#78350F]">
                      ({product.reviewCount ?? 0})
                    </span>
                  </div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-sm font-bold text-[var(--color-primary)]">
                      {formatPriceRange(product.minPrice, product.maxPrice)}
                    </span>
                    <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#6B4E3D]">
                      <PackageCheck className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                      {product.totalStock > 0 ? `Còn ${product.totalStock}` : 'Hết hàng'}
                    </span>
                  </div>
                  <Link
                    to={`/products/${product.slug}`}
                    className="btn-press mt-2 inline-flex h-9 w-full items-center justify-center gap-1.5 rounded-full bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                  >
                    <ShoppingBag className="h-3.5 w-3.5" />
                    <span>Xem &amp; Thêm giỏ hàng</span>
                  </Link>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
