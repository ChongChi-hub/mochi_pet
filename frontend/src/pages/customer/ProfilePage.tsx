import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Award, Key, LocateFixed, MapPin, Pencil, Plus, Trash2, Upload, User } from 'lucide-react'
import { LazyLeafletMap as LeafletMap } from '../../components/LazyLeafletMap'
import { authApi, getApiErrorMessage, userApi } from '../../lib/api'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { uploadApi } from '../../lib/uploadApi'
import { useAuthStore } from '../../stores/authStore'
import {
  MEMBERSHIP_SOURCE_LABELS,
  MEMBERSHIP_TIER_BADGE_CLASSES,
  type AddressItem,
  type AddressRequest,
  type UpdateAvatarRequest,
} from '../../types/auth'
import { formatVnd } from '../../types/catalog'
import { formatDateTimeVi } from '../../types/commerce'

const EMPTY_ADDRESS: AddressRequest = {
  receiverName: '',
  phone: '',
  province: '',
  district: '',
  ward: '',
  street: '',
  latitude: null,
  longitude: null,
  isDefault: false,
}

export function ProfilePage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const setUser = useAuthStore((state) => state.setUser)
  const clearAuth = useAuthStore((state) => state.clearAuth)
  const storedUser = useAuthStore((state) => state.user)

  const meQuery = useQuery({
    queryKey: ['users', 'me'],
    queryFn: userApi.getMe,
  })

  const profile = meQuery.data ?? storedUser
  const isCustomer = profile?.role === 'CUSTOMER'

  const addressesQuery = useQuery({
    queryKey: ['users', 'me', 'addresses'],
    queryFn: userApi.listAddresses,
    enabled: Boolean(isCustomer),
  })

  const membershipQuery = useQuery({
    queryKey: ['users', 'me', 'membership'],
    queryFn: userApi.getMembership,
    enabled: Boolean(isCustomer),
  })

  // Profile form state
  const [fullName, setFullName] = useState(profile?.fullName ?? '')
  const [phone, setPhone] = useState(profile?.phone ?? '')
  const [avatarUploading, setAvatarUploading] = useState(false)
  const [profileMsg, setProfileMsg] = useState<string | null>(null)
  const [profileErr, setProfileErr] = useState<string | null>(null)
  const profileDirtyRef = useRef(false)

  useEffect(() => {
    if (meQuery.data) {
      setUser(meQuery.data)
      if (!profileDirtyRef.current) {
        setFullName(meQuery.data.fullName)
        setPhone(meQuery.data.phone ?? '')
      }
    }
  }, [meQuery.data, setUser])

  const updateProfileMutation = useMutation({
    mutationFn: userApi.updateMe,
    onSuccess: (updated) => {
      profileDirtyRef.current = false
      setUser(updated)
      queryClient.setQueryData(['users', 'me'], updated)
      setProfileErr(null)
      setProfileMsg('Đã cập nhật thông tin cá nhân.')
    },
    onError: (err) => {
      setProfileMsg(null)
      setProfileErr(getApiErrorMessage(err, 'Không thể cập nhật thông tin cá nhân.'))
    },
  })

  const updateAvatarMutation = useMutation({
    mutationFn: (payload: UpdateAvatarRequest) => userApi.updateAvatar(payload),
    onSuccess: (updated) => {
      setUser(updated)
      queryClient.setQueryData(['users', 'me'], updated)
      setProfileErr(null)
      setProfileMsg('Đã cập nhật ảnh đại diện.')
    },
    onError: (err) => {
      setProfileMsg(null)
      setProfileErr(getApiErrorMessage(err, 'Không thể cập nhật ảnh đại diện.'))
    },
  })

  // Change password state
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmNewPassword, setConfirmNewPassword] = useState('')
  const [pwdMsg, setPwdMsg] = useState<string | null>(null)
  const [pwdErr, setPwdErr] = useState<string | null>(null)

  const changePasswordMutation = useMutation({
    mutationFn: authApi.changePassword,
    onSuccess: () => {
      setPwdErr(null)
      setPwdMsg(null)
      setCurrentPassword('')
      setNewPassword('')
      setConfirmNewPassword('')
      clearAuth(true)
      queryClient.removeQueries({ queryKey: ['users'] })
      navigate('/login', {
        replace: true,
        state: {
          statusMessage: 'Đổi mật khẩu thành công. Vui lòng đăng nhập lại bằng mật khẩu mới.',
        },
      })
    },
    onError: (err) => {
      setPwdMsg(null)
      setPwdErr(getApiErrorMessage(err, 'Đổi mật khẩu thất bại.'))
    },
  })

  // Address CRUD state
  const [addressFormOpen, setAddressFormOpen] = useState(false)
  const [editingAddressId, setEditingAddressId] = useState<number | null>(null)
  const [addressForm, setAddressForm] = useState<AddressRequest>(EMPTY_ADDRESS)
  const [addressErr, setAddressErr] = useState<string | null>(null)

  const saveAddressMutation = useMutation({
    mutationFn: async ({ id, payload }: { id: number | null; payload: AddressRequest }) => {
      if (id !== null) {
        return userApi.updateAddress(id, payload)
      }
      return userApi.createAddress(payload)
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['users', 'me', 'addresses'] })
      setAddressFormOpen(false)
      setEditingAddressId(null)
      setAddressForm(EMPTY_ADDRESS)
      setAddressErr(null)
    },
    onError: (err) => {
      setAddressErr(getApiErrorMessage(err, 'Không thể lưu địa chỉ.'))
    },
  })

  const deleteAddressMutation = useMutation({
    mutationFn: userApi.deleteAddress,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['users', 'me', 'addresses'] })
      setAddressErr(null)
    },
    onError: (err) => {
      setAddressErr(getApiErrorMessage(err, 'Không thể xóa địa chỉ.'))
    },
  })

  const handleProfileSubmit = (e: FormEvent) => {
    e.preventDefault()
    setProfileMsg(null)
    setProfileErr(null)
    updateProfileMutation.mutate({
      fullName: fullName.trim(),
      phone: phone.trim() || undefined,
    })
  }

  const handleAvatarFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) {
      return
    }
    setProfileMsg(null)
    setProfileErr(null)
    setAvatarUploading(true)
    try {
      const secureUrl = await uploadApi.uploadImage(file, 'profiles')
      await updateAvatarMutation.mutateAsync({ avatarUrl: secureUrl })
    } catch (err) {
      setProfileErr(getApiErrorMessage(err, 'Không thể tải ảnh đại diện lên.'))
    } finally {
      setAvatarUploading(false)
    }
  }

  const handlePasswordSubmit = (e: FormEvent) => {
    e.preventDefault()
    setPwdMsg(null)
    setPwdErr(null)
    if (newPassword.length < 8) {
      setPwdErr('Mật khẩu mới phải có ít nhất 8 ký tự.')
      return
    }
    if (newPassword !== confirmNewPassword) {
      setPwdErr('Mật khẩu xác nhận không khớp.')
      return
    }
    changePasswordMutation.mutate({ currentPassword, newPassword })
  }

  const startCreateAddress = () => {
    setEditingAddressId(null)
    setAddressForm({
      ...EMPTY_ADDRESS,
      receiverName: profile?.fullName ?? '',
      phone: profile?.phone ?? '',
    })
    setAddressErr(null)
    setAddressFormOpen(true)
  }

  const startEditAddress = (addr: AddressItem) => {
    setEditingAddressId(addr.id)
    setAddressForm({
      receiverName: addr.receiverName,
      phone: addr.phone,
      province: addr.province,
      district: addr.district,
      ward: addr.ward,
      street: addr.street,
      latitude: addr.latitude ?? null,
      longitude: addr.longitude ?? null,
      isDefault: addr.isDefault,
    })
    setAddressErr(null)
    setAddressFormOpen(true)
  }

  const handleUseCurrentGps = () => {
    if (typeof navigator === 'undefined' || !navigator.geolocation) {
      setAddressErr('Trình duyệt không hỗ trợ định vị GPS.')
      return
    }
    setAddressErr(null)
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setAddressForm((prev) => ({
          ...prev,
          latitude: Number(pos.coords.latitude.toFixed(6)),
          longitude: Number(pos.coords.longitude.toFixed(6)),
        }))
      },
      () => {
        setAddressErr('Không thể lấy vị trí hiện tại. Vui lòng chọn trực tiếp trên bản đồ.')
      },
      { enableHighAccuracy: true, timeout: 10000 },
    )
  }

  const handleAddressSubmit = (e: FormEvent) => {
    e.preventDefault()
    saveAddressMutation.mutate({ id: editingAddressId, payload: addressForm })
  }

  if (meQuery.isLoading && !profile) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 text-sm text-[#4A636C]">
        Đang tải hồ sơ tài khoản...
      </div>
    )
  }

  return (
    <div className="mx-auto max-w-5xl space-y-8 px-4 py-10 sm:px-6 lg:px-8">
      {meQuery.isError && (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm font-medium text-[#B33A1E]"
        >
          {getApiErrorMessage(meQuery.error, 'Không thể tải thông tin hồ sơ từ máy chủ.')}
        </div>
      )}

      <div className="flex flex-wrap items-center justify-between gap-4 rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface)] p-6">
        <div className="flex items-center gap-4">
          {profile?.avatarUrl ? (
            <img
              src={optimizeCloudinaryImageUrl(profile.avatarUrl, 200) ?? profile.avatarUrl}
              alt={profile.fullName}
              width={64}
              height={64}
              decoding="async"
              className="h-16 w-16 rounded-2xl object-cover ring-2 ring-white"
            />
          ) : (
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
              <User className="h-7 w-7" />
            </div>
          )}
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-2xl font-bold text-[#12303A]">{profile?.fullName}</h1>
              <span className="rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-xs font-bold text-[#12303A]">
                {profile?.role}
              </span>
              <span className="rounded-full bg-white px-2.5 py-0.5 text-xs font-semibold text-[var(--color-primary)]">
                {profile?.status}
              </span>
            </div>
            <p className="mt-1 text-sm text-[#4A636C]">{profile?.email}</p>
          </div>
        </div>
        {isCustomer && membershipQuery.data && (
          <div className="flex flex-col items-start gap-1 sm:items-end">
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-bold ${
                MEMBERSHIP_TIER_BADGE_CLASSES[membershipQuery.data.currentTier]
              }`}
            >
              <Award className="h-3.5 w-3.5" />
              <span>Hạng {membershipQuery.data.currentTierLabel}</span>
            </span>
            <span className="text-xs font-semibold text-[#0B6B6A]">
              {membershipQuery.data.discountPercent > 0
                ? `Giảm ${membershipQuery.data.discountPercent}% mọi đơn & Spa (cộng dồn Voucher)`
                : 'Tích lũy 2.000.000 đ để đạt hạng Bạc (-2%)'}
            </span>
          </div>
        )}
      </div>

      {/* Customer Loyalty Membership Card */}
      {isCustomer && membershipQuery.isLoading && !membershipQuery.data && (
        <section
          aria-label="Hạng thành viên Mochi Pet"
          className="flex min-h-[268px] items-center justify-center rounded-3xl border border-[#12303A]/10 bg-white p-6 text-sm text-[#4A636C] shadow-xs"
        >
          Đang tải thông tin hạng thành viên...
        </section>
      )}
      {isCustomer && membershipQuery.data && (() => {
        const mem = membershipQuery.data
        const progressPercent =
          mem.nextTierMinSpend && mem.nextTierMinSpend > 0
            ? Math.min(100, Math.round((mem.totalSpent / mem.nextTierMinSpend) * 100))
            : 100
        return (
          <section
            aria-label="Hạng thành viên Mochi Pet"
            className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5"
          >
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#12303A]/10 pb-4">
              <div className="flex items-center gap-2.5">
                <Award className="h-5 w-5 text-[var(--color-primary)]" />
                <div>
                  <h2 className="text-lg font-bold text-[#12303A]">
                    Thành viên thân thiết (Tích lũy trọn đời)
                  </h2>
                  <p className="text-xs text-[#4A636C]">
                    Cộng dồn từ đơn hàng Online, mua tại quầy (POS) và dịch vụ Spa · Chỉ lên hạng, không tụt hạng
                  </p>
                </div>
              </div>
              <div className="text-right">
                <p className="text-xs text-[#4A636C]">Tổng chi tiêu tích lũy</p>
                <p className="text-xl font-bold text-[var(--color-primary)]">
                  {formatVnd(mem.totalSpent)}
                </p>
              </div>
            </div>

            {/* Progress to next tier */}
            <div className="space-y-2">
              <div className="flex flex-wrap items-center justify-between gap-2 text-xs font-semibold">
                <span className="text-[#12303A]">
                  Hạng hiện tại: <strong>{mem.currentTierLabel}</strong> (Giảm {mem.discountPercent}%)
                </span>
                {mem.nextTierLabel && mem.nextTierMinSpend != null ? (
                  <span className="text-[#0B6B6A]">
                    Còn thiếu <strong>{formatVnd(mem.remainingToNextTier)}</strong> để lên hạng{' '}
                    <strong>{mem.nextTierLabel}</strong>
                  </span>
                ) : (
                  <span className="text-[#5B21B6]">Bạn đã đạt hạng cao nhất Kim cương!</span>
                )}
              </div>
              <div className="h-3 w-full overflow-hidden rounded-full bg-[#EEF4F4]">
                <div
                  className="h-full rounded-full bg-[var(--color-primary)] transition-all"
                  style={{ width: `${progressPercent}%` }}
                />
              </div>
            </div>

            {/* 5-Tier Ladder */}
            <div className="grid gap-2.5 sm:grid-cols-5">
              {mem.allTiers.map((tierDef) => {
                const isCurrent = tierDef.tier === mem.currentTier
                const isUnlocked = mem.totalSpent >= tierDef.minSpendVnd
                return (
                  <div
                    key={tierDef.tier}
                    className={`rounded-2xl border p-3 text-xs transition-colors ${
                      isCurrent
                        ? 'border-[var(--color-primary)] bg-[var(--color-surface)] ring-1 ring-[var(--color-primary)]'
                        : isUnlocked
                          ? 'border-[#0B6B6A]/25 bg-[#FAFCFC]'
                          : 'border-[#12303A]/12 bg-[#FAFCFC]'
                    }`}
                  >
                    <div className="flex items-center justify-between gap-1">
                      <span className="font-bold text-[#12303A]">{tierDef.label}</span>
                      {isCurrent && (
                        <span className="rounded-full bg-[var(--color-primary)] px-1.5 py-0.5 text-[10px] font-bold text-white">
                          Hiện tại
                        </span>
                      )}
                    </div>
                    <p className="mt-1 font-bold text-[#0B6B6A]">
                      Giảm {tierDef.discountPercent}%
                    </p>
                    <p className="mt-0.5 text-[11px] text-[#4A636C]">
                      Từ {formatVnd(tierDef.minSpendVnd)}
                    </p>
                  </div>
                )
              })}
            </div>

            {/* Recent Spend History */}
            {mem.recentTransactions.length > 0 && (
              <div className="space-y-2 border-t border-[#12303A]/10 pt-4">
                <h3 className="text-xs font-bold uppercase text-[#12303A]">
                  Lịch sử tích lũy gần đây
                </h3>
                <div className="divide-y divide-[#12303A]/10 text-xs">
                  {mem.recentTransactions.map((tx) => (
                    <div
                      key={tx.id}
                      className="flex flex-wrap items-center justify-between gap-2 py-2"
                    >
                      <div>
                        <span className="font-bold text-[#12303A]">
                          {MEMBERSHIP_SOURCE_LABELS[tx.sourceType]}
                        </span>{' '}
                        · <span className="font-mono text-[#4A636C]">#{tx.sourceCode}</span>
                        <span className="ml-2 text-[#4A636C]">
                          {formatDateTimeVi(tx.createdAt)}
                        </span>
                      </div>
                      <span className="font-bold text-[#047857]">+{formatVnd(tx.amount)}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}
          </section>
        )
      })()}

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Profile & Avatar */}
        <section className="space-y-6 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs lg:col-span-7">
          <div className="flex items-center gap-2.5 border-b border-[#12303A]/10 pb-4">
            <User className="h-5 w-5 text-[var(--color-primary)]" />
            <h2 className="text-lg font-bold text-[#12303A]">Thông tin cá nhân</h2>
          </div>

          {profileErr && (
            <div className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm text-[#B33A1E]">
              {profileErr}
            </div>
          )}
          {profileMsg && (
            <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] px-4 py-3 text-sm font-medium text-[#12303A]">
              {profileMsg}
            </div>
          )}

          <form onSubmit={handleProfileSubmit} className="space-y-4">
            <div>
              <label htmlFor="prof-fullname" className="block text-sm font-semibold text-[#12303A]">
                Họ và tên
              </label>
              <input
                id="prof-fullname"
                type="text"
                required
                maxLength={150}
                value={fullName}
                onChange={(e) => {
                  profileDirtyRef.current = true
                  setFullName(e.target.value)
                }}
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label htmlFor="prof-phone" className="block text-sm font-semibold text-[#12303A]">
                Số điện thoại
              </label>
              <input
                id="prof-phone"
                type="tel"
                maxLength={30}
                value={phone}
                onChange={(e) => {
                  profileDirtyRef.current = true
                  setPhone(e.target.value)
                }}
                placeholder="0901234567"
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <button
              type="submit"
              disabled={updateProfileMutation.isPending}
              className="btn-press inline-flex h-11 items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
            >
              {updateProfileMutation.isPending ? 'Đang lưu...' : 'Lưu thông tin'}
            </button>
          </form>

          <div className="space-y-2 border-t border-[#12303A]/10 pt-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <p className="text-sm font-semibold text-[#12303A]">Ảnh đại diện</p>
                <p className="text-xs text-[#4A636C]">
                  Hỗ trợ ảnh JPEG/PNG/WebP tối đa 5MB từ thiết bị của bạn.
                </p>
              </div>
              <div>
                <label
                  htmlFor="prof-avatar-file"
                  className="btn-press inline-flex h-10 cursor-pointer items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                >
                  <Upload className="h-3.5 w-3.5" />
                  <span>{avatarUploading ? 'Đang tải ảnh...' : 'Tải ảnh từ thiết bị'}</span>
                </label>
                <input
                  id="prof-avatar-file"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  disabled={avatarUploading || updateAvatarMutation.isPending}
                  onChange={handleAvatarFileChange}
                  className="sr-only"
                />
              </div>
            </div>
          </div>
        </section>

        {/* Change Password */}
        <section className="space-y-5 rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs lg:col-span-5">
          <div className="flex items-center gap-2.5 border-b border-[#12303A]/10 pb-4">
            <Key className="h-5 w-5 text-[var(--color-accent)]" />
            <h2 className="text-lg font-bold text-[#12303A]">Đổi mật khẩu</h2>
          </div>

          {pwdErr && (
            <div className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm text-[#B33A1E]">
              {pwdErr}
            </div>
          )}
          {pwdMsg && (
            <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] px-4 py-3 text-sm font-medium text-[#12303A]">
              {pwdMsg}
            </div>
          )}

          <form onSubmit={handlePasswordSubmit} className="space-y-4">
            <div>
              <label htmlFor="pwd-current" className="block text-sm font-semibold text-[#12303A]">
                Mật khẩu hiện tại
              </label>
              <input
                id="pwd-current"
                type="password"
                required
                maxLength={100}
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label htmlFor="pwd-new" className="block text-sm font-semibold text-[#12303A]">
                Mật khẩu mới
              </label>
              <input
                id="pwd-new"
                type="password"
                required
                minLength={8}
                maxLength={100}
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label htmlFor="pwd-confirm" className="block text-sm font-semibold text-[#12303A]">
                Xác nhận mật khẩu mới
              </label>
              <input
                id="pwd-confirm"
                type="password"
                required
                minLength={8}
                maxLength={100}
                value={confirmNewPassword}
                onChange={(e) => setConfirmNewPassword(e.target.value)}
                className="mt-1.5 h-11 w-full rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <button
              type="submit"
              disabled={changePasswordMutation.isPending}
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[#12303A] px-5 text-sm font-semibold text-white disabled:opacity-60"
            >
              {changePasswordMutation.isPending ? 'Đang đổi mật khẩu...' : 'Cập nhật mật khẩu'}
            </button>
          </form>
        </section>
      </div>

      {/* Customer Address Book */}
      {isCustomer && (
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[#12303A]/10 pb-4">
            <div className="flex items-center gap-2.5">
              <MapPin className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">Sổ địa chỉ giao hàng</h2>
            </div>
            <button
              type="button"
              onClick={startCreateAddress}
              className="btn-press inline-flex h-10 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
            >
              <Plus className="h-4 w-4" />
              <span>Thêm địa chỉ</span>
            </button>
          </div>

          {addressErr && (
            <div className="mt-4 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm text-[#B33A1E]">
              {addressErr}
            </div>
          )}

          {addressFormOpen && (
            <form
              onSubmit={handleAddressSubmit}
              className="mt-5 grid gap-4 rounded-2xl border border-[#12303A]/12 bg-[#F7FAFA] p-5 sm:grid-cols-2"
            >
              <div className="sm:col-span-2">
                <h3 className="text-sm font-bold text-[#12303A]">
                  {editingAddressId !== null ? 'Chỉnh sửa địa chỉ' : 'Thêm địa chỉ mới'}
                </h3>
              </div>

              <div>
                <label htmlFor="addr-receiver" className="block text-xs font-semibold text-[#12303A]">
                  Người nhận
                </label>
                <input
                  id="addr-receiver"
                  type="text"
                  required
                  maxLength={150}
                  value={addressForm.receiverName}
                  onChange={(e) => setAddressForm({ ...addressForm, receiverName: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div>
                <label htmlFor="addr-phone" className="block text-xs font-semibold text-[#12303A]">
                  Số điện thoại
                </label>
                <input
                  id="addr-phone"
                  type="tel"
                  required
                  maxLength={30}
                  value={addressForm.phone}
                  onChange={(e) => setAddressForm({ ...addressForm, phone: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div>
                <label htmlFor="addr-province" className="block text-xs font-semibold text-[#12303A]">
                  Tỉnh / Thành phố
                </label>
                <input
                  id="addr-province"
                  type="text"
                  required
                  maxLength={100}
                  value={addressForm.province}
                  onChange={(e) => setAddressForm({ ...addressForm, province: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div>
                <label htmlFor="addr-district" className="block text-xs font-semibold text-[#12303A]">
                  Quận / Huyện
                </label>
                <input
                  id="addr-district"
                  type="text"
                  required
                  maxLength={100}
                  value={addressForm.district}
                  onChange={(e) => setAddressForm({ ...addressForm, district: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div>
                <label htmlFor="addr-ward" className="block text-xs font-semibold text-[#12303A]">
                  Phường / Xã
                </label>
                <input
                  id="addr-ward"
                  type="text"
                  required
                  maxLength={100}
                  value={addressForm.ward}
                  onChange={(e) => setAddressForm({ ...addressForm, ward: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div>
                <label htmlFor="addr-street" className="block text-xs font-semibold text-[#12303A]">
                  Số nhà, tên đường
                </label>
                <input
                  id="addr-street"
                  type="text"
                  required
                  maxLength={255}
                  value={addressForm.street}
                  onChange={(e) => setAddressForm({ ...addressForm, street: e.target.value })}
                  className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                />
              </div>

              <div className="space-y-2.5 sm:col-span-2">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="text-xs font-semibold text-[#12303A]">
                    Ghim vị trí trên bản đồ (tùy chọn để tính phí giao hàng theo km)
                  </span>
                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={handleUseCurrentGps}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-[var(--color-primary)]/30 bg-white px-2.5 text-xs font-semibold text-[var(--color-primary)] hover:bg-[var(--color-surface)]"
                    >
                      <LocateFixed className="h-3.5 w-3.5" />
                      <span>Vị trí hiện tại (GPS)</span>
                    </button>
                    {addressForm.latitude != null && addressForm.longitude != null && (
                      <button
                        type="button"
                        onClick={() =>
                          setAddressForm((prev) => ({
                            ...prev,
                            latitude: null,
                            longitude: null,
                          }))
                        }
                        className="inline-flex h-8 items-center rounded-lg border border-[#12303A]/15 bg-white px-2.5 text-xs font-semibold text-[#4A636C] hover:text-[#12303A]"
                      >
                        Xóa ghim
                      </button>
                    )}
                  </div>
                </div>

                <LeafletMap
                  testId="profile-address-map"
                  interactivePick
                  showAddressSearch
                  heightClassName="h-56"
                  center={
                    addressForm.latitude != null && addressForm.longitude != null
                      ? [addressForm.latitude, addressForm.longitude]
                      : undefined
                  }
                  zoom={
                    addressForm.latitude != null && addressForm.longitude != null
                      ? 16
                      : undefined
                  }
                  markers={
                    addressForm.latitude != null && addressForm.longitude != null
                      ? [
                          {
                            id: 'address-pin',
                            lat: addressForm.latitude,
                            lng: addressForm.longitude,
                            label: 'Vị trí nhận hàng',
                            kind: 'customer',
                          },
                        ]
                      : []
                  }
                  onPickLocation={(lat, lng, resolvedAddress, details) => {
                    setAddressForm((prev) => ({
                      ...prev,
                      latitude: Number(lat.toFixed(6)),
                      longitude: Number(lng.toFixed(6)),
                      street:
                        prev.street.trim() ||
                        details?.street?.trim() ||
                        (resolvedAddress ? resolvedAddress.split(',')[0].trim() : ''),
                      ward: prev.ward.trim() || details?.ward?.trim() || '',
                      district: prev.district.trim() || details?.district?.trim() || '',
                      province: prev.province.trim() || details?.city?.trim() || '',
                    }))
                  }}
                />

                {addressForm.latitude != null && addressForm.longitude != null && (
                  <p className="text-xs font-medium text-[#0B6B6A]">
                    Đã ghim tọa độ: {addressForm.latitude.toFixed(5)},{' '}
                    {addressForm.longitude.toFixed(5)}
                  </p>
                )}
              </div>

              <div className="flex items-center gap-2 sm:col-span-2">
                <input
                  id="addr-default"
                  type="checkbox"
                  checked={addressForm.isDefault}
                  onChange={(e) => setAddressForm({ ...addressForm, isDefault: e.target.checked })}
                  className="h-4 w-4 accent-[var(--color-primary)]"
                />
                <label htmlFor="addr-default" className="text-sm font-medium text-[#12303A]">
                  Đặt làm địa chỉ mặc định
                </label>
              </div>

              <div className="flex gap-2 sm:col-span-2">
                <button
                  type="submit"
                  disabled={saveAddressMutation.isPending}
                  className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                >
                  {saveAddressMutation.isPending ? 'Đang lưu...' : 'Lưu địa chỉ'}
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setAddressFormOpen(false)
                    setEditingAddressId(null)
                  }}
                  className="inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A]"
                >
                  Hủy
                </button>
              </div>
            </form>
          )}

          {addressesQuery.isLoading ? (
            <p className="mt-5 text-sm text-[#4A636C]">Đang tải danh sách địa chỉ...</p>
          ) : addressesQuery.data && addressesQuery.data.length > 0 ? (
            <div className="mt-5 grid gap-4 sm:grid-cols-2">
              {addressesQuery.data.map((addr) => (
                <div
                  key={addr.id}
                  className="flex flex-col justify-between rounded-2xl border border-[#12303A]/12 p-4"
                >
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <p className="text-sm font-bold text-[#12303A]">
                        {addr.receiverName} · {addr.phone}
                      </p>
                      {addr.isDefault && (
                        <span className="rounded-full bg-[var(--color-badge)] px-2.5 py-0.5 text-[11px] font-bold text-[#12303A]">
                          Mặc định
                        </span>
                      )}
                    </div>
                    <p className="mt-2 text-sm text-[#4A636C]">
                      {addr.street}, {addr.ward}, {addr.district}, {addr.province}
                    </p>
                    {addr.latitude != null && addr.longitude != null && (
                      <p className="mt-1.5 inline-flex items-center gap-1 rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[11px] font-semibold text-[#0B6B6A]">
                        <MapPin className="h-3 w-3" />
                        <span>Đã ghim vị trí bản đồ</span>
                      </p>
                    )}
                  </div>

                  <div className="mt-4 flex items-center gap-2 border-t border-[#12303A]/8 pt-3">
                    <button
                      type="button"
                      onClick={() => startEditAddress(addr)}
                      className="inline-flex h-9 items-center gap-1 rounded-lg border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                    >
                      <Pencil className="h-3.5 w-3.5" />
                      <span>Sửa</span>
                    </button>
                    <button
                      type="button"
                      disabled={deleteAddressMutation.isPending}
                      onClick={() => deleteAddressMutation.mutate(addr.id)}
                      className="inline-flex h-9 items-center gap-1 rounded-lg border border-[#FF7A59]/30 px-3 text-xs font-semibold text-[#B33A1E] hover:bg-[#FFF3F0]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                      <span>Xóa</span>
                    </button>
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <p className="mt-5 text-sm text-[#4A636C]">
              Bạn chưa lưu địa chỉ giao hàng nào. Nhấn &ldquo;Thêm địa chỉ&rdquo; để tạo mới.
            </p>
          )}
        </section>
      )}
    </div>
  )
}
