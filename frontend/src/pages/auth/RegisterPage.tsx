import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router-dom'
import { useQueryClient } from '@tanstack/react-query'
import { MailCheck, UserPlus } from 'lucide-react'
import { authApi, getApiErrorMessage } from '../../lib/api'
import { useDocumentMeta } from '../../lib/seo'
import { useAuthStore } from '../../stores/authStore'

type RegisterStep = 'FORM' | 'OTP'

const OTP_PATTERN = /^\d{6}$/

export function RegisterPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const accessToken = useAuthStore((state) => state.accessToken)
  const user = useAuthStore((state) => state.user)
  const setAuth = useAuthStore((state) => state.setAuth)
  const justRegisteredRef = useRef(false)

  const [step, setStep] = useState<RegisterStep>('FORM')
  const [fullName, setFullName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')

  const [pendingEmail, setPendingEmail] = useState('')
  const [expiresInSeconds, setExpiresInSeconds] = useState(300)
  const [cooldownSeconds, setCooldownSeconds] = useState(0)
  const [otp, setOtp] = useState('')

  const [error, setError] = useState<string | null>(null)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [resending, setResending] = useState(false)

  useDocumentMeta({
    title: 'Đăng ký tài khoản — Mochi Pet',
    description: 'Tạo tài khoản khách hàng Mochi Pet để tích luỹ hạng thành viên và đặt lịch Spa.',
    robots: 'index, follow',
    canonicalPath: '/register',
  })

  const hasActiveCooldown = step === 'OTP' && cooldownSeconds > 0

  useEffect(() => {
    if (!hasActiveCooldown) {
      return
    }
    const timer = window.setInterval(() => {
      setCooldownSeconds((prev) => (prev <= 1 ? 0 : prev - 1))
    }, 1000)
    return () => window.clearInterval(timer)
  }, [hasActiveCooldown])

  if (accessToken && user && !justRegisteredRef.current) {
    return <Navigate to="/" replace />
  }

  const handleRequestOtp = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setStatusMessage(null)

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
      const normalizedEmail = email.trim()
      const res = await authApi.register({
        fullName: fullName.trim(),
        email: normalizedEmail,
        phone: phone.trim() || undefined,
        password,
      })
      setPendingEmail(res.email || normalizedEmail)
      setExpiresInSeconds(res.expiresInSeconds)
      setCooldownSeconds(Math.max(0, res.resendCooldownSeconds))
      setOtp('')
      setStep('OTP')
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không thể gửi mã OTP xác thực.'))
    } finally {
      setSubmitting(false)
    }
  }

  const handleVerifyOtp = async (e: FormEvent) => {
    e.preventDefault()
    setError(null)
    setStatusMessage(null)

    const trimmedOtp = otp.trim()
    if (!OTP_PATTERN.test(trimmedOtp)) {
      setError('Vui lòng nhập mã OTP hợp lệ gồm 6 chữ số.')
      return
    }

    setSubmitting(true)
    try {
      const auth = await authApi.verifyRegistrationOtp({
        email: pendingEmail,
        otp: trimmedOtp,
      })
      justRegisteredRef.current = true
      setAuth(auth)
      queryClient.setQueryData(['users', 'me'], auth.user)
      navigate('/profile', { replace: true })
    } catch (err) {
      justRegisteredRef.current = false
      setError(getApiErrorMessage(err, 'Không thể xác thực mã OTP.'))
    } finally {
      setSubmitting(false)
    }
  }

  const handleResendOtp = async () => {
    if (cooldownSeconds > 0 || resending || submitting) {
      return
    }
    setError(null)
    setStatusMessage(null)
    setResending(true)
    try {
      const res = await authApi.resendRegistrationOtp({ email: pendingEmail })
      setExpiresInSeconds(res.expiresInSeconds)
      setCooldownSeconds(Math.max(0, res.resendCooldownSeconds))
      setStatusMessage('Đã gửi lại mã OTP xác thực tới email của bạn.')
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không thể gửi lại mã OTP.'))
    } finally {
      setResending(false)
    }
  }

  const handleBackToForm = () => {
    setStep('FORM')
    setOtp('')
    setError(null)
    setStatusMessage(null)
    setCooldownSeconds(0)
  }

  const expiresInMinutes = Math.max(1, Math.round(expiresInSeconds / 60))

  return (
    <div className="mx-auto flex min-h-[calc(100vh-80px)] max-w-md items-center px-4 py-12">
      <div className="w-full rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[#DDF1EE] text-[#0B6B6A]">
            {step === 'FORM' ? <UserPlus className="h-5 w-5" /> : <MailCheck className="h-5 w-5" />}
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">
              {step === 'FORM' ? 'Đăng ký tài khoản' : 'Xác thực email đăng ký'}
            </h1>
            <p className="text-xs text-[#4A636C]">
              {step === 'FORM'
                ? 'Dành cho khách hàng Mochi Pet'
                : 'Hoàn tất xác thực OTP để kích hoạt tài khoản Mochi Pet'}
            </p>
          </div>
        </div>

        {statusMessage && !error && (
          <div
            role="status"
            className="mt-5 rounded-2xl border border-[#0B6B6A]/30 bg-[#DDF1EE] px-4 py-3 text-sm font-medium text-[#12303A]"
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

        {step === 'FORM' ? (
          <form onSubmit={handleRequestOtp} className="mt-6 space-y-4">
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
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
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
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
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
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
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
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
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
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
              />
            </div>

            <button
              type="submit"
              disabled={submitting}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[#0B6B6A] px-5 text-sm font-semibold text-white disabled:opacity-60"
            >
              {submitting ? 'Đang gửi mã OTP...' : 'Gửi mã OTP xác thực'}
            </button>
          </form>
        ) : (
          <div className="mt-6 space-y-5">
            <div className="rounded-2xl border border-[#0B6B6A]/25 bg-[#DDF1EE]/65 px-4 py-3 text-sm text-[#12303A]">
              Mã OTP 6 chữ số đã được gửi tới{' '}
              <span className="font-semibold">{pendingEmail}</span>. Mã có hiệu lực trong{' '}
              <span className="font-semibold">{expiresInMinutes} phút</span>.
            </div>

            <form onSubmit={handleVerifyOtp} className="space-y-4">
              <div>
                <label htmlFor="reg-otp" className="block text-sm font-semibold text-[#12303A]">
                  Mã OTP (6 chữ số)
                </label>
                <input
                  id="reg-otp"
                  type="text"
                  inputMode="numeric"
                  maxLength={6}
                  autoComplete="one-time-code"
                  required
                  value={otp}
                  onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                  placeholder="000000"
                  className="mt-1.5 h-12 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-center font-mono text-lg font-bold tracking-[0.35em] text-[#12303A] outline-none focus:border-[#0B6B6A] focus:ring-2 focus:ring-[#0B6B6A]/20"
                />
              </div>

              <button
                type="submit"
                disabled={submitting}
                className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[#0B6B6A] px-5 text-sm font-semibold text-white disabled:opacity-60"
              >
                {submitting ? 'Đang xác thực...' : 'Xác nhận & Tạo tài khoản'}
              </button>
            </form>

            <div className="flex flex-col gap-2.5 sm:flex-row sm:items-center sm:justify-between">
              <button
                type="button"
                onClick={handleResendOtp}
                disabled={cooldownSeconds > 0 || resending || submitting}
                className="inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 px-4 text-sm font-semibold text-[#0B6B6A] transition hover:bg-[#DDF1EE]/50 disabled:cursor-not-allowed disabled:opacity-55"
              >
                {resending
                  ? 'Đang gửi lại...'
                  : cooldownSeconds > 0
                    ? `Gửi lại mã OTP (${cooldownSeconds}s)`
                    : 'Gửi lại mã OTP'}
              </button>

              <button
                type="button"
                onClick={handleBackToForm}
                disabled={submitting || resending}
                className="text-sm font-semibold text-[#4A636C] hover:text-[#12303A] hover:underline disabled:opacity-55"
              >
                Đổi email / quay lại
              </button>
            </div>
          </div>
        )}

        <p className="mt-6 text-center text-sm text-[#4A636C]">
          Đã có tài khoản?{' '}
          <Link to="/login" className="font-semibold text-[#0B6B6A] hover:underline">
            Đăng nhập
          </Link>
        </p>
      </div>
    </div>
  )
}
