import { useEffect } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowRight,
  Bot,
  CheckCircle2,
  PackageCheck,
  PawPrint,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  UserCheck,
} from 'lucide-react'
import { getApiErrorMessage, userApi } from '../lib/api'
import { catalogApi } from '../lib/catalogApi'
import { useAuthStore } from '../stores/authStore'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import {
  formatPriceRange,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
} from '../types/catalog'
import { ALLERGEN_LABELS } from '../types/pet'

const UPCOMING_MODULES = [
  {
    sprint: 'Sprint 2 · Đã sẵn sàng',
    title: 'Hồ sơ thú cưng & Sổ tiêm phòng',
    description:
      'Quản lý hồ sơ thú cưng, cân nặng, thẻ dị ứng thực phẩm, ảnh đại diện Cloudinary và lịch sử tiêm phòng/tẩy giun nhắc lịch tự động.',
    icon: PawPrint,
    accentClass: 'bg-[var(--color-surface)] text-[var(--color-primary)]',
    customerTo: '/pets',
    customerCta: 'Mở Thú cưng của tôi',
  },
  {
    sprint: 'Sprint 3 · Đã sẵn sàng',
    title: 'Cửa hàng & Dinh dưỡng an toàn',
    description:
      'Danh mục thức ăn và phụ kiện gắn nhãn thành phần dị ứng, lọc an toàn theo hồ sơ thú cưng và quản trị tồn kho SKU.',
    icon: ShoppingBag,
    accentClass: 'bg-[#FFF0EB] text-[var(--color-accent)]',
    publicTo: '/products',
    publicCta: 'Khám phá Cửa hàng',
  },
  {
    sprint: 'Sprint 4 – 5',
    title: 'Đặt lịch Spa & Trợ lý AI RAG',
    description:
      'Khóa ca trực tiếp theo từng Groomer trên PostgreSQL, cập nhật tiến trình realtime và tư vấn dinh dưỡng trích nguồn từ kho tri thức.',
    icon: Bot,
    accentClass: 'bg-[#FFF7E0] text-[#9A6B00]',
  },
]

export function HomePage() {
  const { theme } = useSeasonalTheme()
  const accessToken = useAuthStore((state) => state.accessToken)
  const storedUser = useAuthStore((state) => state.user)
  const setUser = useAuthStore((state) => state.setUser)
  const isAuthenticated = Boolean(accessToken && storedUser)

  const meQuery = useQuery({
    queryKey: ['users', 'me'],
    queryFn: userApi.getMe,
    enabled: isAuthenticated,
    retry: false,
  })

  const featuredProductsQuery = useQuery({
    queryKey: ['catalog', 'home-featured'],
    queryFn: () => catalogApi.listProducts({ size: 4, sort: 'newest' }),
    retry: false,
  })

  useEffect(() => {
    if (meQuery.data) {
      setUser(meQuery.data)
    }
  }, [meQuery.data, setUser])

  const liveUser = meQuery.data ?? storedUser

  return (
    <div id="top" className="bg-white text-[var(--color-ink)]">
      {theme.announcement && (
        <div className="relative z-20 bg-[#12303A] px-4 py-2.5 text-white">
          <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-center gap-x-4 gap-y-1.5 text-center text-sm">
            <span className="inline-flex items-center rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-xs font-bold text-[#12303A]">
              {theme.announcement.pill}
            </span>
            <p className="text-white/95">{theme.announcement.message}</p>
            <a
              href={theme.announcement.targetSection}
              className="font-semibold text-[var(--color-badge)] underline decoration-2 underline-offset-4 hover:text-white"
            >
              {theme.announcement.ctaLabel}
            </a>
          </div>
        </div>
      )}

      {/* Live Authenticated Status Banner from /api/v1/users/me */}
      {isAuthenticated && liveUser && (
        <section className="border-b border-[var(--color-primary)]/20 bg-[var(--color-surface)]/75 px-4 py-4 sm:px-6 lg:px-8">
          <div className="mx-auto flex max-w-7xl flex-col justify-between gap-4 sm:flex-row sm:items-center">
            <div className="flex items-start gap-3 sm:items-center">
              <span className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-[var(--color-primary)] text-white">
                <UserCheck className="h-5 w-5" />
              </span>
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <p className="text-sm font-bold text-[#12303A]">
                    Xin chào, {liveUser.fullName}
                  </p>
                  <span className="rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-xs font-bold text-[#12303A]">
                    {liveUser.role}
                  </span>
                  <span className="rounded-full bg-white px-2.5 py-0.5 text-xs font-semibold text-[var(--color-primary)] ring-1 ring-[var(--color-primary)]/25">
                    {liveUser.status}
                  </span>
                  {meQuery.isFetching && (
                    <span className="text-xs text-[#4A636C]">Đang đồng bộ...</span>
                  )}
                </div>
                <p className="mt-0.5 text-xs text-[#4A636C]">
                  Tài khoản đang hoạt động ({liveUser.email}) · Dữ liệu xác thực trực tiếp từ{' '}
                  <code className="rounded bg-white/80 px-1 py-0.5 font-mono text-[11px]">
                    /api/v1/users/me
                  </code>
                </p>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              {liveUser.role === 'CUSTOMER' && (
                <Link
                  to="/pets"
                  className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-accent)] px-4 text-xs font-semibold text-white"
                >
                  Thú cưng của tôi
                </Link>
              )}
              <Link
                to="/profile"
                className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
              >
                Quản lý hồ sơ
              </Link>
              {(liveUser.role === 'ADMIN' || liveUser.role === 'SALES') && (
                <Link
                  to="/admin/catalog"
                  className="btn-press inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-white/80"
                >
                  Quản lý sản phẩm
                </Link>
              )}
              {liveUser.role === 'ADMIN' && (
                <Link
                  to="/admin/users"
                  className="btn-press inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-white/80"
                >
                  Cổng Admin
                </Link>
              )}
            </div>
          </div>
        </section>
      )}

      {/* CHRISTMAS HERO SECTION */}
      <section
        className="relative overflow-hidden border-b border-[#12303A]/8 py-12 sm:py-16 lg:py-20"
        style={{ backgroundColor: 'var(--color-hero-bg)' }}
      >
        <div className="mx-auto grid max-w-7xl items-center gap-10 px-4 sm:px-6 lg:grid-cols-12 lg:gap-12 lg:px-8">
          <div className="lg:col-span-7">
            <div className="inline-flex items-center gap-2 rounded-full bg-[var(--color-surface)] px-3.5 py-1.5 text-xs font-bold text-[var(--color-primary)] ring-1 ring-[var(--color-primary)]/20">
              <Sparkles className="h-3.5 w-3.5 text-[var(--color-accent)]" />
              <span>{theme.hero.badge}</span>
            </div>

            <h1 className="mt-5 text-3xl leading-[1.14] font-bold text-[#12303A] sm:text-5xl">
              {theme.hero.headline}
            </h1>

            <p className="mt-5 max-w-2xl text-base leading-relaxed text-[#46616A] sm:text-lg">
              {theme.hero.subline}
            </p>

            <p className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-[#12303A]">
              <CheckCircle2 className="h-4 w-4 shrink-0 text-[var(--color-primary)]" />
              <span>{theme.hero.fact}</span>
            </p>

            <div className="mt-8 flex flex-col gap-3 sm:flex-row sm:items-center">
              {isAuthenticated ? (
                <Link
                  to={liveUser?.role === 'CUSTOMER' ? '/pets' : '/profile'}
                  className="btn-press inline-flex h-12 items-center justify-center rounded-xl bg-[var(--color-accent)] px-6 text-base font-semibold text-white shadow-sm"
                >
                  {liveUser?.role === 'CUSTOMER' ? 'Quản lý thú cưng của tôi' : 'Mở hồ sơ tài khoản'}
                </Link>
              ) : (
                <Link
                  to="/register"
                  className="btn-press inline-flex h-12 items-center justify-center rounded-xl bg-[var(--color-accent)] px-6 text-base font-semibold text-white shadow-sm"
                >
                  {theme.hero.primaryCta}
                </Link>
              )}
              <Link
                to="/products"
                className="btn-press inline-flex h-12 items-center justify-center gap-2 rounded-xl border border-[#12303A]/20 bg-white px-6 text-base font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                <ShoppingBag className="h-4 w-4 text-[var(--color-primary)]" />
                <span>Khám phá cửa hàng</span>
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5">
            <div className="group relative overflow-hidden rounded-3xl bg-[var(--color-surface)] p-3 ring-1 ring-[#12303A]/10">
              <div className="overflow-hidden rounded-2xl">
                <img
                  src="/images/photo-f59315584-1280.jpg"
                  alt="Chuyên viên Spa đang sấy và chăm sóc lông cho cún cưng tại cửa hàng đầy ánh sáng"
                  className="photo-zoom aspect-[4/3] w-full object-cover"
                />
              </div>
              <div className="mt-3 flex items-center justify-between px-2 pb-1">
                <span className="text-sm font-semibold text-[#12303A]">
                  {theme.hero.frameTag}
                </span>
                <span className="rounded-full bg-[var(--color-badge)] px-3 py-1 text-xs font-bold text-[#12303A]">
                  Mùa Giáng Sinh 2026
                </span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* FEATURED STOREFRONT PRODUCTS (LIVE FROM /api/v1/products) */}
      <section className="border-b border-[#12303A]/8 bg-[#FAFCFC] py-14 sm:py-16">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[var(--color-primary)]">
                <ShoppingBag className="h-3.5 w-3.5" />
                Cửa hàng Mochi Pet · Dữ liệu thật PostgreSQL
              </span>
              <h2 className="mt-3 text-2xl font-bold text-[#12303A] sm:text-3xl">
                Sản phẩm nổi bật mới cập nhật
              </h2>
              <p className="mt-1.5 max-w-2xl text-sm text-[#46616A]">
                Gắn nhãn thành phần dị ứng minh bạch, sẵn sàng lọc an toàn theo từng thú cưng.
              </p>
            </div>
            <Link
              to="/products"
              className="btn-press inline-flex h-10 items-center gap-2 self-start rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white sm:self-auto"
            >
              <span>Xem tất cả sản phẩm</span>
              <ArrowRight className="h-4 w-4" />
            </Link>
          </div>

          {featuredProductsQuery.isLoading && (
            <div className="mt-8 rounded-3xl border border-[#12303A]/10 bg-white p-8 text-center text-sm font-semibold text-[#4A636C]">
              Đang tải sản phẩm nổi bật từ cửa hàng...
            </div>
          )}

          {featuredProductsQuery.isError && (
            <div
              role="alert"
              className="mt-8 flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
            >
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
              <span>
                {getApiErrorMessage(
                  featuredProductsQuery.error,
                  'Không thể tải sản phẩm nổi bật lúc này.',
                )}
              </span>
            </div>
          )}

          {!featuredProductsQuery.isLoading &&
            !featuredProductsQuery.isError &&
            (featuredProductsQuery.data?.items.length ?? 0) === 0 && (
              <div className="mt-8 rounded-3xl border border-dashed border-[#12303A]/20 bg-white p-10 text-center text-sm text-[#4A636C]">
                Chưa có sản phẩm nào được mở bán trên cửa hàng.
              </div>
            )}

          {!featuredProductsQuery.isLoading &&
            !featuredProductsQuery.isError &&
            (featuredProductsQuery.data?.items.length ?? 0) > 0 && (
              <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
                {featuredProductsQuery.data!.items.map((product) => (
                  <article
                    key={product.id}
                    className="card-lift group flex flex-col overflow-hidden rounded-3xl border border-[#12303A]/10 bg-white"
                  >
                    <Link
                      to={`/products/${product.slug}`}
                      className="block bg-[var(--color-surface-alt)]"
                    >
                      {product.thumbnailUrl ? (
                        <img
                          src={product.thumbnailUrl}
                          alt={product.name}
                          className="photo-zoom aspect-[4/3] w-full object-cover"
                        />
                      ) : (
                        <div className="flex aspect-[4/3] w-full items-center justify-center bg-[var(--color-surface)] text-[var(--color-primary)]">
                          <ShoppingBag className="h-10 w-10 opacity-60" />
                        </div>
                      )}
                    </Link>

                    <div className="flex flex-1 flex-col p-5">
                      <div className="flex flex-wrap gap-1.5 text-[11px] font-bold">
                        {product.brandName && (
                          <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[var(--color-primary)]">
                            {product.brandName}
                          </span>
                        )}
                        <span className="rounded-full bg-[#F3F6F7] px-2.5 py-0.5 text-[#4A636C]">
                          {TARGET_SPECIES_LABELS[product.targetSpecies]}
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

                      <p className="mt-1 text-xs text-[#4A636C]">
                        {product.categoryName} · {TARGET_AGE_LABELS[product.targetAgeGroup]}
                      </p>

                      {product.allergenTags.length > 0 && (
                        <div className="mt-2 flex flex-wrap gap-1">
                          {product.allergenTags.slice(0, 3).map((tag) => (
                            <span
                              key={tag}
                              className="rounded-full bg-[#FFF0EB] px-2 py-0.5 text-[10px] font-bold text-[var(--color-accent)]"
                            >
                              {ALLERGEN_LABELS[tag] ?? tag}
                            </span>
                          ))}
                        </div>
                      )}

                      <div className="mt-auto pt-4 flex items-center justify-between gap-2">
                        <span className="text-sm font-bold text-[var(--color-primary)]">
                          {formatPriceRange(product.minPrice, product.maxPrice)}
                        </span>
                        <span className="inline-flex items-center gap-1 text-[11px] font-semibold text-[#4A636C]">
                          <PackageCheck className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                          {product.totalStock > 0 ? `Còn ${product.totalStock}` : 'Hết hàng'}
                        </span>
                      </div>
                    </div>
                  </article>
                ))}
              </div>
            )}
        </div>
      </section>

      {/* UPCOMING MODULES OVERVIEW (ZERO STATIC MOCKS) */}
      <section id="modules" className="py-14 sm:py-20">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
            <div>
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--color-surface)] px-3 py-1 text-xs font-bold text-[var(--color-primary)]">
                <ShieldCheck className="h-3.5 w-3.5" />
                Nền tảng Foundation &amp; Auth đã sẵn sàng
              </span>
              <h2 className="mt-3 text-2xl font-bold text-[#12303A] sm:text-4xl">
                Các phân hệ đang phát triển trên Mochi Pet
              </h2>
              <p className="mt-2 max-w-2xl text-base text-[#46616A]">
                Toàn bộ dữ liệu được kết nối thật với Spring Boot + PostgreSQL. Đăng ký tài khoản ngay hôm nay để sẵn sàng sử dụng khi các phân hệ tiếp theo ra mắt.
              </p>
            </div>

            {!isAuthenticated && (
              <div className="flex flex-wrap gap-3">
                <Link
                  to="/login"
                  className="btn-press inline-flex h-11 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-5 text-sm font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/register"
                  className="btn-press inline-flex h-11 items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
                >
                  Tạo tài khoản khách hàng
                </Link>
              </div>
            )}
          </div>

          <div className="mt-10 grid gap-6 md:grid-cols-3">
            {UPCOMING_MODULES.map((mod) => {
              const Icon = mod.icon
              return (
                <article
                  key={mod.title}
                  className="card-lift flex flex-col rounded-3xl border border-[#12303A]/10 bg-white p-6"
                >
                  <div className="flex items-center justify-between">
                    <span className={`inline-flex h-11 w-11 items-center justify-center rounded-2xl ${mod.accentClass}`}>
                      <Icon className="h-5 w-5" />
                    </span>
                    <span className="rounded-full bg-[#F3F6F7] px-3 py-1 text-xs font-bold text-[#12303A]">
                      {mod.sprint}
                    </span>
                  </div>
                  <h3 className="mt-5 text-lg font-bold text-[#12303A]">{mod.title}</h3>
                  <p className="mt-2 flex-1 text-sm leading-relaxed text-[#4A636C]">{mod.description}</p>
                  {mod.publicTo && (
                    <Link
                      to={mod.publicTo}
                      className="btn-press mt-4 inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-accent)] px-4 text-xs font-semibold text-white"
                    >
                      {mod.publicCta}
                    </Link>
                  )}
                  {mod.customerTo && isAuthenticated && liveUser?.role === 'CUSTOMER' && (
                    <Link
                      to={mod.customerTo}
                      className="btn-press mt-4 inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                    >
                      {mod.customerCta}
                    </Link>
                  )}
                </article>
              )
            })}
          </div>
        </div>
      </section>

      {/* FOOTER */}
      <footer className="bg-[#12303A] py-12 text-white">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-8 md:grid-cols-12">
            <div className="md:col-span-5">
              <div className="inline-flex items-center gap-3 rounded-2xl bg-white px-3.5 py-2">
                <img src="/logo.png" alt="Logo Mochi Pet" className="h-9 w-9 object-contain" />
                <span className="text-base font-bold text-[#12303A]">Mochi Pet</span>
              </div>
              <p className="mt-4 max-w-sm text-sm leading-relaxed text-white/80">
                Phiên bản Giáng Sinh 2026 — Hệ thống tài khoản, bảo mật JWT và quản trị phân quyền RBAC kết nối trực tiếp PostgreSQL.
              </p>
            </div>

            <div className="space-y-2 text-sm text-white/80 md:col-span-3">
              <p className="font-bold text-white">Liên kết nhanh</p>
              <p>
                <Link to="/products" className="hover:text-[#FFC857]">
                  Cửa hàng sản phẩm
                </Link>
              </p>
              <p>
                <Link to="/login" className="hover:text-[#FFC857]">
                  Đăng nhập
                </Link>
              </p>
              <p>
                <Link to="/register" className="hover:text-[#FFC857]">
                  Đăng ký tài khoản
                </Link>
              </p>
              <p>
                <Link to="/profile" className="hover:text-[#FFC857]">
                  Hồ sơ &amp; Địa chỉ
                </Link>
              </p>
            </div>

            <div className="space-y-2 text-sm text-white/80 md:col-span-4">
              <p className="font-bold text-white">Bảng màu Giáng Sinh</p>
              <div className="flex flex-wrap gap-2 pt-1">
                {[
                  ['#0E7C7B', 'Lagoon Teal'],
                  ['#FF7A59', 'Peach Coral'],
                  ['#FFC857', 'Sunny Honey'],
                  ['#DDF1EE', 'Mint Mist'],
                ].map(([hex, name]) => (
                  <span
                    key={hex}
                    className="inline-flex items-center gap-1.5 rounded-full bg-white/10 px-2.5 py-1 text-xs"
                  >
                    <span className="h-3 w-3 rounded-full" style={{ backgroundColor: hex }} />
                    {name}
                  </span>
                ))}
              </div>
            </div>
          </div>

          <div className="mt-10 border-t border-white/15 pt-6 text-xs text-white/65">
            Ảnh minh họa từ Wikimedia Commons (CC0 / CC BY / CC BY-SA: japanese_craft_construction, daveynin, Sendai Blog, AdinaVoicu, Tomasz Baranowski). Mochi Pet.
          </div>
        </div>
      </footer>
    </div>
  )
}
