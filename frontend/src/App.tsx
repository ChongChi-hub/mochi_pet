import { Suspense, lazy, useEffect, type ReactElement } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { Navbar } from './components/Navbar'
import { AiAssistantWidget } from './components/AiAssistantWidget'
import { ProtectedRoute } from './components/ProtectedRoute'
import { SeasonalEffectCanvas } from './components/SeasonalEffectCanvas'
import { WebSocketProvider } from './contexts/WebSocketContext'
import { getDefaultHomeForRole } from './lib/routeAccess'
import { applyPrivateRouteMeta } from './lib/seo'
import { useAuthStore } from './stores/authStore'
import { HomePage } from './pages/public/HomePage'
import { ProductDetailPage } from './pages/public/ProductDetailPage'

const SupportWidget = lazy(() =>
  import('./components/SupportWidget').then((m) => ({ default: m.SupportWidget })),
)
const AdminBookingsPage = lazy(() =>
  import('./pages/admin/AdminBookingsPage').then((m) => ({ default: m.AdminBookingsPage })),
)
const AdminBranchesPage = lazy(() =>
  import('./pages/admin/AdminBranchesPage').then((m) => ({ default: m.AdminBranchesPage })),
)
const AdminCatalogPage = lazy(() =>
  import('./pages/admin/AdminCatalogPage').then((m) => ({ default: m.AdminCatalogPage })),
)
const AdminDashboardPage = lazy(() =>
  import('./pages/admin/AdminDashboardPage').then((m) => ({ default: m.AdminDashboardPage })),
)
const AdminInventoryPage = lazy(() =>
  import('./pages/admin/AdminInventoryPage').then((m) => ({ default: m.AdminInventoryPage })),
)
const AdminOrdersPage = lazy(() =>
  import('./pages/admin/AdminOrdersPage').then((m) => ({ default: m.AdminOrdersPage })),
)
const AdminPosPage = lazy(() =>
  import('./pages/admin/AdminPosPage').then((m) => ({ default: m.AdminPosPage })),
)
const AdminReviewsPage = lazy(() =>
  import('./pages/admin/AdminReviewsPage').then((m) => ({ default: m.AdminReviewsPage })),
)
const AdminServicesPage = lazy(() =>
  import('./pages/admin/AdminServicesPage').then((m) => ({ default: m.AdminServicesPage })),
)
const AdminSupportPage = lazy(() =>
  import('./pages/admin/AdminSupportPage').then((m) => ({ default: m.AdminSupportPage })),
)
const AdminThemePage = lazy(() =>
  import('./pages/admin/AdminThemePage').then((m) => ({ default: m.AdminThemePage })),
)
const AdminUsersPage = lazy(() =>
  import('./pages/admin/AdminUsersPage').then((m) => ({ default: m.AdminUsersPage })),
)
const AdminVouchersPage = lazy(() =>
  import('./pages/admin/AdminVouchersPage').then((m) => ({ default: m.AdminVouchersPage })),
)
const BookingDetailPage = lazy(() =>
  import('./pages/customer/BookingDetailPage').then((m) => ({ default: m.BookingDetailPage })),
)
const BookingsPage = lazy(() =>
  import('./pages/customer/BookingsPage').then((m) => ({ default: m.BookingsPage })),
)
const BookSpaPage = lazy(() =>
  import('./pages/customer/BookSpaPage').then((m) => ({ default: m.BookSpaPage })),
)
const CartPage = lazy(() =>
  import('./pages/customer/CartPage').then((m) => ({ default: m.CartPage })),
)
const CatalogPage = lazy(() =>
  import('./pages/public/CatalogPage').then((m) => ({ default: m.CatalogPage })),
)
const CheckoutPage = lazy(() =>
  import('./pages/customer/CheckoutPage').then((m) => ({ default: m.CheckoutPage })),
)
const ForgotPasswordPage = lazy(() =>
  import('./pages/auth/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })),
)
const LoginPage = lazy(() =>
  import('./pages/auth/LoginPage').then((m) => ({ default: m.LoginPage })),
)
const OrderDetailPage = lazy(() =>
  import('./pages/customer/OrderDetailPage').then((m) => ({ default: m.OrderDetailPage })),
)
const OrdersPage = lazy(() =>
  import('./pages/customer/OrdersPage').then((m) => ({ default: m.OrdersPage })),
)
const PayosReturnPage = lazy(() =>
  import('./pages/customer/PayosReturnPage').then((m) => ({ default: m.PayosReturnPage })),
)
const PetDetailPage = lazy(() =>
  import('./pages/customer/PetDetailPage').then((m) => ({ default: m.PetDetailPage })),
)
const PetsPage = lazy(() =>
  import('./pages/customer/PetsPage').then((m) => ({ default: m.PetsPage })),
)
const ProfilePage = lazy(() =>
  import('./pages/customer/ProfilePage').then((m) => ({ default: m.ProfilePage })),
)
const RegisterPage = lazy(() =>
  import('./pages/auth/RegisterPage').then((m) => ({ default: m.RegisterPage })),
)
const ResetPasswordPage = lazy(() =>
  import('./pages/auth/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })),
)
const ServicesPage = lazy(() =>
  import('./pages/public/ServicesPage').then((m) => ({ default: m.ServicesPage })),
)
const WishlistPage = lazy(() =>
  import('./pages/public/WishlistPage').then((m) => ({ default: m.WishlistPage })),
)
const ShipperOrdersPage = lazy(() =>
  import('./pages/staff/ShipperOrdersPage').then((m) => ({ default: m.ShipperOrdersPage })),
)
const StaffBookingsPage = lazy(() =>
  import('./pages/staff/StaffBookingsPage').then((m) => ({ default: m.StaffBookingsPage })),
)

function RouteLoadingFallback() {
  return (
    <div className="mx-auto flex min-h-[45vh] max-w-7xl items-center justify-center px-4 text-sm font-semibold text-[#4A636C]">
      Đang tải nội dung trang...
    </div>
  )
}

function StorefrontRoute({ children }: { children: ReactElement }) {
  const user = useAuthStore((state) => state.user)
  const accessToken = useAuthStore((state) => state.accessToken)
  if (accessToken && user) {
    const defaultHome = getDefaultHomeForRole(user.role)
    if (defaultHome !== '/') {
      return <Navigate to={defaultHome} replace />
    }
  }
  return children
}

export function AppShell() {
  const { pathname } = useLocation()
  const user = useAuthStore((state) => state.user)
  const isStaffWorkspaceRole =
    user?.role === 'SALES' || user?.role === 'GROOMER' || user?.role === 'SHIPPER'
  const isAdminRoute =
    pathname.startsWith('/admin') ||
    pathname.startsWith('/staff') ||
    pathname.startsWith('/shipper')

  useEffect(() => {
    applyPrivateRouteMeta(pathname)
  }, [pathname])

  return (
    <div className="relative min-h-screen bg-[#FAFCFC] text-[var(--color-ink)]">
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-[60] focus:rounded-lg focus:bg-[#12303A] focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-white"
      >
        Chuyển tới nội dung chính
      </a>

      <SeasonalEffectCanvas disabled={isAdminRoute || isStaffWorkspaceRole} />
      <Navbar />

      <main id="main-content">
        <Suspense fallback={<RouteLoadingFallback />}>
          <Routes>
          <Route
            path="/"
            element={
              <StorefrontRoute>
                <HomePage />
              </StorefrontRoute>
            }
          />
          <Route
            path="/products"
            element={
              <StorefrontRoute>
                <CatalogPage />
              </StorefrontRoute>
            }
          />
          <Route
            path="/products/:slug"
            element={
              <StorefrontRoute>
                <ProductDetailPage />
              </StorefrontRoute>
            }
          />
          <Route
            path="/services"
            element={
              <StorefrontRoute>
                <ServicesPage />
              </StorefrontRoute>
            }
          />
          <Route
            path="/wishlist"
            element={
              <StorefrontRoute>
                <WishlistPage />
              </StorefrontRoute>
            }
          />
          <Route path="/payment/payos-return" element={<PayosReturnPage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route
            path="/profile"
            element={
              <ProtectedRoute>
                <ProfilePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/pets"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <PetsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/pets/:id"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <PetDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/cart"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <CartPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/checkout"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <CheckoutPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/orders"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <OrdersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/orders/:code"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <OrderDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/bookings/new"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <BookSpaPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/bookings"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <BookingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/bookings/:code"
            element={
              <ProtectedRoute allowedRoles={['CUSTOMER']}>
                <BookingDetailPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/dashboard"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminDashboardPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/users"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminUsersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/services"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminServicesPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/branches"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminBranchesPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/vouchers"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminVouchersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/support"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminSupportPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/reviews"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminReviewsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/theme"
            element={
              <ProtectedRoute allowedRoles={['ADMIN']}>
                <AdminThemePage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/pos"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SALES']}>
                <AdminPosPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/catalog"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SALES']}>
                <AdminCatalogPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/inventory"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SALES']}>
                <AdminInventoryPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/orders"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SALES']}>
                <AdminOrdersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/admin/bookings"
            element={
              <ProtectedRoute allowedRoles={['ADMIN', 'SALES']}>
                <AdminBookingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/staff/bookings"
            element={
              <ProtectedRoute allowedRoles={['GROOMER', 'ADMIN']}>
                <StaffBookingsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/shipper/orders"
            element={
              <ProtectedRoute allowedRoles={['SHIPPER', 'ADMIN']}>
                <ShipperOrdersPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="*"
            element={
              <Navigate
                to={user ? getDefaultHomeForRole(user.role) : '/'}
                replace
              />
            }
          />
        </Routes>
        </Suspense>
      </main>

      <AiAssistantWidget />
      {user?.role === 'CUSTOMER' && (
        <Suspense fallback={null}>
          <SupportWidget />
        </Suspense>
      )}
    </div>
  )
}

export function App() {
  return (
    <BrowserRouter>
      <WebSocketProvider>
        <AppShell />
      </WebSocketProvider>
    </BrowserRouter>
  )
}

export default App
