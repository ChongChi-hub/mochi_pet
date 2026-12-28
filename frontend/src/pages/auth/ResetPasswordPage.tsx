import { useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { ShieldCheck } from 'lucide-react'
import { authApi, getApiErrorMessage } from '../../lib/api'
import { useDocumentMeta } from '../../lib/seo'

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const [token, setToken] = useState(searchParams.get('token') ?? '')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [done, setDone] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  useDocumentMeta({
    title: 'Đặt lại mật khẩu — Mochi Pet',
    description: 'Nhập mã khôi phục để đặt mật khẩu mới cho tài khoản Mochi Pet.',
    robots: 'index, follow',
    canonicalPath: '/reset-password',
  })

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)

    if (!token.trim()) {
      setError('Vui lòng nhập mã đặt lại mật khẩu.')
      return
    }
    if (newPassword.length < 8) {
      setError('Mật khẩu mới phải có ít nhất 8 ký tự.')
      return
    }
    if (newPassword !== confirmPassword) {
      setError('Mật khẩu xác nhận không khớp.')
      return
    }

    setLoading(true)
    try {
      await authApi.resetPassword({ token: token.trim(), newPassword })
      setDone(true)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Mã đặt lại không hợp lệ hoặc đã hết hạn.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-[calc(100vh-80px)] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
            <ShieldCheck className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Đặt lại mật khẩu</h1>
            <p className="text-xs text-[#4A636C]">Nhập mã khôi phục từ email của bạn</p>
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

        {done ? (
          <div className="mt-6 space-y-4">
            <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]">
              Đặt lại mật khẩu thành công! Bạn có thể đăng nhập bằng mật khẩu mới.
            </div>
            <Link
              to="/login"
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
            >
              Đi tới đăng nhập
            </Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label htmlFor="reset-token" className="block text-sm font-semibold text-[#12303A]">
                Mã đặt lại (Token)
              </label>
              <input
                id="reset-token"
                type="text"
                required
                value={token}
                onChange={(e) => setToken(e.target.value)}
                placeholder="Dán token từ email"
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 font-mono text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
              />
            </div>

            <div>
              <label htmlFor="reset-password" className="block text-sm font-semibold text-[#12303A]">
                Mật khẩu mới
              </label>
              <input
                id="reset-password"
                type="password"
                required
                minLength={8}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="Tối thiểu 8 ký tự"
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
              />
            </div>

            <div>
              <label htmlFor="reset-confirm" className="block text-sm font-semibold text-[#12303A]">
                Xác nhận mật khẩu mới
              </label>
              <input
                id="reset-confirm"
                type="password"
                required
                minLength={8}
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                placeholder="••••••••"
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
            >
              {loading ? 'Đang cập nhật...' : 'Cập nhật mật khẩu'}
            </button>
          </form>
        )}

        <p className="mt-6 text-center text-sm text-[#4A636C]">
          <Link to="/login" className="font-semibold text-[var(--color-primary)] hover:underline">
            Quay lại đăng nhập
          </Link>
        </p>
      </div>
    </div>
  )
}
