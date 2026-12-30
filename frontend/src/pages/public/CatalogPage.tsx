import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AlertTriangle,
  Heart,
  PackageCheck,
  PawPrint,
  RotateCcw,
  Search,
  ShieldCheck,
  ShoppingBag,
  Star,
} from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { useWishlist } from '../../hooks/useWishlist'
import { MochiMascot } from '../../components/MochiMascot'
import { catalogApi } from '../../lib/catalogApi'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { petApi } from '../../lib/petApi'
import { useDocumentMeta } from '../../lib/seo'
import { useAuthStore } from '../../stores/authStore'
import {
  flattenCategories,
  formatPriceRange,
  PRODUCT_SORT_LABELS,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
  type ProductSortOption,
  type TargetAgeGroup,
  type TargetSpecies,
} from '../../types/catalog'
import { ALLERGEN_LABELS, ALLERGEN_TAGS, type AllergenTag } from '../../types/pet'

const PAGE_SIZE = 12

export function CatalogPage() {
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  const isCustomer = Boolean(accessToken && user?.role === 'CUSTOMER')

  const [searchParams] = useSearchParams()
  const initialCategorySlug = searchParams.get('category') ?? ''
  const initialQuery = searchParams.get('q') ?? ''

  const [q, setQ] = useState(initialQuery)
  const [categoryId, setCategoryId] = useState<string>('')
  const [brandId, setBrandId] = useState<string>('')
  const [species, setSpecies] = useState<TargetSpecies | ''>('')
  const [ageGroup, setAgeGroup] = useState<TargetAgeGroup | ''>('')
  const [minPrice, setMinPrice] = useState('')
  const [maxPrice, setMaxPrice] = useState('')
  const [sort, setSort] = useState<ProductSortOption>('newest')
  const [selectedPetId, setSelectedPetId] = useState<number | null>(null)
  const [excludeAllergens, setExcludeAllergens] = useState<AllergenTag[]>([])
  const [page, setPage] = useState(0)
  const { isWishlisted, toggleWishlist } = useWishlist()

  useDocumentMeta({
    title: 'Cửa hàng sản phẩm cho Boss — Mochi Pet',
    description:
      'Khám phá thức ăn, pate, sữa tắm và phụ kiện chính hãng với bộ lọc loại trừ thành phần dị ứng theo hồ sơ Boss tại Mochi Pet.',
    robots: 'index, follow',
    canonicalPath: '/products',
  })

  const categoriesQuery = useQuery({
    queryKey: ['catalog', 'categories'],
    queryFn: catalogApi.listCategories,
  })

  const brandsQuery = useQuery({
    queryKey: ['catalog', 'brands'],
    queryFn: catalogApi.listBrands,
  })

  const petsQuery = useQuery({
    queryKey: ['pets', 'storefront-filter'],
    queryFn: petApi.listPets,
    enabled: isCustomer,
    retry: false,
  })

  const flatCategories = useMemo(
    () => flattenCategories(categoriesQuery.data ?? []),
    [categoriesQuery.data],
  )

  useEffect(() => {
    setQ(initialQuery)
    setPage(0)
  }, [initialQuery])

  useEffect(() => {
    if (!initialCategorySlug || flatCategories.length === 0) return
    const matched = flatCategories.find((c) => c.slug === initialCategorySlug)
    if (matched) {
      setCategoryId(String(matched.id))
      setPage(0)
    }
  }, [initialCategorySlug, flatCategories])

  const parsedMinPrice = minPrice.trim() ? Number(minPrice) : undefined
  const parsedMaxPrice = maxPrice.trim() ? Number(maxPrice) : undefined

  const productsQuery = useQuery({
    queryKey: [
      'catalog',
      'products',
      {
        q,
        categoryId,
        brandId,
        species,
        ageGroup,
        minPrice: parsedMinPrice,
        maxPrice: parsedMaxPrice,
        excludeAllergens,
        sort,
        page,
      },
    ],
    queryFn: () =>
      catalogApi.listProducts({
        q: q || undefined,
        categoryId: categoryId ? Number(categoryId) : undefined,
        brandId: brandId ? Number(brandId) : undefined,
        species: species || undefined,
        ageGroup: ageGroup || undefined,
        minPrice:
          parsedMinPrice !== undefined && !Number.isNaN(parsedMinPrice)
            ? parsedMinPrice
            : undefined,
        maxPrice:
          parsedMaxPrice !== undefined && !Number.isNaN(parsedMaxPrice)
            ? parsedMaxPrice
            : undefined,
        excludeAllergens,
        sort,
        page,
        size: PAGE_SIZE,
      }),
  })

  const pets = petsQuery.data ?? []
  const products = productsQuery.data?.items ?? []
  const meta = productsQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  const toggleAllergen = (tag: AllergenTag) => {
    setSelectedPetId(null)
    setPage(0)
    setExcludeAllergens((prev) =>
      prev.includes(tag) ? prev.filter((item) => item !== tag) : [...prev, tag],
    )
  }

  const handleSelectPetFilter = (petId: number, petAllergens: AllergenTag[]) => {
    setPage(0)
    if (selectedPetId === petId) {
      setSelectedPetId(null)
      setExcludeAllergens([])
      return
    }
    setSelectedPetId(petId)
    setExcludeAllergens(petAllergens)
  }

  const handleResetFilters = () => {
    setQ('')
    setCategoryId('')
    setBrandId('')
    setSpecies('')
    setAgeGroup('')
    setMinPrice('')
    setMaxPrice('')
    setSort('newest')
    setSelectedPetId(null)
    setExcludeAllergens([])
    setPage(0)
  }

  return (
    <div className="bg-white pb-16">
      <section
        className="border-b border-[#12303A]/8 py-10"
        style={{ backgroundColor: 'var(--color-hero-bg)' }}
      >
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
            <div>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[var(--color-primary)]">
                <ShoppingBag className="h-3.5 w-3.5 text-[var(--color-accent)]" />
                Cửa hàng chính hãng Mochi Pet
              </span>
              <h1 className="mt-3 text-3xl font-bold text-[#12303A] sm:text-4xl">
                Cửa hàng dinh dưỡng &amp; phụ kiện cho Boss
              </h1>
              <p className="mt-2 max-w-2xl text-sm text-[#4A636C] sm:text-base">
                Khám phá thực phẩm, sữa tắm và phụ kiện chính hãng với bộ lọc loại trừ thành phần dị ứng theo hồ sơ Boss.
              </p>
            </div>
            <div className="flex items-center gap-2 text-xs font-semibold text-[#4A636C]">
              <ShoppingBag className="h-4 w-4 text-[var(--color-primary)]" />
              <span>{meta ? `${meta.total} sản phẩm đang mở bán` : 'Đang đồng bộ danh mục'}</span>
            </div>
          </div>
        </div>
      </section>

      <div className="mx-auto mt-8 max-w-7xl space-y-6 px-4 sm:px-6 lg:px-8">
        {/* Pet-Aware Safety Bar for Customers */}
        {isCustomer && (
          <section className="rounded-3xl border border-[var(--color-primary)]/20 bg-[var(--color-surface-alt)] p-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <MochiMascot variant="ball" className="hidden h-12 w-10 shrink-0 sm:block" />
                <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[var(--color-primary)] text-white sm:hidden">
                  <PawPrint className="h-4 w-4" />
                </span>
                <div>
                  <h2 className="text-base font-bold text-[#12303A]">
                    Lọc nhanh an toàn theo hồ sơ Boss của Sen
                  </h2>
                  <p className="text-xs text-[#4A636C]">
                    Chọn Boss để tự động loại trừ các sản phẩm chứa thành phần Boss bị dị ứng.
                  </p>
                </div>
              </div>
              <Link
                to="/pets"
                className="text-xs font-semibold text-[var(--color-primary)] underline underline-offset-4"
              >
                Quản lý hồ sơ Boss
              </Link>
            </div>

            {petsQuery.isLoading && (
              <p className="mt-3 text-xs text-[#4A636C]">Đang tải hồ sơ Boss...</p>
            )}

            {petsQuery.isError && (
              <p role="alert" className="mt-3 text-xs font-medium text-[#9A3412]">
                Không thể tải hồ sơ Boss lúc này. Sen vẫn có thể lọc dị ứng thủ công bên dưới.
              </p>
            )}

            {!petsQuery.isLoading && !petsQuery.isError && pets.length === 0 && (
              <p className="mt-3 text-xs text-[#4A636C]">
                Sen chưa thêm hồ sơ Boss nào. Thêm Boss để dùng tính năng lọc dị ứng một chạm.
              </p>
            )}

            {pets.length > 0 && (
              <div className="mt-3 flex flex-wrap gap-2">
                {pets.map((pet) => {
                  const active = selectedPetId === pet.id
                  return (
                    <button
                      key={pet.id}
                      type="button"
                      onClick={() => handleSelectPetFilter(pet.id, pet.allergenTags)}
                      className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-xs font-semibold transition-colors ${
                        active
                          ? 'border-[var(--color-primary)] bg-[var(--color-primary)] text-white'
                          : 'border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
                      }`}
                    >
                      <ShieldCheck className="h-3.5 w-3.5" />
                      <span>Lọc an toàn cho bé {pet.name}</span>
                      {pet.allergenTags.length > 0 ? (
                        <span
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            active ? 'bg-white/20 text-white' : 'bg-[#FFF0EB] text-[#9A3412]'
                          }`}
                        >
                          Tránh {pet.allergenTags.map((t) => ALLERGEN_LABELS[t] ?? t).join(', ')}
                        </span>
                      ) : (
                        <span className="rounded-full bg-[#F3F6F7] px-2 py-0.5 text-[10px] text-[#4A636C]">
                          Không có dị ứng
                        </span>
                      )}
                    </button>
                  )
                })}
              </div>
            )}
          </section>
        )}

        {/* Filter Panel */}
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label
                htmlFor="catalog-search"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Tìm kiếm sản phẩm
              </label>
              <div className="relative">
                <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
                <input
                  id="catalog-search"
                  type="search"
                  value={q}
                  onChange={(e) => {
                    setQ(e.target.value)
                    setPage(0)
                  }}
                  placeholder="Tên sản phẩm, thành phần..."
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white pr-3 pl-9 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
                />
              </div>
            </div>

            <div>
              <label
                htmlFor="catalog-category"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Danh mục
              </label>
              <select
                id="catalog-category"
                value={categoryId}
                onChange={(e) => {
                  setCategoryId(e.target.value)
                  setPage(0)
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              >
                <option value="">Tất cả danh mục</option>
                {flatCategories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.label}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="catalog-brand"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Thương hiệu
              </label>
              <select
                id="catalog-brand"
                value={brandId}
                onChange={(e) => {
                  setBrandId(e.target.value)
                  setPage(0)
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              >
                <option value="">Tất cả thương hiệu</option>
                {(brandsQuery.data ?? []).map((brand) => (
                  <option key={brand.id} value={brand.id}>
                    {brand.name}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="catalog-species"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Loài Boss
              </label>
              <select
                id="catalog-species"
                value={species}
                onChange={(e) => {
                  setSpecies(e.target.value as TargetSpecies | '')
                  setPage(0)
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              >
                <option value="">Tất cả loài</option>
                {(['DOG', 'CAT', 'ALL'] as TargetSpecies[]).map((sp) => (
                  <option key={sp} value={sp}>
                    {TARGET_SPECIES_LABELS[sp]}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label htmlFor="catalog-age" className="mb-1.5 block text-xs font-bold text-[#12303A]">
                Độ tuổi
              </label>
              <select
                id="catalog-age"
                value={ageGroup}
                onChange={(e) => {
                  setAgeGroup(e.target.value as TargetAgeGroup | '')
                  setPage(0)
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              >
                <option value="">Mọi độ tuổi</option>
                {(['PUPPY_KITTEN', 'ADULT', 'SENIOR', 'ALL'] as TargetAgeGroup[]).map((ag) => (
                  <option key={ag} value={ag}>
                    {TARGET_AGE_LABELS[ag]}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label
                htmlFor="catalog-min-price"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Giá tối thiểu (VND)
              </label>
              <input
                id="catalog-min-price"
                type="number"
                min={0}
                value={minPrice}
                onChange={(e) => {
                  setMinPrice(e.target.value)
                  setPage(0)
                }}
                placeholder="VD: 50000"
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="catalog-max-price"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Giá tối đa (VND)
              </label>
              <input
                id="catalog-max-price"
                type="number"
                min={0}
                value={maxPrice}
                onChange={(e) => {
                  setMaxPrice(e.target.value)
                  setPage(0)
                }}
                placeholder="VD: 500000"
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              />
            </div>

            <div>
              <label
                htmlFor="catalog-sort"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Sắp xếp
              </label>
              <select
                id="catalog-sort"
                value={sort}
                onChange={(e) => {
                  setSort(e.target.value as ProductSortOption)
                  setPage(0)
                }}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm text-[#12303A] focus:border-[var(--color-primary)] focus:outline-none"
              >
                {(Object.keys(PRODUCT_SORT_LABELS) as ProductSortOption[]).map((opt) => (
                  <option key={opt} value={opt}>
                    {PRODUCT_SORT_LABELS[opt]}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="mt-4 border-t border-[#12303A]/10 pt-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <span className="text-xs font-bold text-[#12303A]">
                Loại trừ thành phần dị ứng:
              </span>
              <button
                type="button"
                onClick={handleResetFilters}
                className="inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-xs font-semibold text-[#4A636C] hover:bg-[#F3F6F7] hover:text-[#12303A]"
              >
                <RotateCcw className="h-3.5 w-3.5" />
                Đặt lại bộ lọc
              </button>
            </div>
            <div className="mt-2.5 flex flex-wrap gap-2">
              {ALLERGEN_TAGS.map((tag) => {
                const selected = excludeAllergens.includes(tag)
                return (
                  <button
                    key={tag}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => toggleAllergen(tag)}
                    className={`rounded-full border px-3 py-1 text-xs font-semibold transition-colors ${
                      selected
                        ? 'border-[var(--color-accent)] bg-[#FFF0EB] text-[#9A3412]'
                        : 'border-[#12303A]/15 bg-white text-[#4A636C] hover:border-[var(--color-primary)]/40 hover:text-[#12303A]'
                    }`}
                  >
                    {selected ? `Tránh ${ALLERGEN_LABELS[tag]}` : ALLERGEN_LABELS[tag]}
                  </button>
                )
              })}
            </div>
          </div>
        </section>

        {/* States */}
        {productsQuery.isError && (
          <div
            role="alert"
            className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
          >
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>
              {getApiErrorMessage(productsQuery.error, 'Không thể tải danh sách sản phẩm.')}
            </span>
          </div>
        )}

        {productsQuery.isLoading && (
          <div className="flex min-h-[420px] items-center justify-center rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
            Đang tải danh mục sản phẩm...
          </div>
        )}

        {!productsQuery.isLoading && !productsQuery.isError && products.length === 0 && (
          <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center">
            <ShoppingBag className="mx-auto h-10 w-10 text-[#4A636C]/70" />
            <h3 className="mt-3 text-lg font-bold text-[#12303A]">
              Không tìm thấy sản phẩm phù hợp
            </h3>
            <p className="mt-1 text-sm text-[#4A636C]">
              Hãy thử nới rộng khoảng giá, bỏ bớt bộ lọc dị ứng hoặc tìm với từ khóa khác.
            </p>
            <button
              type="button"
              onClick={handleResetFilters}
              className="btn-press mt-4 inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
            >
              Xem tất cả sản phẩm
            </button>
          </div>
        )}

        {!productsQuery.isLoading && !productsQuery.isError && products.length > 0 && (
          <>
            <h2 className="sr-only">Danh sách sản phẩm</h2>
            <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
              {products.map((product, idx) => {
                const inStock = product.totalStock > 0
                const saved = isWishlisted(product.id)
                return (
                  <article
                    key={product.id}
                    className="card-lift group flex flex-col overflow-hidden rounded-3xl border border-[#12303A]/10 bg-white transition-all hover:border-dashed hover:border-[var(--color-accent)]"
                  >
                    <div className="relative overflow-hidden bg-[var(--color-surface-alt)]">
                      <Link to={`/products/${product.slug}`} className="block">
                        {product.thumbnailUrl ? (
                          <img
                            src={optimizeCloudinaryImageUrl(product.thumbnailUrl, 480) ?? product.thumbnailUrl}
                            alt={product.name}
                            width={400}
                            height={300}
                            loading={idx < 4 ? 'eager' : 'lazy'}
                            {...(idx === 0 ? ({ fetchpriority: 'high' } as Record<string, string>) : {})}
                            decoding="async"
                            className="photo-zoom aspect-[4/3] w-full object-cover"
                          />
                        ) : (
                          <div className="flex aspect-[4/3] w-full items-center justify-center bg-[var(--color-surface)] text-[var(--color-primary)]">
                            <ShoppingBag className="h-12 w-12 opacity-60" />
                          </div>
                        )}
                      </Link>
                      <button
                        type="button"
                        aria-label={
                          saved
                            ? `Bỏ ${product.name} khỏi yêu thích`
                            : `Lưu ${product.name} vào yêu thích`
                        }
                        onClick={() => toggleWishlist(product.id)}
                        className={`btn-press absolute top-3 right-3 z-20 inline-flex h-9 w-9 items-center justify-center rounded-full bg-white/95 shadow-md ring-1 ring-[#12303A]/10 ${
                          saved
                            ? 'text-[#E11D48] opacity-100'
                            : 'text-[#5D2912] opacity-85 hover:opacity-100'
                        }`}
                      >
                        <Heart className={`h-4 w-4 ${saved ? 'fill-current' : ''}`} />
                      </button>
                    </div>

                    <div className="flex flex-1 flex-col p-5">
                      <div className="flex flex-wrap items-center gap-1.5 text-[11px] font-bold">
                        {product.brandName && (
                          <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[var(--color-primary)]">
                            {product.brandName}
                          </span>
                        )}
                        <span className="rounded-full bg-[#F3F6F7] px-2.5 py-0.5 text-[#4A636C]">
                          {product.categoryName}
                        </span>
                      </div>

                      <h3 className="mt-2.5 line-clamp-2 text-base font-bold text-[#12303A]">
                        <Link
                          to={`/products/${product.slug}`}
                          className="hover:text-[var(--color-primary)]"
                        >
                          {product.name}
                        </Link>
                      </h3>

                      <p className="mt-1.5 text-xs text-[#4A636C]">
                        {TARGET_SPECIES_LABELS[product.targetSpecies]} ·{' '}
                        {TARGET_AGE_LABELS[product.targetAgeGroup]}
                      </p>

                      {product.allergenTags.length > 0 && (
                        <div className="mt-2.5 flex flex-wrap gap-1">
                          {product.allergenTags.map((tag) => (
                            <span
                              key={tag}
                              className="rounded-full bg-[#FFF0EB] px-2 py-0.5 text-[10px] font-bold text-[#9A3412]"
                            >
                              {ALLERGEN_LABELS[tag] ?? tag}
                            </span>
                          ))}
                        </div>
                      )}

                      <div className="mt-auto pt-4">
                        <div className="mb-1.5 inline-flex items-center gap-1 rounded-full bg-[#FEF3C7] px-2.5 py-0.5 text-[11px] font-bold text-[#92400E]">
                          <Star className="h-3 w-3 fill-[#F59E0B] text-[#F59E0B]" />
                          <span>{(product.averageRating ?? 5.0).toFixed(1)}</span>
                          {(product.reviewCount ?? 0) > 0 && (
                            <span className="font-medium text-[#78350F]">
                              ({product.reviewCount} đánh giá)
                            </span>
                          )}
                        </div>
                        <p className="text-base font-bold text-[var(--color-primary)]">
                          {formatPriceRange(product.minPrice, product.maxPrice)}
                        </p>
                        <div className="mt-2 flex items-center justify-between gap-2">
                          <span
                            className={`inline-flex items-center gap-1 text-xs font-semibold ${
                              inStock ? 'text-[#0B6B6A]' : 'text-[#9A3412]'
                            }`}
                          >
                            <PackageCheck className="h-3.5 w-3.5" />
                            {inStock ? `Còn ${product.totalStock} sản phẩm` : 'Hết hàng'}
                          </span>
                          <Link
                            to={`/products/${product.slug}`}
                            className="text-xs font-bold text-[#12303A] underline underline-offset-4 hover:text-[var(--color-primary)]"
                          >
                            Chi tiết
                          </Link>
                        </div>
                      </div>
                    </div>
                  </article>
                )
              })}
            </div>

            {totalPages > 1 && (
              <div className="flex items-center justify-between rounded-2xl border border-[#12303A]/10 bg-white px-4 py-3 text-sm">
                <span className="text-xs font-semibold text-[#4A636C]">
                  Trang {page + 1} / {totalPages} ({meta?.total ?? 0} sản phẩm)
                </span>
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                    className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[#12303A] disabled:opacity-40"
                  >
                    Trang trước
                  </button>
                  <button
                    type="button"
                    disabled={page + 1 >= totalPages}
                    onClick={() => setPage((p) => p + 1)}
                    className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[#12303A] disabled:opacity-40"
                  >
                    Trang sau
                  </button>
                </div>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  )
}
