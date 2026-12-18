import { useEffect, useRef, useState, type FormEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Key, MapPin, Pencil, Plus, Trash2, User } from 'lucide-react'
import { authApi, getApiErrorMessage, userApi } from '../lib/api'
import { useAuthStore } from '../stores/authStore'
import type { AddressItem, AddressRequest } from '../types/auth'

const EMPTY_ADDRESS: AddressRequest = {
  receiverName: '',
  phone: '',
  province: '',
  district: '',
  ward: '',
  street: '',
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

  // Profile form state
  const [fullName, setFullName] = useState(profile?.fullName ?? '')
  const [phone, setPhone] = useState(profile?.phone ?? '')
  const [avatarUrl, setAvatarUrl] = useState(profile?.avatarUrl ?? '')
  const [profileMsg, setProfileMsg] = useState<string | null>(null)
  const [profileErr, setProfileErr] = useState<string | null>(null)
  const profileDirtyRef = useRef(false)
  const avatarDirtyRef = useRef(false)

  useEffect(() => {
    if (meQuery.data) {
      setUser(meQuery.data)
      if (!profileDirtyRef.current) {
        setFullName(meQuery.data.fullName)
        setPhone(meQuery.data.phone ?? '')
      }
      if (!avatarDirtyRef.current) {
        setAvatarUrl(meQuery.data.avatarUrl ?? '')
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
    mutationFn: userApi.updateAvatar,
    onSuccess: (updated) => {
      avatarDirtyRef.current = false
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
      clearAuth()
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

  const handleAvatarSubmit = (e: FormEvent) => {
    e.preventDefault()
    setProfileMsg(null)
    setProfileErr(null)
    if (!avatarUrl.trim()) {
      setProfileErr('Vui lòng nhập URL ảnh đại diện.')
      return
    }
    updateAvatarMutation.mutate({ avatarUrl: avatarUrl.trim() })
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
      isDefault: addr.isDefault,
    })
    setAddressErr(null)
    setAddressFormOpen(true)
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
              src={profile.avatarUrl}
              alt={profile.fullName}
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
      </div>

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

          <form onSubmit={handleAvatarSubmit} className="border-t border-[#12303A]/10 pt-5">
            <label htmlFor="prof-avatar" className="block text-sm font-semibold text-[#12303A]">
              URL ảnh đại diện
            </label>
            <div className="mt-1.5 flex flex-col gap-2.5 sm:flex-row">
              <input
                id="prof-avatar"
                type="url"
                maxLength={2048}
                value={avatarUrl}
                onChange={(e) => {
                  avatarDirtyRef.current = true
                  setAvatarUrl(e.target.value)
                }}
                placeholder="https://example.com/avatar.jpg"
                className="h-11 flex-1 rounded-xl border border-[#12303A]/18 px-3.5 text-sm outline-none focus:border-[var(--color-primary)]"
              />
              <button
                type="submit"
                disabled={updateAvatarMutation.isPending}
                className="btn-press inline-flex h-11 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-sm font-semibold text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-60"
              >
                {updateAvatarMutation.isPending ? 'Đang cập nhật...' : 'Cập nhật avatar'}
              </button>
            </div>
          </form>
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
