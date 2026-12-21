import { useState } from 'react'
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { LogOut, Menu, Pause, Play, Shield, ShoppingCart, User, X } from 'lucide-react'
import { authApi } from '../lib/api'
import { cartApi } from '../lib/cartApi'
import { useAuthStore } from '../stores/authStore'
import { useSeasonalTheme } from '../themes/SeasonalContext'
import { BrandLogo } from './BrandLogo'
import { NotificationBell } from './NotificationBell'
import { SeasonalHeaderDecor } from './SeasonalHeaderDecor'

export function Navbar() {
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { effectsEnabled, setEffectsEnabled } = useSeasonalTheme()
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  const refreshToken = useAuthStore((state) => state.refreshToken)
  const clearAuth = useAuthStore((state) => state.clearAuth)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  const isAuthenticated = Boolean(accessToken && user)
  const isCustomer = Boolean(isAuthenticated && user?.role === 'CUSTOMER')
  const isAdmin = Boolean(isAuthenticated && user?.role === 'ADMIN')
  const isGroomerOrAdmin = Boolean(
    isAuthenticated && (user?.role === 'GROOMER' || user?.role === 'ADMIN'),
  )
  const isAdminRoute = pathname.startsWith('/admin') || pathname.startsWith('/staff')
  const isCatalogStaff = Boolean(
    isAuthenticated && (user?.role === 'ADMIN' || user?.role === 'SALES'),
  )

  const cartQuery = useQuery({
    queryKey: ['cart'],
    queryFn: cartApi.getCart,
    enabled: isCustomer,
  })
  const cartTotalQty = isCustomer ? (cartQuery.data?.totalQuantity ?? 0) : 0

  const handleLogout = async () => {
    setLoggingOut(true)
    try {
      if (refreshToken) {
        await authApi.logout(refreshToken)
      }
    } catch {
      // Clear local session even if server token already expired/revoked
    } finally {
      clearAuth()
      queryClient.clear()
      setLoggingOut(false)
      setMobileOpen(false)
      navigate('/login')
    }
  }

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `rounded-lg px-3 py-2 text-sm font-semibold transition-colors ${
      isActive
        ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
        : 'text-[#12303A] hover:text-[var(--color-primary)]'
    }`

  return (
    <header
      className="sticky top-0 z-30 border-b bg-white/95 backdrop-blur-md"
      style={{ borderColor: 'var(--header-accent-border)' }}
    >
      <div className="mx-auto flex max-w-7xl items-center justify-between gap-4 px-4 py-3 sm:px-6 lg:px-8">
        <BrandLogo />

        <nav aria-label="Điều hướng chính" className="hidden items-center gap-2 md:flex">
          <NavLink to="/" end className={navLinkClass}>
            Trang chủ
          </NavLink>
          <NavLink to="/products" className={navLinkClass}>
            Cửa hàng
          </NavLink>
          <NavLink to="/services" className={navLinkClass}>
            Dịch vụ Spa
          </NavLink>
          {isAuthenticated && (
            <NavLink to="/profile" className={navLinkClass}>
              Hồ sơ cá nhân
            </NavLink>
          )}
          {isCustomer && (
            <>
              <NavLink to="/pets" className={navLinkClass}>
                Thú cưng của tôi
              </NavLink>
              <NavLink to="/bookings" className={navLinkClass}>
                Lịch Spa
              </NavLink>
              <NavLink to="/orders" className={navLinkClass}>
                Đơn hàng
              </NavLink>
            </>
          )}
          {isCatalogStaff && (
            <>
              <NavLink to="/admin/catalog" className={navLinkClass}>
                Sản phẩm
              </NavLink>
              <NavLink to="/admin/inventory" className={navLinkClass}>
                Tồn kho
              </NavLink>
              <NavLink to="/admin/orders" className={navLinkClass}>
                Đơn hàng
              </NavLink>
              <NavLink to="/admin/bookings" className={navLinkClass}>
                Lịch đặt Spa
              </NavLink>
            </>
          )}
          {isGroomerOrAdmin && (
            <NavLink to="/staff/bookings" className={navLinkClass}>
              Lịch Groomer
            </NavLink>
          )}
          {isAdmin && (
            <>
              <NavLink to="/admin/dashboard" className={navLinkClass}>
                Dashboard
              </NavLink>
              <NavLink to="/admin/services" className={navLinkClass}>
                Dịch vụ &amp; Ca
              </NavLink>
              <NavLink to="/admin/users" className={navLinkClass}>
                Quản trị người dùng
              </NavLink>
            </>
          )}
        </nav>

        <div className="flex items-center gap-2.5">
          {isAuthenticated && <NotificationBell />}

          <div className="hidden items-center gap-2.5 md:flex">
            {!isAdminRoute && (
              <button
                type="button"
                onClick={() => setEffectsEnabled(!effectsEnabled)}
                title={effectsEnabled ? 'Tạm dừng tuyết rơi' : 'Bật hiệu ứng tuyết rơi'}
                className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                {effectsEnabled ? (
                  <>
                    <Pause className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                    <span>Tắt tuyết</span>
                  </>
                ) : (
                  <>
                    <Play className="h-3.5 w-3.5 text-[var(--color-accent)]" />
                    <span>Bật tuyết</span>
                  </>
                )}
              </button>
            )}

            {isCustomer && (
              <Link
                to="/cart"
                className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
              >
                <ShoppingCart className="h-3.5 w-3.5 text-[var(--color-primary)]" />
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
                  className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/12 bg-[#F4FAF9] px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  {user.role === 'ADMIN' ? (
                    <Shield className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                  ) : (
                    <User className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                  )}
                  <span className="max-w-[140px] truncate">{user.fullName}</span>
                  <span className="rounded-full bg-[var(--color-badge)] px-2 py-0.5 text-[10px] font-bold text-[#12303A]">
                    {user.role}
                  </span>
                </Link>
                <button
                  type="button"
                  disabled={loggingOut}
                  onClick={handleLogout}
                  className="btn-press inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 bg-white px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[#FFF3F0] hover:text-[var(--color-accent)] disabled:opacity-60"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  <span>Đăng xuất</span>
                </button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-sm font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                >
                  Đăng nhập
                </Link>
                <Link
                  to="/register"
                  className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-sm font-semibold text-white"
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
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-[#12303A]/15 text-[#12303A] md:hidden"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {mobileOpen && (
        <div className="border-t border-[#12303A]/10 bg-white px-4 py-4 md:hidden">
          <div className="flex flex-col gap-2">
            <NavLink to="/" end className={navLinkClass} onClick={() => setMobileOpen(false)}>
              Trang chủ
            </NavLink>
            <NavLink to="/products" className={navLinkClass} onClick={() => setMobileOpen(false)}>
              Cửa hàng
            </NavLink>
            <NavLink to="/services" className={navLinkClass} onClick={() => setMobileOpen(false)}>
              Dịch vụ Spa
            </NavLink>
            {isAuthenticated && (
              <NavLink to="/profile" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                Hồ sơ cá nhân
              </NavLink>
            )}
            {isCustomer && (
              <>
                <NavLink to="/pets" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                  Thú cưng của tôi
                </NavLink>
                <NavLink to="/bookings" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                  Lịch Spa
                </NavLink>
                <NavLink to="/cart" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                  Giỏ hàng ({cartTotalQty})
                </NavLink>
                <NavLink to="/orders" className={navLinkClass} onClick={() => setMobileOpen(false)}>
                  Đơn hàng
                </NavLink>
              </>
            )}
            {isCatalogStaff && (
              <>
                <NavLink
                  to="/admin/catalog"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Sản phẩm
                </NavLink>
                <NavLink
                  to="/admin/inventory"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Tồn kho
                </NavLink>
                <NavLink
                  to="/admin/orders"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Đơn hàng
                </NavLink>
                <NavLink
                  to="/admin/bookings"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Lịch đặt Spa
                </NavLink>
              </>
            )}
            {isGroomerOrAdmin && (
              <NavLink
                to="/staff/bookings"
                className={navLinkClass}
                onClick={() => setMobileOpen(false)}
              >
                Lịch Groomer
              </NavLink>
            )}
            {isAdmin && (
              <>
                <NavLink
                  to="/admin/dashboard"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Dashboard
                </NavLink>
                <NavLink
                  to="/admin/services"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Dịch vụ &amp; Ca
                </NavLink>
                <NavLink
                  to="/admin/users"
                  className={navLinkClass}
                  onClick={() => setMobileOpen(false)}
                >
                  Quản trị người dùng
                </NavLink>
              </>
            )}
            {!isAdminRoute && (
              <button
                type="button"
                onClick={() => setEffectsEnabled(!effectsEnabled)}
                className="inline-flex h-10 items-center justify-center gap-2 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A]"
              >
                {effectsEnabled ? 'Tắt tuyết rơi' : 'Bật tuyết rơi'}
              </button>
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
