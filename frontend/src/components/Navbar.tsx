import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ChevronDown,
  Heart,
  LayoutGrid,
  LogOut,
  Menu,
  Phone,
  Search,
  Shield,
  ShoppingCart,
  User,
  X,
} from 'lucide-react'
import { authApi } from '../lib/api'
import { useWishlist } from '../hooks/useWishlist'
import { cartApi } from '../lib/cartApi'
import { navigationApi } from '../lib/navigationApi'
import { useAuthStore } from '../stores/authStore'
import { BrandLogo } from './BrandLogo'
import { MochiMascot } from './MochiMascot'
import { NotificationBell } from './NotificationBell'
import { POPULAR_PET_CATEGORIES } from './PetCategoryIcons'
import { SeasonalHeaderDecor } from './SeasonalHeaderDecor'

function NavCountBadge({ count, label }: { count?: number; label?: string }) {
  if (!count || count <= 0) {
    return null
  }
  return (
    <span
      aria-label={label ? `${label}: ${count}` : `${count} thông báo mới`}
      className="ml-1 inline-flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-[#B91C1C] px-1 text-[10px] font-bold leading-none text-white shadow-xs"
    >
      {count > 99 ? '99+' : count}
    </span>
  )
}

type AdminMenuGroupKey = 'commerce' | 'spa' | 'support' | 'system'

interface AdminGroupItem {
  to: string
  label: string
  end?: boolean
  count?: number
  countLabel?: string
  dividerBefore?: boolean
}

interface AdminGroupConfig {
  key: AdminMenuGroupKey
  label: string
  badgeCount?: number
  badgeLabel?: string
  activePrefixes: string[]
  items: AdminGroupItem[]
}

export function Navbar() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  const refreshToken = useAuthStore((state) => state.refreshToken)
  const clearAuth = useAuthStore((state) => state.clearAuth)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [openAdminGroup, setOpenAdminGroup] = useState<AdminMenuGroupKey | null>(null)
  const [categoriesMenuOpen, setCategoriesMenuOpen] = useState(false)
  const [navSearch, setNavSearch] = useState('')
  const [isScrolled, setIsScrolled] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)
  const adminNavRef = useRef<HTMLDivElement>(null)
  const categoriesRef = useRef<HTMLDivElement>(null)
  const categoriesHoverTimerRef = useRef<number | null>(null)

  const openCategoriesOnHover = () => {
    if (categoriesHoverTimerRef.current !== null) {
      window.clearTimeout(categoriesHoverTimerRef.current)
      categoriesHoverTimerRef.current = null
    }
    setCategoriesMenuOpen(true)
  }

  const closeCategoriesOnLeave = () => {
    if (categoriesHoverTimerRef.current !== null) {
      window.clearTimeout(categoriesHoverTimerRef.current)
    }
    categoriesHoverTimerRef.current = window.setTimeout(() => {
      setCategoriesMenuOpen(false)
      categoriesHoverTimerRef.current = null
    }, 140)
  }

  useEffect(() => {
    return () => {
      if (categoriesHoverTimerRef.current !== null) {
        window.clearTimeout(categoriesHoverTimerRef.current)
      }
    }
  }, [])

  useEffect(() => {
    const onScroll = () => {
      setIsScrolled(window.scrollY > 12)
    }
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  const isAuthenticated = Boolean(accessToken && user)
  const isCustomer = Boolean(isAuthenticated && user?.role === 'CUSTOMER')
  const isAdmin = Boolean(isAuthenticated && user?.role === 'ADMIN')
  const isGroomerOnly = Boolean(isAuthenticated && user?.role === 'GROOMER')
  const isShipperOnly = Boolean(isAuthenticated && user?.role === 'SHIPPER')
  const isAdminRoute =
    pathname.startsWith('/admin') ||
    pathname.startsWith('/staff') ||
    pathname.startsWith('/shipper')
  const isSalesStaff = Boolean(isAuthenticated && user?.role === 'SALES')
  const showStorefrontLinks = !isAuthenticated || isCustomer
  const brandTarget = isShipperOnly
    ? '/shipper/orders'
    : isGroomerOnly
      ? '/staff/bookings'
      : isSalesStaff
        ? '/admin/pos'
        : isAdmin
          ? '/admin/dashboard'
          : '/'

  useEffect(() => {
    setMobileOpen(false)
    setOpenAdminGroup(null)
    setCategoriesMenuOpen(false)
  }, [pathname])

  useEffect(() => {
    if (!openAdminGroup && !categoriesMenuOpen) return
    const handleOutsideClick = (event: MouseEvent) => {
      if (adminNavRef.current && !adminNavRef.current.contains(event.target as Node)) {
        setOpenAdminGroup(null)
      }
      if (categoriesRef.current && !categoriesRef.current.contains(event.target as Node)) {
        setCategoriesMenuOpen(false)
      }
    }
    document.addEventListener('mousedown', handleOutsideClick)
    return () => document.removeEventListener('mousedown', handleOutsideClick)
  }, [openAdminGroup, categoriesMenuOpen])

  const handleNavSearchSubmit = (e: FormEvent) => {
    e.preventDefault()
    const q = navSearch.trim()
    setMobileOpen(false)
    navigate(q ? `/products?q=${encodeURIComponent(q)}` : '/products')
  }

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
    enabled: isCustomer,
  })
  const cartTotalQty = isCustomer ? (cartQuery.data?.totalQuantity ?? 0) : 0
  const { wishlistCount } = useWishlist()

  const badgesQuery = useQuery({
    queryKey: ['navigation', 'badges'],
    queryFn: navigationApi.getBadges,
    enabled: isAuthenticated,
    refetchInterval: 30_000,
  })
  const badges = isAuthenticated ? badgesQuery.data : undefined

  const handleLogout = async () => {
    setLoggingOut(true)
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken)
      }
    } catch {
      // Clear local session even if server token already expired/revoked
    } finally {
      clearAuth(true)
      queryClient.clear()
      setLoggingOut(false)
      setMobileOpen(false)
      setOpenAdminGroup(null)
      navigate('/login', { replace: true, state: null })
    }
  }

  const commerceBadgeTotal =
    (badges?.adminInventory ?? 0) + (badges?.adminOrders ?? 0) + (badges?.shipperOrders ?? 0)
  const spaBadgeTotal = (badges?.adminBookings ?? 0) + (badges?.staffBookings ?? 0)

  const adminGroups: AdminGroupConfig[] = [
    {
      key: 'commerce',
      label: 'Bán hàng & Kho',
      badgeCount: commerceBadgeTotal,
      badgeLabel: 'Bán hàng & Kho',
      activePrefixes: ['/admin/pos', '/admin/catalog', '/admin/inventory', '/admin/orders', '/shipper/orders', '/admin/vouchers'],
      items: [
        { to: '/admin/pos', label: 'Bán tại quầy (POS)' },
        { to: '/admin/catalog', label: 'Sản phẩm' },
        {
          to: '/admin/inventory',
          label: 'Tồn kho',
          count: badges?.adminInventory,
          countLabel: 'Tồn kho cảnh báo',
        },
        {
          to: '/admin/orders',
          label: 'Đơn hàng',
          count: badges?.adminOrders,
          countLabel: 'Đơn hàng cần xử lý',
        },
        {
          to: '/shipper/orders',
          label: 'Đơn giao (Shipper)',
          count: badges?.shipperOrders,
          countLabel: 'Đơn giao hàng',
        },
        { to: '/admin/vouchers', label: 'Phiếu giảm giá' },
      ],
    },
    {
      key: 'spa',
      label: 'Spa & Dịch vụ',
      badgeCount: spaBadgeTotal,
      badgeLabel: 'Spa & Dịch vụ',
      activePrefixes: ['/admin/bookings', '/staff/bookings', '/admin/services'],
      items: [
        {
          to: '/admin/bookings',
          label: 'Lịch đặt Spa',
          count: badges?.adminBookings,
          countLabel: 'Lịch đặt Spa',
        },
        {
          to: '/staff/bookings',
          label: 'Lịch Groomer',
          count: badges?.staffBookings,
          countLabel: 'Lịch Groomer',
        },
        { to: '/admin/services', label: 'Dịch vụ & Ca' },
      ],
    },
    {
      key: 'support',
      label: 'CSKH & Đánh giá',
      badgeCount: badges?.adminSupport,
      badgeLabel: 'Quản trị CSKH',
      activePrefixes: ['/admin/support', '/admin/reviews'],
      items: [
        {
          to: '/admin/support',
          label: 'CSKH & Phản ánh',
          count: badges?.adminSupport,
          countLabel: 'CSKH chưa đọc',
        },
        { to: '/admin/reviews', label: 'Đánh giá sản phẩm' },
      ],
    },
    {
      key: 'system',
      label: 'Hệ thống',
      activePrefixes: ['/admin/branches', '/admin/users', '/admin/theme'],
      items: [
        { to: '/admin/branches', label: 'Chi nhánh & Cơ sở' },
        { to: '/admin/users', label: 'Quản trị người dùng' },
        { to: '/admin/theme', label: 'Giao diện & Chủ đề' },
        { to: '/', label: 'Trang chủ', end: true, dividerBefore: true },
        { to: '/products', label: 'Cửa hàng' },
        { to: '/services', label: 'Dịch vụ Spa' },
      ],
    },
  ]

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `nav-link-animated inline-flex shrink-0 items-center whitespace-nowrap rounded-lg px-2.5 py-1.5 text-[13px] font-semibold hover:-translate-y-0.5 ${
      isActive
        ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
        : 'text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
    }`

  const mobileLinkClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-xl px-3 py-2 text-sm font-semibold transition-colors ${
      isActive
        ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
        : 'text-[#12303A] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
    }`

  return (
    <header
      className={`sticky top-0 z-30 border-b bg-white/95 backdrop-blur-md transition-shadow duration-300 ${
        isScrolled ? 'shadow-md shadow-[#7C3A1D]/10' : ''
      }`}
      style={{ borderColor: 'var(--header-accent-border)' }}
    >
      <div
        className={`mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 transition-all duration-300 sm:px-6 lg:px-8 ${
          isScrolled ? 'py-2' : 'py-2.5'
        }`}
      >
        {/* Left: Logo + Storefront Links (Ziggy single-row layout) */}
        <div className="flex items-center gap-4 xl:gap-6">
          <BrandLogo to={brandTarget} />

          {showStorefrontLinks && (
            <nav aria-label="Điều hướng cửa hàng" className="hidden items-center gap-0.5 xl:flex">
              <NavLink to="/" end className={navLinkClass}>
                Trang chủ
              </NavLink>
              <NavLink to="/products" className={navLinkClass}>
                Cửa hàng
              </NavLink>

              <div
                ref={categoriesRef}
                className="relative"
                onMouseEnter={openCategoriesOnHover}
                onMouseLeave={closeCategoriesOnLeave}
              >
                <button
                  type="button"
                  aria-expanded={categoriesMenuOpen}
                  onClick={() => setCategoriesMenuOpen((prev) => !prev)}
                  className={`nav-link-animated inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2.5 py-1.5 text-[13px] font-semibold transition-colors ${
                    categoriesMenuOpen
                      ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                      : 'text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
                  }`}
                >
                  <LayoutGrid className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                  <span>Danh mục</span>
                  <ChevronDown
                    className={`h-3.5 w-3.5 transition-transform duration-200 ${
                      categoriesMenuOpen ? 'rotate-180' : ''
                    }`}
                  />
                </button>

                {categoriesMenuOpen && (
                  <div className="absolute top-full left-0 z-40 pt-2">
                    <div className="rb-dropdown-enter grid w-[420px] grid-cols-3 gap-1.5 rounded-2xl border border-[#7C3A1D]/15 bg-white p-2.5 shadow-xl">
                      {POPULAR_PET_CATEGORIES.map((cat) => {
                        const Icon = cat.icon
                        return (
                          <Link
                            key={cat.slug}
                            to={`/products?category=${encodeURIComponent(cat.slug)}`}
                            onClick={() => setCategoriesMenuOpen(false)}
                            className="group flex items-center gap-2 rounded-xl px-2.5 py-2 text-xs font-semibold text-[#3D1E10] transition-colors hover:bg-[var(--color-surface)] hover:text-[var(--color-primary)]"
                          >
                            <Icon className="h-5 w-5 shrink-0 text-[#5D2912] transition-transform duration-200 group-hover:scale-110" />
                            <span className="truncate">{cat.label}</span>
                          </Link>
                        )
                      })}
                    </div>
                  </div>
                )}
              </div>

              <NavLink to="/services" className={navLinkClass}>
                Dịch vụ Spa
              </NavLink>

              {isCustomer && (
                <>
                  <NavLink to="/pets" className={navLinkClass}>
                    Boss của tôi
                  </NavLink>
                  <NavLink to="/bookings" className={navLinkClass}>
                    <span>Lịch Spa</span>
                    <NavCountBadge count={badges?.customerBookings} label="Lịch Spa" />
                  </NavLink>
                  <NavLink to="/orders" className={navLinkClass}>
                    <span>Đơn hàng</span>
                    <NavCountBadge count={badges?.customerOrders} label="Đơn hàng" />
                  </NavLink>
                </>
              )}
            </nav>
          )}
        </div>

        {/* Center-Right: Ziggy-style Rounded Pill Search Bar with Peeking Mascot */}
        {showStorefrontLinks && (
          <form
            onSubmit={handleNavSearchSubmit}
            className="group relative hidden flex-1 max-w-xs lg:block xl:max-w-sm"
          >
            <MochiMascot
              variant="sleep"
              className="float-gentle pointer-events-none absolute -top-[22px] right-10 z-10 h-8 w-11 drop-shadow-xs transition-transform duration-300 group-focus-within:-translate-y-1 group-focus-within:rotate-2"
            />
            <div className="relative flex items-center">
              <input
                type="search"
                aria-label="Tìm kiếm sản phẩm trên thanh điều hướng"
                value={navSearch}
                onChange={(e) => setNavSearch(e.target.value)}
                placeholder="Tìm sản phẩm..."
                className="h-10 w-full rounded-full border border-[#7C3A1D]/15 bg-[#FAF6F0] pr-11 pl-4 text-xs font-medium text-[#3D1E10] transition-all placeholder:text-[#6B4E3D]/75 focus:border-[var(--color-primary)] focus:bg-white focus:ring-2 focus:ring-[var(--color-primary)]/15 focus:outline-none"
              />
              <button
                type="submit"
                aria-label="Tìm"
                className="btn-press absolute right-1 inline-flex h-8 w-8 items-center justify-center rounded-full bg-[var(--color-primary)] text-white"
              >
                <Search className="h-3.5 w-3.5" />
              </button>
            </div>
          </form>
        )}

        {/* Operational Role Nav (Admin / Sales / Groomer / Shipper) */}
        {!showStorefrontLinks && (
          <nav
            aria-label="Điều hướng chính"
            className="hidden items-center gap-0.5 xl:flex"
          >
            {isSalesStaff && (
              <>
                <NavLink to="/admin/pos" className={navLinkClass}>
                  Bán tại quầy
                </NavLink>
                <NavLink to="/admin/orders" className={navLinkClass}>
                  <span>Đơn hàng</span>
                  <NavCountBadge count={badges?.adminOrders} label="Đơn hàng cần xử lý" />
                </NavLink>
                <NavLink to="/admin/bookings" className={navLinkClass}>
                  <span>Lịch đặt Spa</span>
                  <NavCountBadge count={badges?.adminBookings} label="Lịch đặt Spa" />
                </NavLink>
                <NavLink to="/admin/catalog" className={navLinkClass}>
                  Sản phẩm
                </NavLink>
                <NavLink to="/admin/inventory" className={navLinkClass}>
                  <span>Tồn kho</span>
                  <NavCountBadge count={badges?.adminInventory} label="Tồn kho cảnh báo" />
                </NavLink>
              </>
            )}

            {isGroomerOnly && (
              <NavLink to="/staff/bookings" className={navLinkClass}>
                <span>Lịch Groomer</span>
                <NavCountBadge count={badges?.staffBookings} label="Lịch Groomer" />
              </NavLink>
            )}

            {isShipperOnly && (
              <NavLink to="/shipper/orders" className={navLinkClass}>
                <span>Giao hàng</span>
                <NavCountBadge count={badges?.shipperOrders} label="Đơn giao hàng" />
              </NavLink>
            )}

            {isAdmin && (
              <div ref={adminNavRef} className="flex items-center gap-1">
                <NavLink to="/admin/dashboard" className={navLinkClass}>
                  Dashboard
                </NavLink>
                {adminGroups.map((group) => {
                  const isGroupOpen = openAdminGroup === group.key
                  const isGroupActive = group.activePrefixes.some((p) => pathname.startsWith(p))
                  return (
                    <div key={group.key} className="relative shrink-0">
                      <button
                        type="button"
                        aria-expanded={isGroupOpen}
                        onClick={() =>
                          setOpenAdminGroup((prev) => (prev === group.key ? null : group.key))
                        }
                        className={`inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2.5 py-2 text-[13px] font-semibold transition-colors ${
                          isGroupActive || isGroupOpen
                            ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                            : 'text-[#12303A] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
                        }`}
                      >
                        <span>{group.label}</span>
                        <NavCountBadge count={group.badgeCount} label={group.badgeLabel} />
                        <ChevronDown className="h-3.5 w-3.5" />
                      </button>

                      {isGroupOpen && (
                        <div className="absolute top-full left-0 z-40 mt-2 w-56 rounded-2xl border border-[#12303A]/12 bg-white p-1.5 shadow-lg">
                          {group.items.map((item) => (
                            <div key={item.to}>
                              {item.dividerBefore && (
                                <div className="my-1 border-t border-[#12303A]/10" />
                              )}
                              <NavLink
                                to={item.to}
                                end={item.end}
                                className={
                                  mobileLinkClass + ' flex items-center justify-between'
                                }
                              >
                                <span>{item.label}</span>
                                {item.count !== undefined && (
                                  <NavCountBadge
                                    count={item.count}
                                    label={item.countLabel}
                                  />
                                )}
                              </NavLink>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  )
                })}
              </div>
            )}
          </nav>
        )}

        {/* Right Icon & Action Cluster (Ziggy-style Account, Wishlist, Cart) */}
        <div className="flex shrink-0 items-center gap-2">
          {showStorefrontLinks && !isAuthenticated && (
            <a
              href="tel:0913444251"
              title="Hotline 0913444251"
              className="hidden items-center gap-1 text-xs font-semibold text-[#5D2912] hover:text-[var(--color-primary)] 2xl:inline-flex"
            >
              <Phone className="h-3.5 w-3.5 text-[var(--color-accent)]" />
              <span>0913444251</span>
            </a>
          )}

          {showStorefrontLinks && (
            <Link
              to="/wishlist"
              aria-label={`Yêu thích (${wishlistCount})`}
              title="Sản phẩm yêu thích"
              className="relative inline-flex h-9 w-9 items-center justify-center rounded-full border border-[#7C3A1D]/15 bg-white text-[#3D1E10] transition-colors hover:bg-[var(--color-surface)]"
            >
              <Heart
                className={`h-4 w-4 ${
                  wishlistCount > 0 ? 'fill-[#E11D48] text-[#E11D48]' : 'text-[#5D2912]'
                }`}
              />
              {wishlistCount > 0 && (
                <span className="absolute -top-1 -right-1 inline-flex h-4 min-w-[16px] items-center justify-center rounded-full bg-[var(--color-accent)] px-1 text-[10px] font-bold leading-none text-white">
                  {wishlistCount}
                </span>
              )}
            </Link>
          )}

          {isAuthenticated && <NotificationBell />}

          <div className="hidden shrink-0 items-center gap-1.5 xl:flex">
            {isCustomer && (
              <Link
                to="/cart"
                aria-label={`Giỏ hàng (${cartTotalQty})`}
                className="relative inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#7C3A1D]/15 bg-white px-3 text-xs font-semibold text-[#3D1E10] hover:bg-[var(--color-surface)]"
              >
                <ShoppingCart className="h-4 w-4 shrink-0 text-[var(--color-primary)]" />
                <span>Giỏ hàng</span>
                <span className="rounded-full bg-[var(--color-accent)] px-1.5 py-0.5 text-[10px] font-bold text-white">
                  {cartTotalQty}
                </span>
              </Link>
            )}

            {isAuthenticated && user ? (
              <>
                <Link
                  to="/profile"
                  title="Hồ sơ cá nhân"
                  className="inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#7C3A1D]/15 bg-[#FAF6F0] px-3 text-xs font-semibold text-[#3D1E10] hover:bg-[var(--color-surface)]"
                >
                  {user.role === 'ADMIN' ? (
                    <Shield className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                  ) : (
                    <User className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                  )}
                  <span className="max-w-[110px] truncate">{user.fullName}</span>
                  {user.role !== 'CUSTOMER' && (
                    <span className="rounded-full bg-[var(--color-badge)] px-1.5 py-0.5 text-[10px] font-bold text-[#3D1E10]">
                      {user.role}
                    </span>
                  )}
                </Link>
                <button
                  type="button"
                  disabled={loggingOut}
                  onClick={handleLogout}
                  className="btn-press inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-[#7C3A1D]/15 bg-white px-3 text-xs font-semibold text-[#3D1E10] hover:bg-[#FFF3F0] hover:text-[var(--color-accent)] disabled:opacity-60"
                >
                  <LogOut className="h-3.5 w-3.5 shrink-0" />
                  <span>Đăng xuất</span>
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="inline-flex h-9 shrink-0 items-center justify-center whitespace-nowrap rounded-full border border-[#7C3A1D]/15 bg-white px-3.5 text-xs font-semibold text-[#3D1E10] hover:bg-[var(--color-surface)]"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/register"
                  className="btn-press inline-flex h-9 shrink-0 items-center justify-center whitespace-nowrap rounded-full bg-[var(--color-primary)] px-3.5 text-xs font-semibold text-white"
                >
                  Đăng ký
                </Link>
              </>
            )}
          </div>

          <button
            type="button"
            aria-label="Mở menu điều hướng"
            onClick={() => setMobileOpen((prev) => !prev)}
            className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-[#7C3A1D]/15 text-[#3D1E10] xl:hidden"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <div className="border-t border-[#12303A]/10 bg-white px-4 py-4 xl:hidden">
          <div className="flex flex-col gap-1.5">
            {showStorefrontLinks && (
              <>
                <form onSubmit={handleNavSearchSubmit} className="mb-2 flex items-center gap-2">
                  <div className="relative flex-1">
                    <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
                    <input
                      type="search"
                      aria-label="Tìm kiếm sản phẩm"
                      value={navSearch}
                      onChange={(e) => setNavSearch(e.target.value)}
                      placeholder="Tìm hạt, pate, thẻ tên..."
                      className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-[#FAFCFC] pr-3 pl-9 text-sm"
                    />
                  </div>
                  <button
                    type="submit"
                    className="h-10 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                  >
                    Tìm
                  </button>
                </form>
                <NavLink to="/" end className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Trang chủ
                </NavLink>
                <NavLink to="/products" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Cửa hàng
                </NavLink>
                <NavLink to="/services" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Dịch vụ Spa
                </NavLink>
              </>
            )}
            {isAuthenticated && (
              <NavLink to="/profile" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                Hồ sơ cá nhân
              </NavLink>
            )}
            {isCustomer && (
              <>
                <NavLink to="/pets" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Boss của tôi
                </NavLink>
                <NavLink
                  to="/bookings"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Lịch Spa</span>
                  <NavCountBadge count={badges?.customerBookings} label="Lịch Spa" />
                </NavLink>
                <NavLink to="/cart" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Giỏ hàng ({cartTotalQty})
                </NavLink>
                <NavLink
                  to="/orders"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Đơn hàng</span>
                  <NavCountBadge count={badges?.customerOrders} label="Đơn hàng" />
                </NavLink>
              </>
            )}
            {isSalesStaff && (
              <>
                <NavLink
                  to="/admin/pos"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Bán tại quầy (POS)
                </NavLink>
                <NavLink
                  to="/admin/orders"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Đơn hàng</span>
                  <NavCountBadge count={badges?.adminOrders} label="Đơn hàng cần xử lý" />
                </NavLink>
                <NavLink
                  to="/admin/bookings"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Lịch đặt Spa</span>
                  <NavCountBadge count={badges?.adminBookings} label="Lịch đặt Spa" />
                </NavLink>
                <NavLink
                  to="/admin/catalog"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Sản phẩm
                </NavLink>
                <NavLink
                  to="/admin/inventory"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>Tồn kho</span>
                  <NavCountBadge count={badges?.adminInventory} label="Tồn kho cảnh báo" />
                </NavLink>
              </>
            )}
            {isGroomerOnly && (
              <NavLink
                to="/staff/bookings"
                className={mobileLinkClass + ' flex items-center justify-between'}
                onClick={() => setMobileOpen(false)}
              >
                <span>Lịch Groomer</span>
                <NavCountBadge count={badges?.staffBookings} label="Lịch Groomer" />
              </NavLink>
            )}
            {isShipperOnly && (
              <NavLink
                to="/shipper/orders"
                className={mobileLinkClass + ' flex items-center justify-between'}
                onClick={() => setMobileOpen(false)}
              >
                <span>Giao hàng</span>
                <NavCountBadge count={badges?.shipperOrders} label="Đơn giao hàng" />
              </NavLink>
            )}
            {isAdmin && (
              <>
                <NavLink
                  to="/admin/dashboard"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Dashboard
                </NavLink>
                {adminGroups.map((group) => (
                  <div key={group.key} className="space-y-1 pt-2">
                    <p className="px-3 text-[11px] font-bold uppercase tracking-wider text-[#4A636C]">
                      {group.label}
                    </p>
                    {group.items.map((item) => (
                      <NavLink
                        key={item.to}
                        to={item.to}
                        end={item.end}
                        className={mobileLinkClass + ' flex items-center justify-between'}
                        onClick={() => setMobileOpen(false)}
                      >
                        <span>{item.label}</span>
                        {item.count !== undefined && (
                          <NavCountBadge count={item.count} label={item.countLabel} />
                        )}
                      </NavLink>
                    ))}
                  </div>
                ))}
              </>
            )}
            {isAuthenticated ? (
              <button
                type="button"
                disabled={loggingOut}
                onClick={handleLogout}
                className="inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-[#12303A] px-4 text-sm font-semibold text-white"
              >
                <LogOut className="h-4 w-4" />
                <span>Đăng xuất ({user?.fullName})</span>
              </button>
            ) : (
              <div className="grid grid-cols-2 gap-2 pt-1">
                <Link
                  to="/login"
                  onClick={() => setMobileOpen(false)}
                  className="inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 text-sm font-semibold text-[#12303A]"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/register"
                  onClick={() => setMobileOpen(false)}
                  className="inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] text-sm font-semibold text-white"
                >
                  Đăng ký
                </Link>
              </div>
            )}
          </div>
        </div>
      )}

      <SeasonalHeaderDecor
        hidden={isAdminRoute || isShipperOnly || isGroomerOnly || isSalesStaff || isAdmin}
      />
    </header>
  )
}
