import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Lock, Shield, Unlock, UserPlus } from 'lucide-react'
import { adminApi, getApiErrorMessage } from '../../lib/api'
import { useAuthStore } from '../../stores/authStore'
import type { UserRole, UserStatus } from '../../types/auth'

const ROLES: UserRole[] = ['ADMIN', 'SALES', 'GROOMER', 'SHIPPER', 'CUSTOMER']

export function AdminUsersPage() {
  const queryClient = useQueryClient()
  const currentUser = useAuthStore((state) => state.user)

  const [page, setPage] = useState(0)
  const [roleFilter, setRoleFilter] = useState<UserRole | ''>('')
  const [statusFilter, setStatusFilter] = useState<UserStatus | ''>('')
  const [actionErr, setActionErr] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)

  // Create staff/user form state
  const [createOpen, setCreateOpen] = useState(false)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fullName, setFullName] = useState('')
  const [phone, setPhone] = useState('')
  const [newRole, setNewRole] = useState<UserRole>('SALES')

  const usersQuery = useQuery({
    queryKey: ['admin', 'users', { page, role: roleFilter, status: statusFilter }],
    queryFn: () =>
      adminApi.listUsers({
        page,
        size: 20,
        role: roleFilter,
        status: statusFilter,
      }),
  })

  const createMutation = useMutation({
    mutationFn: adminApi.createUser,
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] })
      setActionErr(null)
      setActionMsg(`Đã tạo tài khoản ${created.email} (${created.role}).`)
      setCreateOpen(false)
      setEmail('')
      setPassword('')
      setFullName('')
      setPhone('')
      setNewRole('SALES')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể tạo tài khoản.'))
    },
  })

  const roleMutation = useMutation({
    mutationFn: ({ id, role }: { id: number; role: UserRole }) =>
      adminApi.updateUserRole(id, role),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] })
      setActionErr(null)
      setActionMsg(`Đã đổi vai trò ${updated.email} thành ${updated.role}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật vai trò.'))
    },
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: number; status: UserStatus }) =>
      adminApi.updateUserStatus(id, status),
    onSuccess: (updated) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'users'] })
      setActionErr(null)
      setActionMsg(
        `Tài khoản ${updated.email} đã chuyển sang trạng thái ${updated.status}.`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật trạng thái tài khoản.'))
    },
  })

  const handleCreateSubmit = (e: FormEvent) => {
    e.preventDefault()
    setActionErr(null)
    setActionMsg(null)
    createMutation.mutate({
      email: email.trim(),
      password,
      fullName: fullName.trim(),
      phone: phone.trim() || undefined,
      role: newRole,
    })
  }

  const users = usersQuery.data?.items ?? []
  const meta = usersQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Shield className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Quản trị người dùng</h1>
            <p className="text-sm text-[#4A636C]">
              Quản lý tài khoản nhân viên (SALES / GROOMER / SHIPPER) và khách hàng trên hệ thống
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={() => setCreateOpen((prev) => !prev)}
          className="btn-press inline-flex h-11 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-sm font-semibold text-white"
        >
          <UserPlus className="h-4 w-4" />
          <span>{createOpen ? 'Đóng biểu mẫu' : 'Tạo nhân viên / người dùng'}</span>
        </button>
      </div>

      {actionErr && (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF3F0] px-4 py-3 text-sm font-medium text-[#B33A1E]"
        >
          {actionErr}
        </div>
      )}
      {actionMsg && (
        <div className="rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] px-4 py-3 text-sm font-medium text-[#12303A]">
          {actionMsg}
        </div>
      )}

      {createOpen && (
        <form
          onSubmit={handleCreateSubmit}
          className="grid gap-4 rounded-3xl border border-[#12303A]/12 bg-white p-6 shadow-xs sm:grid-cols-2 lg:grid-cols-5"
        >
          <div>
            <label className="block text-xs font-semibold text-[#12303A]">Họ và tên</label>
            <input
              type="text"
              required
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              placeholder="Nhân viên Spa"
              className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#12303A]">Email</label>
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="staff@petcare.local"
              className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#12303A]">Mật khẩu (tối thiểu 8 ký tự)</label>
            <input
              type="password"
              required
              minLength={8}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#12303A]">Số điện thoại</label>
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              placeholder="0901234567"
              className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#12303A]">Vai trò</label>
            <select
              value={newRole}
              onChange={(e) => setNewRole(e.target.value as UserRole)}
              className="mt-1 h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
            >
              {ROLES.map((r) => (
                <option key={r} value={r}>
                  {r}
                </option>
              ))}
            </select>
          </div>

          <div className="flex items-center gap-2 sm:col-span-2 lg:col-span-5">
            <button
              type="submit"
              disabled={createMutation.isPending}
              className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-accent)] px-5 text-xs font-semibold text-white disabled:opacity-60"
            >
              {createMutation.isPending ? 'Đang tạo...' : 'Xác nhận tạo tài khoản'}
            </button>
          </div>
        </form>
      )}

      {/* Filters */}
      <div className="flex flex-wrap items-center gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="flex items-center gap-2">
          <label htmlFor="filter-role" className="text-xs font-semibold text-[#4A636C]">
            Vai trò:
          </label>
          <select
            id="filter-role"
            value={roleFilter}
            onChange={(e) => {
              setRoleFilter(e.target.value as UserRole | '')
              setPage(0)
            }}
            className="h-9 rounded-lg border border-[#12303A]/18 bg-white px-2.5 text-xs font-semibold text-[#12303A]"
          >
            <option value="">Tất cả</option>
            {ROLES.map((r) => (
              <option key={r} value={r}>
                {r}
              </option>
            ))}
          </select>
        </div>

        <div className="flex items-center gap-2">
          <label htmlFor="filter-status" className="text-xs font-semibold text-[#4A636C]">
            Trạng thái:
          </label>
          <select
            id="filter-status"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as UserStatus | '')
              setPage(0)
            }}
            className="h-9 rounded-lg border border-[#12303A]/18 bg-white px-2.5 text-xs font-semibold text-[#12303A]"
          >
            <option value="">Tất cả</option>
            <option value="ACTIVE">ACTIVE</option>
            <option value="LOCKED">LOCKED</option>
          </select>
        </div>

        {meta && (
          <span className="ml-auto text-xs font-medium text-[#4A636C]">
            Tổng cộng: <strong className="text-[#12303A]">{meta.total}</strong> tài khoản
          </span>
        )}
      </div>

      {/* Users Table */}
      <div className="overflow-x-auto rounded-3xl border border-[#12303A]/10 bg-white shadow-xs">
        <table className="min-w-full divide-y divide-[#12303A]/10 text-left text-sm">
          <caption className="sr-only">Danh sách người dùng hệ thống</caption>
          <thead className="bg-[#F4FAF9] text-xs font-bold uppercase tracking-wider text-[#4A636C]">
            <tr>
              <th scope="col" className="px-4 py-3.5">ID</th>
              <th scope="col" className="px-4 py-3.5">Người dùng</th>
              <th scope="col" className="px-4 py-3.5">SĐT</th>
              <th scope="col" className="px-4 py-3.5">Vai trò</th>
              <th scope="col" className="px-4 py-3.5">Trạng thái</th>
              <th scope="col" className="px-4 py-3.5 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-[#12303A]/8">
            {usersQuery.isLoading ? (
              <tr>
                <td colSpan={6} className="px-4 py-8 text-center text-sm text-[#4A636C]">
                  Đang tải danh sách người dùng...
                </td>
              </tr>
            ) : usersQuery.isError ? (
              <tr>
                <td colSpan={6} className="px-4 py-8 text-center text-sm text-[#B33A1E]">
                  {getApiErrorMessage(usersQuery.error, 'Không thể tải danh sách người dùng.')}
                </td>
              </tr>
            ) : users.length === 0 ? (
              <tr>
                <td colSpan={6} className="px-4 py-8 text-center text-sm text-[#4A636C]">
                  Không có người dùng nào phù hợp bộ lọc.
                </td>
              </tr>
            ) : (
              users.map((row) => {
                const isSelf = row.id === currentUser?.id
                const nextStatus: UserStatus = row.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'
                return (
                  <tr key={row.id} className="hover:bg-[#F9FCFC]">
                    <td className="px-4 py-3.5 font-mono text-xs text-[#4A636C]">#{row.id}</td>
                    <td className="px-4 py-3.5">
                      <p className="font-semibold text-[#12303A]">
                        {row.fullName}
                        {isSelf && (
                          <span className="ml-2 rounded-full bg-[var(--color-surface)] px-2 py-0.5 text-[10px] font-bold text-[var(--color-primary)]">
                            Bạn
                          </span>
                        )}
                      </p>
                      <p className="text-xs text-[#4A636C]">{row.email}</p>
                    </td>
                    <td className="px-4 py-3.5 text-xs text-[#4A636C]">{row.phone || '—'}</td>
                    <td className="px-4 py-3.5">
                      <select
                        aria-label={`Vai trò của ${row.email}`}
                        disabled={isSelf || roleMutation.isPending}
                        value={row.role}
                        onChange={(e) =>
                          roleMutation.mutate({ id: row.id, role: e.target.value as UserRole })
                        }
                        className="h-9 rounded-lg border border-[#12303A]/18 bg-white px-2.5 text-xs font-semibold text-[#12303A] disabled:bg-[#F3F4F6] disabled:text-[#4A636C]"
                      >
                        {ROLES.map((r) => (
                          <option key={r} value={r}>
                            {r}
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="px-4 py-3.5">
                      <span
                        className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-bold ${
                          row.status === 'ACTIVE'
                            ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                            : 'bg-[#FFF0EB] text-[#B33A1E]'
                        }`}
                      >
                        {row.status}
                      </span>
                    </td>
                    <td className="px-4 py-3.5 text-right">
                      <button
                        type="button"
                        disabled={isSelf || statusMutation.isPending}
                        onClick={() => statusMutation.mutate({ id: row.id, status: nextStatus })}
                        className={`inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-xs font-semibold disabled:cursor-not-allowed disabled:opacity-45 ${
                          row.status === 'ACTIVE'
                            ? 'border-[#FF7A59]/35 text-[#B33A1E] hover:bg-[#FFF3F0]'
                            : 'border-[var(--color-primary)]/35 text-[var(--color-primary)] hover:bg-[var(--color-surface)]'
                        }`}
                      >
                        {row.status === 'ACTIVE' ? (
                          <>
                            <Lock className="h-3.5 w-3.5" />
                            <span>Khóa</span>
                          </>
                        ) : (
                          <>
                            <Unlock className="h-3.5 w-3.5" />
                            <span>Mở khóa</span>
                          </>
                        )}
                      </button>
                    </td>
                  </tr>
                )
              })
            )}
          </tbody>
        </table>
      </div>

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-end gap-2">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            className="h-9 rounded-lg border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] disabled:opacity-40"
          >
            Trang trước
          </button>
          <span className="text-xs font-medium text-[#4A636C]">
            Trang {page + 1} / {totalPages}
          </span>
          <button
            type="button"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((p) => p + 1)}
            className="h-9 rounded-lg border border-[#12303A]/15 bg-white px-3 text-xs font-semibold text-[#12303A] disabled:opacity-40"
          >
            Trang sau
          </button>
        </div>
      )}
    </div>
  )
}
