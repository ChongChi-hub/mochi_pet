import { useEffect, useMemo, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowRight,
  ArrowUp,
  Award,
  CalendarHeart,
  Cat,
  Check,
  CheckCircle2,
  ChevronLeft,
  ChevronRight,
  Copy,
  Dog,
  Eye,
  Headset,
  Heart,
  MapPin,
  PackageCheck,
  PawPrint,
  Phone,
  ShieldCheck,
  ShoppingBag,
  Star,
  Store,
  Tag,
  Truck,
} from 'lucide-react'
import { getApiErrorMessage, userApi } from '../../lib/api'
import { useWishlist } from '../../hooks/useWishlist'
import { MochiIntroSplash } from '../../components/MochiIntroSplash'
import { MochiMascot } from '../../components/MochiMascot'
import {
  BRAND_CATEGORY_TABS,
  PARTNER_BRANDS,
  type BrandCategoryGroup,
} from '../../data/partnerBrands'
import { POPULAR_PET_CATEGORIES } from '../../components/PetCategoryIcons'
import {
  AnimatedContent,
  BlurText,
  CountUp,
  GlareHover,
  Magnet,
  ShinyText,
  SpotlightCard,
  StarBorder,
  TiltedCard,
} from '../../components/reactbits'
import { SeasonalHeroBackdrop, SeasonalPhotoBadge } from '../../components/SeasonalHeroArt'
import { branchApi } from '../../lib/branchApi'
import { catalogApi } from '../../lib/catalogApi'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { buildHomeJsonLd, useDocumentMeta } from '../../lib/seo'
import { voucherApi } from '../../lib/voucherApi'
import { useAuthStore } from '../../stores/authStore'
import { useSeasonalTheme } from '../../themes/SeasonalContext'
import {
  formatPriceRange,
  formatVnd,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
} from '../../types/catalog'
import { ALLERGEN_LABELS } from '../../types/pet'

interface FeaturePillar {
  title: string
  badge: string
  description: string
  icon: typeof PawPrint
  accentClass: string
  to: string
  ctaLabel: string
  customerOnly?: boolean
}

const ECOSYSTEM_PILLARS: ReadonlyArray<FeaturePillar> = [
  {
    title: 'Hồ sơ Boss & Nhắc lịch tiêm',
    badge: 'Theo dõi sức khỏe',
    description:
      'Lưu giữ cân nặng, giống loài, thẻ dị ứng thực phẩm và lịch sử tiêm phòng, tẩy giun với nhắc hẹn tự động.',
    icon: PawPrint,
    accentClass: 'bg-[var(--color-surface)] text-[var(--color-primary)]',
    to: '/pets',
    ctaLabel: 'Quản lý hồ sơ Boss',
    customerOnly: true,
  },
  {
    title: 'Cửa hàng lọc dị ứng thông minh',
    badge: 'Dinh dưỡng an toàn',
    description:
      'Thức ăn, pate, sữa tắm và phụ kiện chính hãng hiển thị minh bạch thành phần dị ứng theo hồ sơ riêng của từng bé.',
    icon: ShoppingBag,
    accentClass: 'bg-[#FFF0EB] text-[#9A3412]',
    to: '/products',
    ctaLabel: 'Khám phá cửa hàng',
  },
  {
    title: 'Đặt lịch Spa & Xem tiến trình',
    badge: 'Làm đẹp 5 bước',
    description:
      'Chọn dịch vụ theo cân nặng, chọn chuyên viên Groomer yêu thích và theo dõi từng bước tắm, sấy, tỉa lông từ xa.',
    icon: CalendarHeart,
    accentClass: 'bg-[#FFF7E0] text-[#78350F]',
    to: '/services',
    ctaLabel: 'Đặt lịch Spa ngay',
  },
  {
    title: 'Bản đồ giao hàng & Shipper trực tiếp',
    badge: 'Theo dõi lộ trình',
    description:
      'Tính phí ship theo khoảng cách từ chi nhánh gần nhất, ghim vị trí nhà chính xác và theo dõi Shipper trên bản đồ.',
    icon: Truck,
    accentClass: 'bg-[#EEF2FF] text-[#3730A3]',
    to: '/orders',
    ctaLabel: 'Theo dõi đơn hàng',
    customerOnly: true,
  },
  {
    title: 'Coupon ưu đãi & Thanh toán VietQR',
    badge: 'Thanh toán tiện lợi',
    description:
      'Săn mã giảm giá giới hạn số lượng, thanh toán COD khi nhận hàng hoặc quét mã PayOS VietQR nhanh chóng, hoàn tiền minh bạch.',
    icon: Tag,
    accentClass: 'bg-[#ECFDF5] text-[#047857]',
    to: '/cart',
    ctaLabel: 'Xem giỏ hàng & ưu đãi',
    customerOnly: true,
  },
  {
    title: 'CSKH trực tuyến & Chi nhánh toàn quốc',
    badge: 'Hỗ trợ 24/7',
    description:
      'Gửi câu hỏi hoặc phản ánh qua nút CSKH nổi ở góc màn hình để đội ngũ Mochi Pet phản hồi trực tiếp nhanh chóng.',
    icon: Headset,
    accentClass: 'bg-[var(--color-surface)] text-[var(--color-primary)]',
    to: '/services',
    ctaLabel: 'Tìm hiểu thêm',
  },
]

const CARE_JOURNEY_STEPS = [
  {
    step: '01',
    title: 'Tạo hồ sơ Boss',
    detail:
      'Nhập giống loài, cân nặng và các thành phần Boss dễ dị ứng để hệ thống gợi ý chế độ chăm sóc phù hợp nhất.',
    imageBase: '/images/photo-f68608952',
    alt: 'Mèo mướp mắt xanh đang thư giãn',
  },
  {
    step: '02',
    title: 'Chọn sản phẩm & Ca Spa yêu thích',
    detail:
      'Mua sắm thực phẩm an toàn, áp dụng coupon giảm giá và chọn khung giờ Spa cùng chuyên viên Groomer mong muốn.',
    imageBase: '/images/photo-f31406612',
    alt: 'Chuyên viên đang chải tỉa lông cho bé Poodle tại Spa',
  },
  {
    step: '03',
    title: 'Theo dõi trực tiếp đến khi hoàn tất',
    detail:
      'Cập nhật từng bước làm đẹp tại Spa cũng như lộ trình Shipper giao tận cửa trên bản đồ theo thời gian thực.',
    imageBase: '/images/photo-f31382266',
    alt: 'Chú cún Boston Terrier vui vẻ cùng đồ chơi mới',
  },
] as const

const HERO_SLIDES = [
  {
    imageBase: '/images/photo-f59315584',
    defaultSrc: '/images/photo-f59315584-640.jpg',
    srcSetJpg:
      '/images/photo-f59315584-500.jpg 500w, /images/photo-f59315584-640.jpg 640w, /images/photo-f59315584-960.jpg 960w, /images/photo-f59315584-1280.jpg 1280w',
    srcSetWebp:
      '/images/photo-f59315584-500.webp 500w, /images/photo-f59315584-640.webp 640w, /images/photo-f59315584-960.webp 960w, /images/photo-f59315584-1280.webp 1280w',
    alt: 'Chuyên viên Spa đang sấy và chăm sóc lông cho cún cưng tại cửa hàng đầy ánh sáng',
    caption: 'Spa & Grooming 5 bước · Chọn chuyên viên riêng',
  },
  {
    imageBase: '/images/photo-f31406612',
    defaultSrc: '/images/photo-f31406612-960.jpg',
    srcSetJpg: '/images/photo-f31406612-500.jpg 500w, /images/photo-f31406612-960.jpg 960w',
    srcSetWebp: '/images/photo-f31406612-500.webp 500w, /images/photo-f31406612-960.webp 960w',
    alt: 'Chuyên viên đang chải tỉa lông cho bé Poodle tại Spa',
    caption: 'Đặt lịch 1 phút · Chống trùng khung giờ tự động',
  },
  {
    imageBase: '/images/photo-f68608952',
    defaultSrc: '/images/photo-f68608952-960.jpg',
    srcSetJpg: '/images/photo-f68608952-500.jpg 500w, /images/photo-f68608952-960.jpg 960w',
    srcSetWebp: '/images/photo-f68608952-500.webp 500w, /images/photo-f68608952-960.webp 960w',
    alt: 'Mèo mướp mắt xanh đang thư giãn tại Mochi Pet',
    caption: 'Dinh dưỡng chọn lọc · Lọc dị ứng theo từng bé',
  },
] as const

const USP_HIGHLIGHTS = [
  {
    title: 'Lọc dị ứng 100%',
    subtitle: 'Tự động cảnh báo theo hồ sơ bé',
    icon: ShieldCheck,
    tone: 'bg-[#E6F7F4] text-[#0B6B6A]',
  },
  {
    title: 'Spa 5 bước trực tiếp',
    subtitle: 'Theo dõi từng công đoạn từ xa',
    icon: CalendarHeart,
    tone: 'bg-[#FFF1EB] text-[#C2410C]',
  },
  {
    title: 'Giao hàng theo bản đồ',
    subtitle: 'Tính phí từ chi nhánh gần nhất',
    icon: Truck,
    tone: 'bg-[#EEF2FF] text-[#3730A3]',
  },
  {
    title: 'Tích lũy thành viên',
    subtitle: 'Lên hạng trọn đời giảm tới 10%',
    icon: Award,
    tone: 'bg-[#FEF3C7] text-[#92400E]',
  },
] as const

function useRevealOnScroll() {
  const ref = useRef<HTMLDivElement | null>(null)
  const [visible, setVisible] = useState(() => {
    if (typeof window === 'undefined' || typeof IntersectionObserver === 'undefined') {
      return true
    }
    return false
  })

  useEffect(() => {
    const el = ref.current
    if (!el || visible || typeof IntersectionObserver === 'undefined') {
      return
    }
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          setVisible(true)
          observer.disconnect()
        }
      },
      { threshold: 0.08, rootMargin: '0px 0px -24px 0px' },
    )
    observer.observe(el)
    return () => observer.disconnect()
  }, [visible])

  return {
    ref,
    className: `reveal-ready ${visible ? 'reveal-visible' : ''}`,
  }
}

export function HomePage() {
  const { theme } = useSeasonalTheme()
  const accessToken = useAuthStore((state) => state.accessToken)
  const storedUser = useAuthStore((state) => state.user)
  const setUser = useAuthStore((state) => state.setUser)
  const isAuthenticated = Boolean(accessToken && storedUser)
  const isCustomer = isAuthenticated && storedUser?.role === 'CUSTOMER'

  const [heroSlideIdx, setHeroSlideIdx] = useState(0)
  const [heroPaused, setHeroPaused] = useState(false)
  const [brandCategory, setBrandCategory] = useState<BrandCategoryGroup>('ALL')
  const [speciesFilter, setSpeciesFilter] = useState<'ALL' | 'DOG' | 'CAT'>('ALL')
  const [copiedCode, setCopiedCode] = useState<string | null>(null)
  const [showScrollTop, setShowScrollTop] = useState(false)
  const { isWishlisted, toggleWishlist } = useWishlist()

  useEffect(() => {
    const onScroll = () => setShowScrollTop(window.scrollY > 420)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  const productsReveal = useRevealOnScroll()
  const ecosystemReveal = useRevealOnScroll()
  const journeyReveal = useRevealOnScroll()

  useEffect(() => {
    if (heroPaused) return
    const timer = window.setInterval(() => {
      setHeroSlideIdx((prev) => (prev + 1) % HERO_SLIDES.length)
    }, 5200)
    return () => window.clearInterval(timer)
  }, [heroPaused])

  const handleCopyVoucher = (code: string) => {
    if (typeof navigator !== 'undefined' && navigator.clipboard?.writeText) {
      void navigator.clipboard.writeText(code).catch(() => {})
    }
    setCopiedCode(code)
    window.setTimeout(() => {
      setCopiedCode((prev) => (prev === code ? null : prev))
    }, 2000)
  }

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

  const vouchersQuery = useQuery({
    queryKey: ['vouchers', 'available'],
    queryFn: voucherApi.listAvailableVouchers,
    retry: false,
  })

  const branchesQuery = useQuery({
    queryKey: ['branches', 'public'],
    queryFn: branchApi.listPublicBranches,
    retry: false,
  })

  useEffect(() => {
    if (meQuery.data) {
      setUser(meQuery.data)
    }
  }, [meQuery.data, setUser])

  const liveUser = meQuery.data ?? storedUser
  const activeVouchers = vouchersQuery.data ?? []
  const activeBranches = branchesQuery.data ?? []
  const homeJsonLd = useMemo(() => buildHomeJsonLd(activeBranches), [activeBranches])
  const activeHeroSlide = HERO_SLIDES[heroSlideIdx] ?? HERO_SLIDES[0]

  const displayedProducts = useMemo(() => {
    const items = featuredProductsQuery.data?.items ?? []
    if (speciesFilter === 'ALL') return items
    return items.filter(
      (item) => item.targetSpecies === speciesFilter || item.targetSpecies === 'ALL',
    )
  }, [featuredProductsQuery.data?.items, speciesFilter])

  useDocumentMeta({
    title: 'Mochi Pet — Cửa hàng & Spa cho Boss và Sen',
    description:
      'Mochi Pet: Mua sắm sản phẩm dinh dưỡng chọn lọc theo dị ứng, đặt lịch Spa chống trùng giờ và theo dõi lộ trình chăm sóc Boss trực tuyến.',
    robots: 'index, follow',
    canonicalPath: '/',
    jsonLd: homeJsonLd,
  })

  return (
    <div className="bg-white text-[var(--color-ink)]">
      <MochiIntroSplash />
      <div id="top">
        {/* HERO SECTION — ZIGGY FULL-WIDTH EDGE-TO-EDGE SLIDER + BRUSH DIVIDER */}
        <section
          onMouseEnter={() => setHeroPaused(true)}
          onMouseLeave={() => setHeroPaused(false)}
          className="relative flex min-h-[470px] items-center overflow-hidden bg-[var(--color-hero-bg)] pt-10 pb-20 sm:min-h-[540px] sm:pt-14 sm:pb-24"
        >
          {/* Full-bleed background slide photo */}
          <picture className="pointer-events-none absolute inset-0 h-full w-full">
            <source
              type="image/webp"
              srcSet={activeHeroSlide.srcSetWebp}
              sizes="100vw"
            />
            <img
              key={activeHeroSlide.imageBase}
              src={activeHeroSlide.defaultSrc}
              srcSet={activeHeroSlide.srcSetJpg}
              sizes="100vw"
              width={1280}
              height={720}
              {...({ fetchpriority: heroSlideIdx === 0 ? 'high' : 'auto' } as Record<string, string>)}
              decoding="async"
              alt={activeHeroSlide.alt}
              className="h-full w-full object-cover object-center transition-opacity duration-500"
            />
          </picture>

          {/* Left editorial scrim so text is razor-sharp while pet photo shines on the right */}
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0"
            style={{
              background:
                'linear-gradient(95deg, rgba(255,251,246,0.96) 0%, rgba(255,251,246,0.88) 44%, rgba(255,251,246,0.22) 78%, rgba(255,251,246,0.05) 100%)',
            }}
          />

          <SeasonalHeroBackdrop seasonId={theme.id} />
          <SeasonalPhotoBadge seasonId={theme.id} />

          {/* Left / Right Circular Slider Arrows */}
          <button
            type="button"
            aria-label="Ảnh trước"
            onClick={() =>
              setHeroSlideIdx((prev) => (prev - 1 + HERO_SLIDES.length) % HERO_SLIDES.length)
            }
            className="btn-press absolute top-1/2 left-3 z-20 inline-flex h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full bg-white/92 text-[#3D1E10] shadow-md ring-1 ring-[#7C3A1D]/10 hover:bg-white sm:left-5"
          >
            <ChevronLeft className="h-5 w-5" />
          </button>
          <button
            type="button"
            aria-label="Ảnh tiếp theo"
            onClick={() => setHeroSlideIdx((prev) => (prev + 1) % HERO_SLIDES.length)}
            className="btn-press absolute top-1/2 right-3 z-20 inline-flex h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full bg-white/92 text-[#3D1E10] shadow-md ring-1 ring-[#7C3A1D]/10 hover:bg-white sm:right-5"
          >
            <ChevronRight className="h-5 w-5" />
          </button>

          <div className="relative z-10 mx-auto w-full max-w-7xl px-12 sm:px-14 lg:px-8">
            <div className="max-w-xl">
              <div className="inline-flex items-center gap-2 text-xs font-extrabold tracking-widest text-[var(--color-accent)] uppercase">
                <PawPrint className="h-3.5 w-3.5" />
                <ShinyText>{theme.hero.badge}</ShinyText>
              </div>

              <h1 className="mt-3 text-3xl leading-[1.12] font-bold text-[#3D1E10] sm:text-5xl">
                <BlurText text={theme.hero.headline} />
              </h1>

              <p className="mt-4 max-w-lg text-sm leading-relaxed text-[#5C3D2E] sm:text-base">
                {theme.hero.subline}
              </p>

              <p className="mt-3 inline-flex items-center gap-2 text-xs font-semibold text-[#3D1E10] sm:text-sm">
                <CheckCircle2 className="h-4 w-4 shrink-0 text-[var(--color-primary)]" />
                <span>{theme.hero.fact}</span>
              </p>

              <div className="mt-7 flex flex-wrap items-center gap-3">
                <Magnet>
                  <Link
                    to="/services"
                    className="btn-press inline-flex h-12 items-center justify-center gap-2 rounded-full bg-[var(--color-primary)] px-6 text-sm font-semibold text-white shadow-md"
                  >
                    <CalendarHeart className="h-4 w-4" />
                    <span>Đặt lịch Spa cho bé</span>
                  </Link>
                </Magnet>
                <Magnet strength={0.18}>
                  <Link
                    to="/products"
                    className="btn-press inline-flex h-12 items-center justify-center gap-2 rounded-full border border-[#7C3A1D]/20 bg-white/95 px-6 text-sm font-semibold text-[#3D1E10] shadow-xs hover:bg-[var(--color-surface)]"
                  >
                    <ShoppingBag className="h-4 w-4 text-[var(--color-primary)]" />
                    <span>Khám phá cửa hàng</span>
                  </Link>
                </Magnet>
                {!isAuthenticated && (
                  <Link
                    to="/register"
                    className="inline-flex h-10 items-center justify-center rounded-full px-3 text-xs font-bold text-[var(--color-primary)] hover:underline"
                  >
                    {theme.hero.primaryCta}
                  </Link>
                )}
              </div>

              <div className="mt-7 flex flex-wrap items-center gap-6 border-t border-[#7C3A1D]/12 pt-5">
                <div>
                  <p className="text-lg font-bold text-[#3D1E10]">
                    <CountUp to={100} suffix="%" />
                  </p>
                  <p className="text-[11px] text-[#6B4E3D]">Minh bạch dị ứng</p>
                </div>
                <div>
                  <p className="text-lg font-bold text-[var(--color-primary)]">
                    <CountUp to={5} suffix=" bước" />
                  </p>
                  <p className="text-[11px] text-[#6B4E3D]">Theo dõi Spa</p>
                </div>
                <div>
                  <p className="text-lg font-bold text-[var(--color-accent)]">09:00–20:00</p>
                  <p className="text-[11px] text-[#6B4E3D]">Mở cửa mỗi ngày</p>
                </div>
              </div>

              {/* Slide caption + dots */}
              <div className="mt-5 flex flex-wrap items-center gap-3">
                <div className="flex items-center gap-1.5" role="tablist" aria-label="Chuyển ảnh nổi bật">
                  {HERO_SLIDES.map((slide, idx) => (
                    <button
                      key={slide.imageBase}
                      type="button"
                      role="tab"
                      aria-selected={idx === heroSlideIdx}
                      aria-label={`Xem ảnh ${idx + 1}`}
                      onClick={() => setHeroSlideIdx(idx)}
                      className={`h-2 rounded-full transition-all ${
                        idx === heroSlideIdx
                          ? 'w-6 bg-[var(--color-primary)]'
                          : 'w-2 bg-[#7C3A1D]/25 hover:bg-[#7C3A1D]/45'
                      }`}
                    />
                  ))}
                </div>
                <span className="text-xs font-semibold text-[#5C3D2E]">
                  {activeHeroSlide.caption}
                </span>
              </div>
            </div>
          </div>

          {/* Ziggy-style White Organic Brush-Stroke Bottom Divider */}
          <svg
            aria-hidden="true"
            viewBox="0 0 1440 54"
            preserveAspectRatio="none"
            className="pointer-events-none absolute right-0 -bottom-px left-0 z-20 h-8 w-full fill-white sm:h-12"
          >
            <path d="M0,26 C110,42 220,10 340,24 C470,39 590,14 720,28 C850,42 970,11 1100,25 C1220,38 1335,16 1440,26 L1440,54 L0,54 Z" />
          </svg>
        </section>

      {theme.announcement && (
        <div
          className="relative z-20 px-4 py-2.5 text-white shadow-xs"
          style={{ background: theme.announcement.gradient }}
        >
          <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-center gap-x-4 gap-y-1.5 text-center text-sm">
            <span className="inline-flex items-center rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-xs font-bold text-[#12303A]">
              {theme.announcement.pill}
            </span>
            <p className="font-medium text-white/95">{theme.announcement.message}</p>
            <a
              href={theme.announcement.targetSection}
              className="font-semibold text-[var(--color-badge)] underline decoration-2 underline-offset-4 hover:text-white"
            >
              {theme.announcement.ctaLabel}
            </a>
          </div>
        </div>
      )}

      {/* ZIGGY-STYLE DASHED TRUST BAR + POPULAR CATEGORIES */}
      <section className="border-b border-[#7C3A1D]/8 bg-white py-6">
        <div className="mx-auto max-w-7xl space-y-6 px-4 sm:px-6 lg:px-8">
          <div className="grid divide-y divide-dashed divide-[#7C3A1D]/15 rounded-2xl border border-dashed border-[#7C3A1D]/20 bg-white sm:grid-cols-2 sm:divide-y-0 lg:grid-cols-4 lg:divide-x">
            {USP_HIGHLIGHTS.map((usp, idx) => {
              const Icon = usp.icon
              return (
                <AnimatedContent key={usp.title} delayMs={idx * 60}>
                  <GlareHover className="rounded-2xl">
                    <div className="flex items-center gap-3 px-5 py-4">
                      <span className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-[var(--color-accent)]">
                        <Icon className="h-6 w-6 stroke-[1.75]" />
                      </span>
                      <div className="min-w-0">
                        <p className="truncate text-sm font-bold text-[#3D1E10]">{usp.title}</p>
                        <p className="truncate text-xs text-[#6B4E3D]">{usp.subtitle}</p>
                      </div>
                    </div>
                  </GlareHover>
                </AnimatedContent>
              )
            })}
          </div>

          <div className="rounded-3xl border border-[#7C3A1D]/10 bg-[#FAF6F0] p-5 sm:p-6">
            <div className="mb-4 flex items-center justify-between gap-2">
              <div className="flex items-center gap-3">
                <MochiMascot variant="bone" className="float-gentle h-14 w-12 shrink-0" />
                <div>
                  <h2 className="text-lg font-bold text-[#3D1E10] sm:text-xl">
                    Danh mục phổ biến
                  </h2>
                  <p className="text-xs text-[#6B4E3D]">
                    Bé Mochi Bull Terrier gợi ý 12 nhóm sản phẩm được tìm nhiều nhất
                  </p>
                </div>
              </div>
              <Link
                to="/products"
                className="inline-flex items-center gap-1 text-xs font-bold text-[var(--color-primary)] hover:underline"
              >
                <span>Xem tất cả</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            </div>
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-6">
              {POPULAR_PET_CATEGORIES.map((cat) => {
                const Icon = cat.icon
                return (
                  <SpotlightCard
                    key={cat.slug}
                    spotlightColor="rgba(180, 83, 9, 0.14)"
                    className="rounded-2xl"
                  >
                    <Link
                      to={`/products?category=${encodeURIComponent(cat.slug)}`}
                      className="card-lift group flex flex-col items-center justify-center rounded-2xl bg-white px-3 py-5 text-center ring-1 ring-[#7C3A1D]/8 hover:ring-[var(--color-primary)]/40"
                    >
                      <Icon className="h-12 w-12 text-[#5D2912] transition-transform duration-300 group-hover:scale-110" />
                      <span className="mt-3 text-xs font-semibold text-[#3D1E10] group-hover:text-[var(--color-primary)]">
                        {cat.label}
                      </span>
                    </Link>
                  </SpotlightCard>
                )
              })}
            </div>
          </div>
        </div>
      </section>

      {/* FEATURED STOREFRONT PRODUCTS */}
      <section className="border-b border-[#12303A]/8 bg-[#FAFCFC] py-14 sm:py-16">
        <div ref={productsReveal.ref} className={`mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 ${productsReveal.className}`}>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div>
              <h2 className="text-2xl font-bold text-[#12303A] sm:text-3xl">
                Dinh dưỡng &amp; phụ kiện được yêu thích nhất
              </h2>
              <p className="mt-1.5 max-w-2xl text-sm text-[#46616A]">
                Chọn lọc từ các thương hiệu uy tín, công khai thành phần dị ứng để bạn an tâm lựa chọn cho chó và mèo.
              </p>
            </div>
            <div className="flex flex-wrap items-center gap-2 self-start sm:self-auto">
              <div
                role="tablist"
                aria-label="Lọc nhanh sản phẩm cho Boss"
                className="relative grid grid-cols-3 rounded-full border border-[#7C3A1D]/15 bg-white p-1"
              >
                <span
                  aria-hidden="true"
                  className="pointer-events-none absolute top-1 bottom-1 left-1 rounded-full bg-[var(--color-primary)] shadow-sm transition-transform duration-300 ease-[cubic-bezier(0.22,1,0.36,1)] motion-reduce:transition-none"
                  style={{
                    width: 'calc((100% - 8px) / 3)',
                    transform: `translateX(${
                      speciesFilter === 'ALL' ? 0 : speciesFilter === 'DOG' ? 100 : 200
                    }%)`,
                  }}
                />
                <button
                  type="button"
                  role="tab"
                  aria-selected={speciesFilter === 'ALL'}
                  onClick={() => setSpeciesFilter('ALL')}
                  className={`relative z-10 inline-flex items-center justify-center rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors duration-200 ${
                    speciesFilter === 'ALL'
                      ? 'text-white'
                      : 'text-[#6B4E3D] hover:text-[#3D1E10]'
                  }`}
                >
                  Tất cả
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={speciesFilter === 'DOG'}
                  onClick={() => setSpeciesFilter('DOG')}
                  className={`relative z-10 inline-flex items-center justify-center gap-1 rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors duration-200 ${
                    speciesFilter === 'DOG'
                      ? 'text-white'
                      : 'text-[#6B4E3D] hover:text-[#3D1E10]'
                  }`}
                >
                  <Dog className="h-3.5 w-3.5" />
                  <span>Chó</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={speciesFilter === 'CAT'}
                  onClick={() => setSpeciesFilter('CAT')}
                  className={`relative z-10 inline-flex items-center justify-center gap-1 rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors duration-200 ${
                    speciesFilter === 'CAT'
                      ? 'text-white'
                      : 'text-[#6B4E3D] hover:text-[#3D1E10]'
                  }`}
                >
                  <Cat className="h-3.5 w-3.5" />
                  <span>Mèo</span>
                </button>
              </div>
              <Link
                to="/products"
                className="btn-press inline-flex h-10 items-center gap-2 rounded-full bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
              >
                <span>Xem tất cả sản phẩm</span>
                <ArrowRight className="h-4 w-4" />
              </Link>
            </div>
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
            displayedProducts.length === 0 && (
              <div className="mt-8 rounded-3xl border border-dashed border-[#12303A]/20 bg-white p-10 text-center text-sm text-[#4A636C]">
                {speciesFilter === 'ALL'
                  ? 'Chưa có sản phẩm nào được mở bán trên cửa hàng.'
                  : 'Chưa có sản phẩm nổi bật cho nhóm Boss này. Sen có thể bấm "Xem tất cả sản phẩm" để khám phá thêm.'}
              </div>
            )}

          {!featuredProductsQuery.isLoading &&
            !featuredProductsQuery.isError &&
            displayedProducts.length > 0 && (
              <div className="mt-8 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
                {displayedProducts.map((product, idx) => {
                  const saved = isWishlisted(product.id)
                  return (
                    <AnimatedContent key={product.id} delayMs={idx * 70}>
                      <GlareHover className="h-full rounded-3xl">
                        <article className="card-lift group flex h-full flex-col overflow-hidden rounded-3xl border border-[#7C3A1D]/12 bg-white transition-all hover:border-dashed hover:border-[var(--color-accent)]">
                          <div className="relative overflow-hidden bg-[var(--color-surface-alt)]">
                            <Link
                              to={`/products/${product.slug}`}
                              className="block"
                            >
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

                            {/* Ziggy-style floating action buttons on hover */}
                            <div className="absolute top-3 right-3 z-20 flex flex-col gap-1.5">
                              <button
                                type="button"
                                aria-label={
                                  saved
                                    ? `Bỏ ${product.name} khỏi yêu thích`
                                    : `Lưu ${product.name} vào yêu thích`
                                }
                                onClick={() => toggleWishlist(product.id)}
                                className={`inline-flex h-8 w-8 items-center justify-center rounded-full bg-white/95 shadow-md ring-1 ring-[#12303A]/10 transition-all duration-200 hover:scale-110 ${
                                  saved
                                    ? 'opacity-100 text-[#E11D48]'
                                    : 'opacity-0 translate-x-2 text-[#5D2912] group-hover:opacity-100 group-hover:translate-x-0'
                                }`}
                              >
                                <Heart className={`h-4 w-4 ${saved ? 'fill-current' : ''}`} />
                              </button>
                              <Link
                                to={`/products/${product.slug}`}
                                aria-label={`Xem nhanh ${product.name}`}
                                className="inline-flex h-8 w-8 translate-x-2 items-center justify-center rounded-full bg-white/95 text-[#5D2912] opacity-0 shadow-md ring-1 ring-[#12303A]/10 transition-all duration-200 delay-75 hover:scale-110 group-hover:translate-x-0 group-hover:opacity-100"
                              >
                                <Eye className="h-4 w-4" />
                              </Link>
                            </div>

                            <Link
                              to={`/products/${product.slug}`}
                              className="quick-pill-reveal absolute right-3 bottom-3 left-3 z-20 inline-flex h-9 items-center justify-center gap-1.5 rounded-full bg-[var(--color-primary)] px-4 text-xs font-semibold text-white shadow-md"
                            >
                              <ShoppingBag className="h-3.5 w-3.5" />
                              <span>Xem &amp; Mua ngay</span>
                            </Link>
                          </div>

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
                              className="rounded-full bg-[#FFF0EB] px-2 py-0.5 text-[10px] font-bold text-[#9A3412]"
                            >
                              {ALLERGEN_LABELS[tag] ?? tag}
                            </span>
                          ))}
                        </div>
                      )}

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
                      </div>
                    </div>
                  </article>
                    </GlareHover>
                  </AnimatedContent>
                  )
                })}
              </div>
            )}
        </div>
      </section>

      {/* ACTIVE VOUCHERS BANNER (SHOWN WHEN STORE HAS ACTIVE COUPONS) */}
      {activeVouchers.length > 0 && (
        <section className="border-b border-[#12303A]/8 bg-[#FFF9EC] py-5">
          <div className="mx-auto flex max-w-7xl flex-col gap-3 px-4 sm:px-6 md:flex-row md:items-center md:justify-between lg:px-8">
            <div className="flex items-center gap-2.5">
              <span className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[var(--color-badge)] text-[#12303A]">
                <Tag className="h-4 w-4" />
              </span>
              <div>
                <p className="text-sm font-bold text-[#12303A]">
                  Coupon ưu đãi đang mở ({activeVouchers.length} mã)
                </p>
                <p className="text-xs text-[#4A636C]">
                  Chọn dùng ngay khi thanh toán đơn hàng cho Boss.
                </p>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2.5">
              {activeVouchers.slice(0, 3).map((v) => {
                const valueLabel =
                  v.discountType === 'PERCENT'
                    ? `-${v.discountValue}%`
                    : `-${formatVnd(v.discountValue)}`
                const isCopied = copiedCode === v.code
                return (
                  <div
                    key={v.id}
                    className="voucher-ticket inline-flex items-center gap-2 rounded-2xl border border-dashed border-[#F59E0B]/55 bg-white px-3.5 py-2 text-xs font-semibold text-[#12303A] shadow-2xs"
                  >
                    <Link
                      to={isCustomer ? `/checkout?voucher=${encodeURIComponent(v.code)}` : '/products'}
                      className="inline-flex items-center gap-1.5 hover:text-[var(--color-primary)]"
                    >
                      <span className="font-mono font-bold text-[var(--color-primary)]">
                        {v.code}
                      </span>
                      <span className="font-bold text-[#78350F]">{valueLabel}</span>
                      <span className="text-[11px] text-[#4A636C]">
                        (Số lượng: {v.remainingCount})
                      </span>
                    </Link>
                    <button
                      type="button"
                      onClick={() => handleCopyVoucher(v.code)}
                      className="inline-flex items-center gap-1 rounded-full bg-[#FEF3C7] px-2.5 py-0.5 text-[11px] font-bold text-[#92400E] hover:bg-[#FDE68A]"
                    >
                      {isCopied ? (
                        <>
                          <Check className="h-3 w-3" />
                          <span>Đã chép</span>
                        </>
                      ) : (
                        <>
                          <Copy className="h-3 w-3" />
                          <span>Sao chép</span>
                        </>
                      )}
                    </button>
                  </div>
                )
              })}
            </div>
          </div>
        </section>
      )}

      {/* COMPLETE MOCHI PET ECOSYSTEM SHOWCASE */}
      <section id="experience" className="border-b border-[#12303A]/8 py-14 sm:py-20">
        <div ref={ecosystemReveal.ref} className={`mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 ${ecosystemReveal.className}`}>
          <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
            <div className="flex items-center gap-3">
              <MochiMascot variant="heart" className="float-gentle hidden h-16 w-12 shrink-0 sm:block" />
              <div>
                <h2 className="text-2xl font-bold text-[#12303A] sm:text-4xl">
                  Mọi tiện ích cho Boss trên một nền tảng
                </h2>
                <p className="mt-2 max-w-2xl text-base text-[#46616A]">
                  Từ bữa ăn hằng ngày phù hợp thể trạng, lịch Spa thư giãn đến giao hàng theo dõi trực tiếp — tất cả đều sẵn sàng phục vụ Sen và Boss.
                </p>
              </div>
            </div>

            {!isAuthenticated ? (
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
                  Tạo tài khoản ngay
                </Link>
              </div>
            ) : (
              <Link
                to={liveUser?.role === 'CUSTOMER' ? '/pets' : '/profile'}
                className="btn-press inline-flex h-11 items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
              >
                <span>
                  {liveUser?.role === 'CUSTOMER' ? 'Mở hồ sơ Boss' : 'Trang tài khoản'}
                </span>
                <ArrowRight className="h-4 w-4" />
              </Link>
            )}
          </div>

          <div className="mt-10 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
            {ECOSYSTEM_PILLARS.map((item, idx) => {
              const Icon = item.icon
              const targetRoute =
                item.customerOnly && !isCustomer ? '/login' : item.to
              const targetCta =
                item.customerOnly && !isCustomer ? 'Đăng nhập để trải nghiệm' : item.ctaLabel
              return (
                <AnimatedContent key={item.title} delayMs={idx * 60}>
                  <SpotlightCard
                    spotlightColor="rgba(180, 83, 9, 0.12)"
                    className="h-full rounded-3xl"
                  >
                    <article className="card-lift flex h-full flex-col rounded-3xl border border-[#7C3A1D]/12 bg-white p-6">
                      <div className="flex items-center justify-between gap-2">
                        <span
                          className={`inline-flex h-11 w-11 items-center justify-center rounded-2xl ${item.accentClass}`}
                        >
                          <Icon className="h-5 w-5" />
                        </span>
                        <span className="rounded-full bg-[#FAF6F0] px-3 py-1 text-xs font-bold text-[#3D1E10]">
                          {item.badge}
                        </span>
                      </div>
                      <h3 className="mt-5 text-lg font-bold text-[#3D1E10]">{item.title}</h3>
                      <p className="mt-2 flex-1 text-sm leading-relaxed text-[#6B4E3D]">
                        {item.description}
                      </p>
                      <Link
                        to={targetRoute}
                        className="mt-5 inline-flex items-center gap-1.5 text-xs font-bold text-[var(--color-primary)] hover:underline"
                      >
                        <span>{targetCta}</span>
                        <ArrowRight className="h-3.5 w-3.5" />
                      </Link>
                    </article>
                  </SpotlightCard>
                </AnimatedContent>
              )
            })}
          </div>
        </div>
      </section>

      {/* CARE JOURNEY + STORE BRANCHES */}
      <section className="bg-[#FAFCFC] py-14 sm:py-20">
        <div ref={journeyReveal.ref} className={`mx-auto max-w-7xl space-y-14 px-4 sm:px-6 lg:px-8 ${journeyReveal.className}`}>
          <div>
            <div className="flex max-w-2xl items-center gap-3">
              <MochiMascot variant="bath" className="float-gentle hidden h-16 w-14 shrink-0 sm:block" />
              <h2 className="text-2xl font-bold text-[#12303A] sm:text-3xl">
                Chăm sóc Boss chuẩn Spa ngay tại nhà
              </h2>
            </div>

            <div className="mt-8 grid gap-6 md:grid-cols-3">
              {CARE_JOURNEY_STEPS.map((item, idx) => (
                <AnimatedContent key={item.step} delayMs={idx * 90}>
                  <TiltedCard maxTiltDeg={4} scaleOnHover={1.01}>
                    <article className="card-lift group overflow-hidden rounded-3xl border border-[#7C3A1D]/12 bg-white">
                      <div className="overflow-hidden bg-[var(--color-surface-alt)]">
                        <picture className="block w-full">
                          <source
                            type="image/webp"
                            srcSet={`${item.imageBase}-500.webp 500w, ${item.imageBase}-960.webp 960w`}
                            sizes="(max-width: 768px) 100vw, 33vw"
                          />
                          <img
                            src={`${item.imageBase}-960.jpg`}
                            srcSet={`${item.imageBase}-500.jpg 500w, ${item.imageBase}-960.jpg 960w`}
                            sizes="(max-width: 768px) 100vw, 33vw"
                            width={960}
                            height={600}
                            loading="lazy"
                            decoding="async"
                            alt={item.alt}
                            className="photo-zoom aspect-[16/10] w-full object-cover"
                          />
                        </picture>
                      </div>
                      <div className="p-6">
                        <span className="inline-flex rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 font-mono text-xs font-bold text-[#3D1E10]">
                          Bước {item.step}
                        </span>
                        <h3 className="mt-3 text-lg font-bold text-[#3D1E10]">{item.title}</h3>
                        <p className="mt-2 text-sm leading-relaxed text-[#6B4E3D]">{item.detail}</p>
                      </div>
                    </article>
                  </TiltedCard>
                </AnimatedContent>
              ))}
            </div>
          </div>

          {/* LIVE BRANCHES SHOWCASE (WHEN ADMIN HAS CONFIGURED BRANCHES) */}
          {activeBranches.length > 0 && (
            <div className="rounded-3xl border border-[#12303A]/10 bg-white p-6 sm:p-8">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#12303A]/10 pb-4">
                <div className="flex items-center gap-2.5">
                  <span className="inline-flex h-10 w-10 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
                    <Store className="h-5 w-5" />
                  </span>
                  <div>
                    <h3 className="text-lg font-bold text-[#12303A]">
                      Hệ thống chi nhánh Mochi Pet ({activeBranches.length} cơ sở)
                    </h3>
                    <p className="text-xs text-[#4A636C]">
                      Giao hàng tự động từ chi nhánh gần địa chỉ của bạn nhất để tối ưu phí ship và thời gian nhận hàng.
                    </p>
                  </div>
                </div>
                <Link
                  to="/services"
                  className="inline-flex items-center gap-1.5 text-xs font-bold text-[var(--color-primary)] hover:underline"
                >
                  <span>Đặt lịch Spa tại cửa hàng</span>
                  <ArrowRight className="h-3.5 w-3.5" />
                </Link>
              </div>

              <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                {activeBranches.map((branch) => (
                  <div
                    key={branch.id}
                    className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4 text-xs space-y-1.5"
                  >
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="text-sm font-bold text-[#12303A]">{branch.name}</span>
                      {branch.isHeadquarters && (
                        <span className="rounded-full bg-[var(--color-badge)] px-2 py-0.5 text-[10px] font-bold text-[#12303A]">
                          Cơ sở chính
                        </span>
                      )}
                    </div>
                    <p className="flex items-start gap-1.5 text-[#4A636C]">
                      <MapPin className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                      <span>{branch.address}</span>
                    </p>
                    <p className="flex items-center gap-1.5 font-semibold text-[#12303A]">
                      <Phone className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                      <span>{branch.phone}</span>
                    </p>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* BRAND PARTNER STRIP (18 BRANDS WITH LOGO IMAGES BY CATEGORY) */}
          <div className="rounded-3xl border border-[#7C3A1D]/10 bg-white p-6">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h3 className="text-base font-bold text-[#3D1E10]">
                  Thương hiệu đồng hành chính hãng
                </h3>
                <p className="mt-0.5 text-xs text-[#6B4E3D]">
                  18 thương hiệu thức ăn, sữa tắm, đồ chơi &amp; phụ kiện cho Boss phân theo danh mục
                </p>
              </div>
              <Link
                to="/products"
                className="inline-flex items-center gap-1 text-xs font-bold text-[var(--color-primary)] hover:underline"
              >
                <span>Xem tất cả sản phẩm</span>
                <ArrowRight className="h-3.5 w-3.5" />
              </Link>
            </div>

            <div className="mb-4 flex flex-wrap gap-2">
              {BRAND_CATEGORY_TABS.map((tab) => {
                const active = brandCategory === tab.key
                return (
                  <button
                    key={tab.key}
                    type="button"
                    onClick={() => setBrandCategory(tab.key)}
                    className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition-colors ${
                      active
                        ? 'bg-[var(--color-primary)] text-white shadow-xs'
                        : 'border border-[#7C3A1D]/15 bg-[#FAF6F0] text-[#5D2912] hover:border-[var(--color-primary)]/40'
                    }`}
                  >
                    {tab.label}
                  </button>
                )
              })}
            </div>

            <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
              {PARTNER_BRANDS.filter(
                (brand) => brandCategory === 'ALL' || brand.categoryGroup === brandCategory,
              ).map((brand) => (
                <Link
                  key={brand.slug}
                  to={`/products?category=${encodeURIComponent(brand.targetCategorySlug)}&q=${encodeURIComponent(brand.query)}`}
                  className="group flex flex-col items-center justify-between gap-2 rounded-2xl border border-[#7C3A1D]/10 bg-[#FAF6F0] p-2.5 text-center transition-all duration-300 hover:-translate-y-0.5 hover:border-[var(--color-primary)]/45 hover:bg-white hover:shadow-md"
                >
                  <img
                    src={brand.logoUrl}
                    alt={`Logo thương hiệu ${brand.name}`}
                    loading="lazy"
                    decoding="async"
                    className="h-14 w-full rounded-xl object-cover grayscale transition-all duration-300 group-hover:grayscale-0"
                  />
                  <div className="w-full">
                    <p className="truncate text-xs font-extrabold text-[#3D1E10] group-hover:text-[var(--color-primary)]">
                      {brand.name}
                    </p>
                    <p className="truncate text-[10px] font-medium text-[#6B4E3D]">
                      {brand.categoryLabel}
                    </p>
                  </div>
                </Link>
              ))}
            </div>
          </div>

          {/* CLOSING CTA BAND */}
          <StarBorder>
            <div className="flex flex-col items-start justify-between gap-6 rounded-[calc(1.5rem-1.5px)] bg-[#FAF3EA] p-8 text-[#3D1E10] sm:flex-row sm:items-center sm:p-10">
              <div className="max-w-xl">
                <h2 className="text-2xl font-bold sm:text-3xl">
                  Sẵn sàng dành điều tốt nhất cho Boss hôm nay?
                </h2>
                <p className="mt-2 text-sm leading-relaxed text-[#6B4E3D]">
                  Mua sắm thực phẩm an toàn, đặt lịch Spa giữ chỗ chỉ trong 1 phút và nhận hỗ trợ tận tình từ đội ngũ Mochi Pet.
                </p>
              </div>
              <div className="flex flex-wrap gap-3">
                <Magnet>
                  <Link
                    to="/products"
                    className="btn-press inline-flex h-11 items-center justify-center rounded-xl bg-[var(--color-accent)] px-5 text-sm font-semibold text-white"
                  >
                    Mua sắm ngay
                  </Link>
                </Magnet>
                <Magnet strength={0.18}>
                  <Link
                    to="/services"
                    className="btn-press inline-flex h-11 items-center justify-center rounded-xl border border-[#7C3A1D]/20 bg-white px-5 text-sm font-semibold text-[#3D1E10] hover:bg-[var(--color-surface)]"
                  >
                    Đặt lịch Spa
                  </Link>
                </Magnet>
              </div>
            </div>
          </StarBorder>
        </div>
      </section>

      {/* FOOTER */}
      <footer className="border-t border-[#7C3A1D]/12 bg-[#FAF6F0] py-12 text-[#3D1E10]">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
          <div className="grid gap-8 md:grid-cols-12">
            <div className="md:col-span-5">
              <div className="inline-flex items-center">
                <picture className="h-10">
                  <source srcSet="/logo-wordmark.webp" type="image/webp" />
                  <img
                    src="/logo-wordmark.png"
                    alt="Mochi Pet"
                    width={136}
                    height={42}
                    loading="lazy"
                    decoding="async"
                    className="h-10 w-auto object-contain"
                  />
                </picture>
              </div>
              <p className="mt-4 max-w-sm text-sm leading-relaxed text-[#6B4E3D]">
                Cửa hàng dinh dưỡng chọn lọc theo hồ sơ dị ứng, phụ kiện và dịch vụ Spa – Grooming tận tâm dành riêng cho Boss mỗi ngày.
              </p>
            </div>

            <div className="space-y-2.5 text-sm text-[#6B4E3D] md:col-span-3">
              <p className="font-bold text-[#3D1E10]">Khám phá nhanh</p>
              <p>
                <Link to="/products" className="hover:text-[var(--color-primary)]">
                  Cửa hàng sản phẩm
                </Link>
              </p>
              <p>
                <Link to="/services" className="hover:text-[var(--color-primary)]">
                  Dịch vụ Spa &amp; Grooming
                </Link>
              </p>
              {isAuthenticated ? (
                <>
                  {liveUser?.role === 'CUSTOMER' && (
                    <>
                      <p>
                        <Link to="/pets" className="hover:text-[var(--color-primary)]">
                          Boss của tôi
                        </Link>
                      </p>
                      <p>
                        <Link to="/orders" className="hover:text-[var(--color-primary)]">
                          Đơn hàng của tôi
                        </Link>
                      </p>
                      <p>
                        <Link to="/bookings" className="hover:text-[var(--color-primary)]">
                          Lịch đặt Spa
                        </Link>
                      </p>
                    </>
                  )}
                  <p>
                    <Link to="/profile" className="hover:text-[var(--color-primary)]">
                      Hồ sơ cá nhân
                    </Link>
                  </p>
                </>
              ) : (
                <>
                  <p>
                    <Link to="/login" className="hover:text-[var(--color-primary)]">
                      Đăng nhập
                    </Link>
                  </p>
                  <p>
                    <Link to="/register" className="hover:text-[var(--color-primary)]">
                      Đăng ký tài khoản
                    </Link>
                  </p>
                </>
              )}
            </div>

            <div className="space-y-2.5 text-sm text-[#6B4E3D] md:col-span-4">
              <p className="font-bold text-[#3D1E10]">Liên hệ &amp; Giờ mở cửa</p>
              <p>Giờ hoạt động: 09:00 – 20:00 (Thứ 2 – Chủ nhật)</p>
              <p>
                Hotline:{' '}
                <a
                  href="tel:0913444251"
                  className="font-bold text-[var(--color-primary)] hover:underline"
                >
                  0913444251
                </a>
              </p>
              <p>
                Email hỗ trợ:{' '}
                <a
                  href="mailto:mochipet.support@gmail.com"
                  className="font-bold text-[var(--color-primary)] hover:underline"
                >
                  mochipet.support@gmail.com
                </a>
              </p>
              <p className="text-xs text-[#6B4E3D]">
                Thanh toán COD &amp; PayOS VietQR · Theo dõi giao hàng trực tiếp trên bản đồ · Hỗ trợ CSKH trực tuyến
              </p>
            </div>
          </div>

          <div className="mt-10 border-t border-[#7C3A1D]/12 pt-6 text-xs text-[#6B4E3D]">
            © 2026 Mochi Pet. Chăm sóc Boss an toàn &amp; tận tâm cho mọi Sen.
          </div>
        </div>
      </footer>
      {/* Scroll-to-top floating button */}
      {showScrollTop && (
        <button
          type="button"
          aria-label="Lên đầu trang"
          onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}
          className="btn-press fixed bottom-24 left-5 z-30 inline-flex h-10 w-10 items-center justify-center rounded-full bg-[#3D1E10] text-white shadow-lg ring-2 ring-white/80 hover:bg-[var(--color-primary)]"
        >
          <ArrowUp className="h-4 w-4" />
        </button>
      )}
      </div>
    </div>
  )
}
