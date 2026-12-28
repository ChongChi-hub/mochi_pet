import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { KeyRound } from 'lucide-react'
import { authApi, getApiErrorMessage } from '../../lib/api'
import { useDocumentMeta } from '../../lib/seo'

export function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [submitted, setSubmitted] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  useDocumentMeta({
    title: 'Quên mật khẩu — Mochi Pet',
    description: 'Khôi phục mật khẩu tài khoản Mochi Pet qua email.',
    robots: 'index, follow',
    canonicalPath: '/forgot-password',
  })

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setLoading(true)
    try {
      await authApi.forgotPassword({ email: email.trim() })
      setSubmitted(true)
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không thể gửi yêu cầu khôi phục mật khẩu.'))
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="mx-auto flex min-h-[calc(100vh-80px)] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
            <KeyRound className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Quên mật khẩu</h1>
            <p className="text-xs text-[#4A636C]">Nhận mã đặt lại mật khẩu qua email</p>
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

        {submitted ? (
          <div className="mt-6 space-y-4">
            <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] p-4 text-sm text-[#12303A]">
              Nếu email tồn tại trong hệ thống, liên kết và mã đặt lại mật khẩu đã được gửi tới hộp thư của bạn.
            </div>
            <Link
              to="/reset-password"
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white"
            >
              Nhập mã đặt lại mật khẩu
            </Link>
          </div>
        ) : (
          <form onSubmit={handleSubmit} className="mt-6 space-y-4">
            <div>
              <label htmlFor="forgot-email" className="block text-sm font-semibold text-[#12303A]">
                Email đã đăng ký
              </label>
              <input
                id="forgot-email"
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="you@example.com"
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)] focus:ring-2 focus:ring-[var(--color-primary)]/20"
              />
            </div>

            <button
              type="submit"
              disabled={loading}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
            >
              {loading ? 'Đang gửi...' : 'Gửi hướng dẫn đặt lại'}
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
