import { useEffect, useRef, useState } from 'react'
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import {
  ChevronDown,
  LogOut,
  Menu,
  Shield,
  ShoppingCart,
  User,
  X,
} from 'lucide-react'
import { authApi } from '../lib/api'
import { cartApi } from '../lib/cartApi'
import { navigationApi } from '../lib/navigationApi'
import { useAuthStore } from '../stores/authStore'
import { BrandLogo } from './BrandLogo'
import { NotificationBell } from './NotificationBell'
import { SeasonalHeaderDecor } from './SeasonalHeaderDecor'

function NavCountBadge({ count, label }: { count?: number; label?: string }) {
  if (!count || count <= 0) {
    return null
  }
  return (
    <span
      aria-label={label ? `${label}: ${count}` : `${count} thông báo mới`}
      className="ml-1 inline-flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-[#EF4444] px-1 text-[10px] font-bold leading-none text-white shadow-xs"
    >
      {count > 99 ? '99+' : count}
    </span>
  )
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
  const [adminMenuOpen, setAdminMenuOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)
  const adminMenuRef = useRef<HTMLDivElement>(null)

  const isAuthenticated = Boolean(accessToken && user)
  const isCustomer = Boolean(isAuthenticated && user?.role === 'CUSTOMER')
  const isAdmin = Boolean(isAuthenticated && user?.role === 'ADMIN')
  const isGroomerOnly = Boolean(isAuthenticated && user?.role === 'GROOMER')
  const isGroomerOrAdmin = Boolean(
    isAuthenticated && (user?.role === 'GROOMER' || user?.role === 'ADMIN'),
  )
  const isShipperOnly = Boolean(isAuthenticated && user?.role === 'SHIPPER')
  const isShipperOrAdmin = Boolean(
    isAuthenticated && (user?.role === 'SHIPPER' || user?.role === 'ADMIN'),
  )
  const isAdminRoute =
    pathname.startsWith('/admin') ||
    pathname.startsWith('/staff') ||
    pathname.startsWith('/shipper')
  const isCatalogStaff = Boolean(
    isAuthenticated && (user?.role === 'ADMIN' || user?.role === 'SALES'),
  )

  useEffect(() => {
    setMobileOpen(false)
    setAdminMenuOpen(false)
  }, [pathname])

  useEffect(() => {
    if (!adminMenuOpen) return
    const handleOutsideClick = (event: MouseEvent) => {
      if (adminMenuRef.current && !adminMenuRef.current.contains(event.target as Node)) {
        setAdminMenuOpen(false)
      }
    }
    document.addEventListener('mousedown', handleOutsideClick)
    return () => document.removeEventListener('mousedown', handleOutsideClick)
  }, [adminMenuOpen])

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
    enabled: isCustomer,
  })
  const cartTotalQty = isCustomer ? (cartQuery.data?.totalQuantity ?? 0) : 0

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
      setAdminMenuOpen(false)
      navigate('/login', { replace: true, state: null })
    }
  }

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `inline-flex shrink-0 items-center whitespace-nowrap rounded-lg px-2.5 py-2 text-[13px] font-semibold transition-colors ${
      isActive
        ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
        : 'text-[#12303A] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
    }`

  const mobileLinkClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-xl px-3 py-2 text-sm font-semibold transition-colors ${
      isActive
        ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
        : 'text-[#12303A] hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]'
    }`

  return (
    <header
      className="sticky top-0 z-30 border-b bg-white"
      style={{ borderColor: 'var(--header-accent-border)' }}
    >
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-2.5 sm:px-6 lg:px-8">
        <BrandLogo />

        <nav
          aria-label="Điều hướng chính"
          className="hidden min-w-0 items-center gap-1 xl:flex"
        >
          {!isAdmin && (
            <>
              <NavLink to="/" end className={navLinkClass}>
                Trang chủ
              </NavLink>
              <NavLink to="/products" className={navLinkClass}>
                Cửa hàng
              </NavLink>
              <NavLink to="/services" className={navLinkClass}>
                Dịch vụ Spa
              </NavLink>
            </>
          )}

          {isCustomer && (
            <>
              <NavLink to="/pets" className={navLinkClass}>
                Thú cưng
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

          {isCatalogStaff && (
            <>
              {isAdmin && (
                <NavLink to="/admin/dashboard" className={navLinkClass}>
                  Dashboard
                </NavLink>
              )}
              <NavLink to="/admin/catalog" className={navLinkClass}>
                Sản phẩm
              </NavLink>
              <NavLink to="/admin/inventory" className={navLinkClass}>
                <span>Tồn kho</span>
                <NavCountBadge count={badges?.adminInventory} label="Tồn kho cảnh báo" />
              </NavLink>
              <NavLink to="/admin/orders" className={navLinkClass}>
                <span>Đơn hàng</span>
                <NavCountBadge count={badges?.adminOrders} label="Đơn hàng cần xử lý" />
              </NavLink>
              <NavLink to="/admin/bookings" className={navLinkClass}>
                <span>Lịch đặt Spa</span>
                <NavCountBadge count={badges?.adminBookings} label="Lịch đặt Spa" />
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
            <div ref={adminMenuRef} className="relative shrink-0">
              <button
                type="button"
                aria-expanded={adminMenuOpen}
                onClick={() => setAdminMenuOpen((prev) => !prev)}
                className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2.5 py-2 text-[13px] font-semibold text-[#12303A] transition-colors hover:bg-[var(--color-surface-alt)] hover:text-[var(--color-primary)]"
              >
                <span>Quản trị</span>
                <NavCountBadge count={badges?.adminSupport} label="Quản trị CSKH" />
                <ChevronDown className="h-3.5 w-3.5" />
              </button>
              {adminMenuOpen && (
                <div className="absolute top-full left-0 z-40 mt-2 w-56 rounded-2xl border border-[#12303A]/12 bg-white p-1.5 shadow-lg">
                  <NavLink to="/admin/support" className={mobileLinkClass + ' flex items-center justify-between'}>
                    <span>CSKH &amp; Phản ánh</span>
                    <NavCountBadge count={badges?.adminSupport} label="CSKH chưa đọc" />
                  </NavLink>
                  <NavLink to="/admin/reviews" className={mobileLinkClass + ' block'}>
                    Đánh giá sản phẩm
                  </NavLink>
                  <NavLink to="/admin/branches" className={mobileLinkClass + ' block'}>
                    Chi nhánh &amp; Cơ sở
                  </NavLink>
                  <NavLink to="/admin/vouchers" className={mobileLinkClass + ' block'}>
                    Phiếu giảm giá
                  </NavLink>
                  <NavLink to="/admin/services" className={mobileLinkClass + ' block'}>
                    Dịch vụ &amp; Ca
                  </NavLink>
                  <NavLink to="/staff/bookings" className={mobileLinkClass + ' flex items-center justify-between'}>
                    <span>Lịch Groomer</span>
                    <NavCountBadge count={badges?.staffBookings} label="Lịch Groomer" />
                  </NavLink>
                  <NavLink to="/shipper/orders" className={mobileLinkClass + ' flex items-center justify-between'}>
                    <span>Đơn giao (Shipper)</span>
                    <NavCountBadge count={badges?.shipperOrders} label="Đơn giao hàng" />
                  </NavLink>
                  <NavLink to="/admin/users" className={mobileLinkClass + ' block'}>
                    Quản trị người dùng
                  </NavLink>
                  <NavLink to="/admin/theme" className={mobileLinkClass + ' block'}>
                    Giao diện &amp; Chủ đề
                  </NavLink>
                  <div className="my-1 border-t border-[#12303A]/10" />
                  <NavLink to="/" end className={mobileLinkClass + ' block'}>
                    Trang chủ
                  </NavLink>
                  <NavLink to="/products" className={mobileLinkClass + ' block'}>
                    Cửa hàng
                  </NavLink>
                  <NavLink to="/services" className={mobileLinkClass + ' block'}>
                    Dịch vụ Spa
                  </NavLink>
                </div>
              )}
            </div>
          )}
        </nav>

        <div className="flex shrink-0 items-center gap-2">
          {isAuthenticated && <NotificationBell />}

          <div className="hidden shrink-0 items-center gap-2 xl:flex">
            {isCustomer && (
              <Link
                to="/cart"
                className="inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-xl border border-[#12303A]/15 bg-white px-2.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                <ShoppingCart className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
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
                  className="inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-xl border border-[#12303A]/12 bg-[#F4FAF9] px-2.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  {user.role === 'ADMIN' ? (
                    <Shield className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                  ) : (
                    <User className="h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                  )}
                  <span className="max-w-[110px] truncate">{user.fullName}</span>
                  <span className="rounded-full bg-[var(--color-badge)] px-1.5 py-0.5 text-[10px] font-bold text-[#12303A]">
                    {user.role}
                  </span>
                </Link>
                <button
                  type="button"
                  disabled={loggingOut}
                  onClick={handleLogout}
                  className="btn-press inline-flex h-9 shrink-0 items-center gap-1.5 whitespace-nowrap rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[#FFF3F0] hover:text-[var(--color-accent)] disabled:opacity-60"
                >
                  <LogOut className="h-3.5 w-3.5 shrink-0" />
                  <span>Đăng xuất</span>
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="inline-flex h-9 shrink-0 items-center justify-center whitespace-nowrap rounded-xl border border-[#12303A]/15 bg-white px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/register"
                  className="btn-press inline-flex h-9 shrink-0 items-center justify-center whitespace-nowrap rounded-xl bg-[var(--color-primary)] px-3.5 text-xs font-semibold text-white"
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
            className="inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-[#12303A]/15 text-[#12303A] xl:hidden"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <div className="border-t border-[#12303A]/10 bg-white px-4 py-4 xl:hidden">
          <div className="flex flex-col gap-1.5">
            <NavLink to="/" end className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
              Trang chủ
            </NavLink>
            <NavLink to="/products" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
              Cửa hàng
            </NavLink>
            <NavLink to="/services" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
              Dịch vụ Spa
            </NavLink>
            {isAuthenticated && (
              <NavLink to="/profile" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                Hồ sơ cá nhân
              </NavLink>
            )}
            {isCustomer && (
              <>
                <NavLink to="/pets" className={mobileLinkClass} onClick={() => setMobileOpen(false)}>
                  Thú cưng của tôi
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
            {isCatalogStaff && (
              <>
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
              </>
            )}
            {isGroomerOrAdmin && (
              <NavLink
                to="/staff/bookings"
                className={mobileLinkClass + ' flex items-center justify-between'}
                onClick={() => setMobileOpen(false)}
              >
                <span>Lịch Groomer</span>
                <NavCountBadge count={badges?.staffBookings} label="Lịch Groomer" />
              </NavLink>
            )}
            {isShipperOrAdmin && (
              <NavLink
                to="/shipper/orders"
                className={mobileLinkClass + ' flex items-center justify-between'}
                onClick={() => setMobileOpen(false)}
              >
                <span>{isAdmin ? 'Đơn giao (Shipper)' : 'Giao hàng'}</span>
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
                <NavLink
                  to="/admin/support"
                  className={mobileLinkClass + ' flex items-center justify-between'}
                  onClick={() => setMobileOpen(false)}
                >
                  <span>CSKH &amp; Phản ánh</span>
                  <NavCountBadge count={badges?.adminSupport} label="CSKH chưa đọc" />
                </NavLink>
                <NavLink
                  to="/admin/reviews"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Đánh giá sản phẩm
                </NavLink>
                <NavLink
                  to="/admin/branches"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Chi nhánh &amp; Cơ sở
                </NavLink>
                <NavLink
                  to="/admin/vouchers"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Phiếu giảm giá
                </NavLink>
                <NavLink
                  to="/admin/services"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Dịch vụ &amp; Ca
                </NavLink>
                <NavLink
                  to="/admin/users"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Quản trị người dùng
                </NavLink>
                <NavLink
                  to="/admin/theme"
                  className={mobileLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Giao diện &amp; Chủ đề
                </NavLink>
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

      <SeasonalHeaderDecor hidden={isAdminRoute} />
    </header>
  )
}
