import { type ReactElement } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation } from 'react-router-dom'
import { Navbar } from './components/Navbar'
import { AiAssistantWidget } from './components/AiAssistantWidget'
import { ProtectedRoute } from './components/ProtectedRoute'
import { SeasonalEffectCanvas } from './components/SeasonalEffectCanvas'
import { SupportWidget } from './components/SupportWidget'
import { WebSocketProvider } from './contexts/WebSocketContext'
import { getDefaultHomeForRole } from './lib/routeAccess'
import { useAuthStore } from './stores/authStore'
import { AdminBookingsPage } from './pages/AdminBookingsPage'
import { AdminBranchesPage } from './pages/AdminBranchesPage'
import { AdminCatalogPage } from './pages/AdminCatalogPage'
import { AdminDashboardPage } from './pages/AdminDashboardPage'
import { AdminInventoryPage } from './pages/AdminInventoryPage'
import { AdminOrdersPage } from './pages/AdminOrdersPage'
import { AdminPosPage } from './pages/AdminPosPage'
import { AdminReviewsPage } from './pages/AdminReviewsPage'
import { AdminServicesPage } from './pages/AdminServicesPage'
import { AdminSupportPage } from './pages/AdminSupportPage'
import { AdminThemePage } from './pages/AdminThemePage'
import { AdminUsersPage } from './pages/AdminUsersPage'
import { AdminVouchersPage } from './pages/AdminVouchersPage'
import { BookingDetailPage } from './pages/BookingDetailPage'
import { BookingsPage } from './pages/BookingsPage'
import { BookSpaPage } from './pages/BookSpaPage'
import { CartPage } from './pages/CartPage'
import { CatalogPage } from './pages/CatalogPage'
import { CheckoutPage } from './pages/CheckoutPage'
import { ForgotPasswordPage } from './pages/ForgotPasswordPage'
import { HomePage } from './pages/HomePage'
import { LoginPage } from './pages/LoginPage'
import { OrderDetailPage } from './pages/OrderDetailPage'
import { OrdersPage } from './pages/OrdersPage'
import { PayosReturnPage } from './pages/PayosReturnPage'
import { PetDetailPage } from './pages/PetDetailPage'
import { PetsPage } from './pages/PetsPage'
import { ProductDetailPage } from './pages/ProductDetailPage'
import { ProfilePage } from './pages/ProfilePage'
import { RegisterPage } from './pages/RegisterPage'
import { ResetPasswordPage } from './pages/ResetPasswordPage'
import { ServicesPage } from './pages/ServicesPage'
import { ShipperOrdersPage } from './pages/ShipperOrdersPage'
import { StaffBookingsPage } from './pages/StaffBookingsPage'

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
      </main>

      <AiAssistantWidget />
      <SupportWidget />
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
