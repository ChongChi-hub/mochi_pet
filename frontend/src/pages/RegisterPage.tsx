import { useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { UserPlus } from 'lucide-react'
import { authApi, getApiErrorMessage } from '../lib/api'
import { useAuthStore } from '../stores/authStore'

export function RegisterPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const setAuth = useAuthStore((state) => state.setAuth)
  const justRegisteredRef = useRef(false)

  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  if (accessToken && user && !justRegisteredRef.current) {
    return <Navigate to="/" replace />
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)

    if (password.length < 8) {
      setError('Mật khẩu phải có ít nhất 8 ký tự.')
      return
    }
    if (password !== confirmPassword) {
      setError('Mật khẩu xác nhận không khớp.')
      return
    }

    setSubmitting(true)
    try {
      const auth = await authApi.register({
        fullName: fullName.trim(),
        email: email.trim(),
        phone: phone.trim() || undefined,
        password,
      })
      justRegisteredRef.current = true
      setAuth(auth)
      queryClient.setQueryData(['users', 'me'], auth.user)
      navigate('/profile', { replace: true })
    } catch (err) {
      justRegisteredRef.current = false
      setError(getApiErrorMessage(err, 'Không thể tạo tài khoản.'))
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-[calc(100vh-80px)] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
            <UserPlus className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Đăng ký tài khoản</h1>
            <p className="text-xs text-[#4A636C]">Dành cho khách hàng PetCare Hub</p>
          </div>
        </div>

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
            <label htmlFor="reg-fullname" className="block text-sm font-semibold text-[#12303A]">
              Họ và tên
            </label>
            <input
              id="reg-fullname"
              type="text"
              required
              maxLength={150}
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="Nguyễn Minh Anh"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <div>
            <label htmlFor="reg-email" className="block text-sm font-semibold text-[#12303A]">
              Email
            </label>
            <input
              id="reg-email"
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
            <label htmlFor="reg-phone" className="block text-sm font-semibold text-[#12303A]">
              Số điện thoại (tùy chọn)
            </label>
            <input
              id="reg-phone"
              type="tel"
              maxLength={30}
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="0901234567"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <div>
            <label htmlFor="reg-password" className="block text-sm font-semibold text-[#12303A]">
              Mật khẩu (tối thiểu 8 ký tự)
            </label>
            <input
              id="reg-password"
              type="password"
              required
              minLength={8}
              autoComplete="new-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <div>
            <label htmlFor="reg-confirm" className="block text-sm font-semibold text-[#12303A]">
              Xác nhận mật khẩu
            </label>
            <input
              id="reg-confirm"
              type="password"
              required
              minLength={8}
              autoComplete="new-password"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
          >
            {submitting ? 'Đang tạo tài khoản...' : 'Tạo tài khoản'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-[#4A636C]">
          Đã có tài khoản?{' '}
          <Link to="/login" className="font-semibold text-[var(--color-primary)] hover:underline">
            Đăng nhập
          </Link>
        </p>
      </div>
    </div>
  )
}
