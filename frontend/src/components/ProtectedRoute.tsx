import type { ReactNode } from 'react'
import { Link, Navigate, Outlet, useLocation } from 'react-router-dom'
import { ShieldAlert } from 'lucide-react'
import { getDefaultHomeForRole } from '../lib/routeAccess'
import { useAuthStore } from '../stores/authStore'
import type { UserRole } from '../types/auth'

interface ProtectedRouteProps {
  allowedRoles?: UserRole[]
  children?: ReactNode
}

export function ProtectedRoute({ allowedRoles, children }: ProtectedRouteProps) {
  const location = useLocation()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const suppressRedirectFrom = useAuthStore((state) => state.suppressRedirectFrom)

  if (!accessToken || !user) {
    if (suppressRedirectFrom) {
      return <Navigate to="/login" replace />
    }
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return (
      <div className="mx-auto max-w-xl px-4 py-16 text-center">
        <div className="rounded-3xl border border-[#FF7A59]/30 bg-white p-8 shadow-sm">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-2xl bg-[#FF7A59]/15 text-[var(--color-accent)]">
            <ShieldAlert className="h-6 w-6" />
          </div>
          <h1 className="mt-4 text-2xl font-bold text-[#12303A]">Không có quyền truy cập</h1>
          <p className="mt-2 text-sm text-[#4A636C]">
            Tài khoản hiện tại ({user.role}) không được phép truy cập khu vực này.
          </p>
          <Link
            to={getDefaultHomeForRole(user.role)}
            className="btn-press mt-6 inline-flex h-11 items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
          >
            {getDefaultHomeForRole(user.role) === '/' ? 'Về trang chủ' : 'Về trang làm việc'}
          </Link>
        </div>
      </div>
    )
  }

  return children ? <>{children}</> : <Outlet />
}
