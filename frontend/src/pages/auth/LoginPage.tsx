import { useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { authApi, getApiErrorMessage } from '../../lib/api'
import { getDefaultHomeForRole, resolvePostLoginRoute } from '../../lib/routeAccess'
import { useDocumentMeta } from '../../lib/seo'
import { useAuthStore } from '../../stores/authStore'

interface LocationState {
  from?: { pathname?: string }
  statusMessage?: string
}

export function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const setAuth = useAuthStore((state) => state.setAuth)
  const justLoggedInRef = useRef(false)

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  useDocumentMeta({
    title: 'Đăng nhập — Mochi Pet',
    description: 'Đăng nhập tài khoản Mochi Pet để mua sắm, quản lý thú cưng và theo dõi lịch Spa.',
    robots: 'index, follow',
    canonicalPath: '/login',
  })

  if (accessToken && user && !justLoggedInRef.current) {
    return <Navigate to={getDefaultHomeForRole(user.role)} replace />
  }

  const locationState = location.state as LocationState | null
  const fromPath = locationState?.from?.pathname
  const statusMessage = locationState?.statusMessage

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const auth = await authApi.login({ email: email.trim(), password })
      justLoggedInRef.current = true
      setAuth(auth)
      queryClient.setQueryData(['users', 'me'], auth.user)
      const target = resolvePostLoginRoute(auth.user.role, fromPath)
      navigate(target, { replace: true })
    } catch (err) {
      justLoggedInRef.current = false
      setError(getApiErrorMessage(err, 'Email hoặc mật khẩu không đúng.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-[calc(100vh-80px)] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <div className="flex h-12 w-12 shrink-0 items-center justify-center">
            <picture className="h-full w-full">
              <source srcSet="/logo-192.webp" type="image/webp" />
              <img
                src="/logo.png"
                alt="Logo Mochi Pet"
                width={48}
                height={48}
                decoding="async"
                className="h-full w-full scale-[1.35] object-contain"
              />
            </picture>
          </div>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Đăng nhập</h1>
            <p className="text-xs text-[#4A636C]">Chào mừng bạn quay lại Mochi Pet</p>
          </div>
        </div>

        {statusMessage && !error && (
          <div
            role="status"
            className="mt-5 rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] px-4 py-3 text-sm font-medium text-[#12303A]"
          >
            {statusMessage}
          </div>
        )}

        {error && (
          <div
            role="alert"
            className="mt-5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm font-medium text-[#B33A1E]"
          >
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <div>
            <label htmlFor="login-email" className="block text-sm font-semibold text-[#12303A]">
              Email
            </label>
            <input
              id="login-email"
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <div>
            <div className="flex items-center justify-between">
              <label htmlFor="login-password" className="block text-sm font-semibold text-[#12303A]">
                Mật khẩu
              </label>
              <Link
                to="/forgot-password"
                className="text-xs font-semibold text-[var(--color-primary)] hover:underline"
              >
                Quên mật khẩu?
              </Link>
            </div>
            <input
              id="login-password"
              type="password"
              required
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
          >
            {submitting ? 'Đang đăng nhập...' : 'Đăng nhập'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-[#4A636C]">
          Chưa có tài khoản?{' '}
          <Link to="/register" className="font-semibold text-[var(--color-primary)] hover:underline">
            Đăng ký ngay
          </Link>
        </p>
      </div>
    </div>
  )
}
