import { useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CheckCircle2,
  Edit3,
  Plus,
  Tag,
  TicketPercent,
} from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { voucherApi } from '../../lib/voucherApi'
import { formatVnd } from '../../types/catalog'
import { formatDateTimeVi } from '../../types/commerce'
import {
  VOUCHER_DISCOUNT_TYPE_LABELS,
  VOUCHER_SCOPE_LABELS,
  type AdminVoucherRequest,
  type VoucherDiscountType,
  type VoucherResponse,
  type VoucherScope,
} from '../../types/voucher'

interface VoucherFormState {
  code: string
  name: string
  description: string
  voucherScope: VoucherScope
  discountType: VoucherDiscountType
  discountValue: string
  maxDiscountAmount: string
  minOrderAmount: string
  usageLimit: string
  startsAt: string
  endsAt: string
  isActive: boolean
}

function toDatetimeLocalValue(iso?: string): string {
  const date = iso ? new Date(iso) : new Date()
  if (Number.isNaN(date.getTime())) {
    return ''
  }
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function createDefaultForm(): VoucherFormState {
  const now = new Date()
  const nextMonth = new Date(now.getTime() + 30 * 24 * 60 * 60 * 1000)
  return {
    code: '',
    name: '',
    description: '',
    voucherScope: 'ORDER',
    discountType: 'PERCENT',
    discountValue: '10',
    maxDiscountAmount: '50000',
    minOrderAmount: '0',
    usageLimit: '100',
    startsAt: toDatetimeLocalValue(now.toISOString()),
    endsAt: toDatetimeLocalValue(nextMonth.toISOString()),
    isActive: true,
  }
}

function toFormState(voucher: VoucherResponse): VoucherFormState {
  return {
    code: voucher.code,
    name: voucher.name,
    description: voucher.description ?? '',
    voucherScope: voucher.voucherScope ?? 'ORDER',
    discountType: voucher.discountType,
    discountValue: String(voucher.discountValue ?? 0),
    maxDiscountAmount:
      voucher.maxDiscountAmount !== null && voucher.maxDiscountAmount !== undefined
        ? String(voucher.maxDiscountAmount)
        : '',
    minOrderAmount:
      voucher.minOrderAmount !== null && voucher.minOrderAmount !== undefined
        ? String(voucher.minOrderAmount)
        : '0',
    usageLimit: String(voucher.usageLimit),
    startsAt: toDatetimeLocalValue(voucher.startsAt),
    endsAt: toDatetimeLocalValue(voucher.endsAt),
    isActive: voucher.isActive,
  }
}

export function AdminVouchersPage() {
  const queryClient = useQueryClient()

  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<VoucherFormState>(createDefaultForm)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const vouchersQuery = useQuery({
    queryKey: ['admin', 'vouchers'],
    queryFn: voucherApi.listAdminVouchers,
  })

  const saveMutation = useMutation({
    mutationFn: ({ id, payload }: { id: number | null; payload: AdminVoucherRequest }) =>
      id ? voucherApi.updateVoucher(id, payload) : voucherApi.createVoucher(payload),
    onSuccess: (saved, variables) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'vouchers'] })
      void queryClient.invalidateQueries({ queryKey: ['vouchers', 'available'] })
      setActionErr(null)
      setActionMsg(
        variables.id
          ? `Đã cập nhật voucher "${saved.code}".`
          : `Đã tạo voucher "${saved.code}".`,
      )
      setEditingId(null)
      setForm(createDefaultForm())
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể lưu phiếu giảm giá.'))
    },
  })

  const toggleStatusMutation = useMutation({
    mutationFn: ({ id, isActive }: { id: number; isActive: boolean }) =>
      voucherApi.updateVoucherStatus(id, isActive),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'vouchers'] })
      void queryClient.invalidateQueries({ queryKey: ['vouchers', 'available'] })
      setActionErr(null)
      setActionMsg(
        updated.isActive
          ? `Đã kích hoạt voucher "${updated.code}".`
          : `Đã tạm ngưng voucher "${updated.code}".`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể đổi trạng thái voucher.'))
    },
  })

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setActionErr(null)
    setActionMsg(null)

    const isFreeShip = form.discountType === 'FREE_SHIP'
    const discountValue = isFreeShip ? 0 : Number(form.discountValue)
    const usageLimit = Number(form.usageLimit)
    const minOrderAmount = form.minOrderAmount.trim() ? Number(form.minOrderAmount) : 0
    const maxDiscountAmount = form.maxDiscountAmount.trim()
      ? Number(form.maxDiscountAmount)
      : null

    if (form.voucherScope === 'ORDER' && isFreeShip) {
      setActionErr('Mã giảm giá đơn hàng không hỗ trợ miễn phí vận chuyển.')
      return
    }
    if (!isFreeShip && (!Number.isFinite(discountValue) || discountValue <= 0)) {
      setActionErr('Giá trị giảm phải lớn hơn 0.')
      return
    }
    if (form.discountType === 'PERCENT' && discountValue > 100) {
      setActionErr('Giảm theo phần trăm không được vượt quá 100%.')
      return
    }
    if (!Number.isInteger(usageLimit) || usageLimit <= 0) {
      setActionErr('Giới hạn lượt sử dụng phải là số nguyên lớn hơn 0.')
      return
    }

    const startDate = new Date(form.startsAt)
    const endDate = new Date(form.endsAt)
    if (Number.isNaN(startDate.getTime()) || Number.isNaN(endDate.getTime())) {
      setActionErr('Vui lòng chọn thời gian bắt đầu và kết thúc hợp lệ.')
      return
    }
    if (endDate <= startDate) {
      setActionErr('Thời gian kết thúc phải sau thời gian bắt đầu.')
      return
    }

    saveMutation.mutate({
      id: editingId,
      payload: {
        code: form.code.trim().toUpperCase(),
        name: form.name.trim(),
        description: form.description.trim() || null,
        voucherScope: form.voucherScope,
        discountType: form.discountType,
        discountValue,
        maxDiscountAmount:
          (form.discountType === 'PERCENT' || form.discountType === 'FREE_SHIP') &&
          maxDiscountAmount &&
          maxDiscountAmount > 0
            ? maxDiscountAmount
            : null,
        minOrderAmount: minOrderAmount >= 0 ? minOrderAmount : 0,
        usageLimit,
        startsAt: startDate.toISOString(),
        endsAt: endDate.toISOString(),
        isActive: form.isActive,
      },
    })
  }

  function startEdit(voucher: VoucherResponse) {
    setEditingId(voucher.id)
    setForm(toFormState(voucher))
    setActionErr(null)
    setActionMsg(null)
  }

  function cancelEdit() {
    setEditingId(null)
    setForm(createDefaultForm())
  }

  const vouchers = vouchersQuery.data ?? []

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-6">
        <p className="text-xs font-bold tracking-[0.14em] text-[var(--color-primary)] uppercase">
          Khuyến mãi &amp; Ưu đãi
        </p>
        <h1 className="mt-1 font-display text-2xl font-bold text-[var(--color-ink)] sm:text-3xl">
          Quản lý Phiếu giảm giá (Voucher)
        </h1>
        <p className="mt-1 text-sm text-[var(--color-ink-muted)]">
          Tạo mã ưu đãi giới hạn lượt sử dụng, theo dõi số lượng đã dùng và bật/tắt hiệu lực.
        </p>
      </div>

      {actionMsg && (
        <div
          role="status"
          className="mb-5 flex items-center gap-2 rounded-2xl border border-[#047857]/20 bg-[#ECFDF5] px-4 py-3 text-sm font-medium text-[#047857]"
        >
          <CheckCircle2 className="h-4 w-4 shrink-0" />
          <span>{actionMsg}</span>
        </div>
      )}

      {actionErr && (
        <div
          role="alert"
          className="mb-5 flex items-center gap-2 rounded-2xl border border-[#9A3412]/20 bg-[#FFF0EB] px-4 py-3 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="h-4 w-4 shrink-0" />
          <span>{actionErr}</span>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-12">
        <section className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-sm lg:col-span-5">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="font-display text-lg font-bold text-[var(--color-ink)]">
              {editingId ? 'Cập nhật Voucher' : 'Tạo Voucher mới'}
            </h2>
            {editingId && (
              <button
                type="button"
                onClick={cancelEdit}
                className="text-xs font-semibold text-[var(--color-ink-muted)] hover:text-[var(--color-ink)]"
              >
                Hủy chỉnh sửa
              </button>
            )}
          </div>

          <form onSubmit={handleSubmit} className="space-y-3.5">
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="voucher-code"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Mã giảm giá
                </label>
                <input
                  id="voucher-code"
                  type="text"
                  required
                  value={form.code}
                  onChange={(e) => setForm((prev) => ({ ...prev, code: e.target.value }))}
                  placeholder="VD: MOCHI15"
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm uppercase outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label
                  htmlFor="voucher-name"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Tên chương trình
                </label>
                <input
                  id="voucher-name"
                  type="text"
                  required
                  value={form.name}
                  onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                  placeholder="VD: Giảm 15% mừng Giáng Sinh"
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>
            </div>

            <div>
              <label
                htmlFor="voucher-description"
                className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
              >
                Mô tả
              </label>
              <textarea
                id="voucher-description"
                rows={2}
                value={form.description}
                onChange={(e) => setForm((prev) => ({ ...prev, description: e.target.value }))}
                placeholder="Điều kiện áp dụng hoặc ghi chú ngắn..."
                className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label
                htmlFor="voucher-scope"
                className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
              >
                Nhóm áp dụng
              </label>
              <select
                id="voucher-scope"
                value={form.voucherScope}
                onChange={(e) => {
                  const nextScope = e.target.value as VoucherScope
                  setForm((prev) => ({
                    ...prev,
                    voucherScope: nextScope,
                    discountType:
                      nextScope === 'ORDER' && prev.discountType === 'FREE_SHIP'
                        ? 'FIXED'
                        : prev.discountType,
                  }))
                }}
                className="w-full rounded-xl border border-[#12303A]/15 bg-white px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
              >
                <option value="ORDER">{VOUCHER_SCOPE_LABELS.ORDER}</option>
                <option value="SHIPPING">{VOUCHER_SCOPE_LABELS.SHIPPING}</option>
              </select>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="voucher-type"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Loại giảm giá
                </label>
                <select
                  id="voucher-type"
                  value={form.discountType}
                  onChange={(e) => {
                    const nextType = e.target.value as VoucherDiscountType
                    setForm((prev) => ({
                      ...prev,
                      discountType: nextType,
                      discountValue:
                        nextType === 'FREE_SHIP'
                          ? '0'
                          : prev.discountValue === '0'
                            ? '10'
                            : prev.discountValue,
                    }))
                  }}
                  className="w-full rounded-xl border border-[#12303A]/15 bg-white px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                >
                  {form.voucherScope === 'SHIPPING' && (
                    <option value="FREE_SHIP">{VOUCHER_DISCOUNT_TYPE_LABELS.FREE_SHIP}</option>
                  )}
                  <option value="PERCENT">{VOUCHER_DISCOUNT_TYPE_LABELS.PERCENT}</option>
                  <option value="FIXED">{VOUCHER_DISCOUNT_TYPE_LABELS.FIXED}</option>
                </select>
              </div>

              <div>
                <label
                  htmlFor="voucher-value"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  {form.discountType === 'FREE_SHIP'
                    ? 'Giá trị giảm (Miễn phí 100% ship)'
                    : `Giá trị giảm (${form.discountType === 'PERCENT' ? '%' : 'đ'})`}
                </label>
                <input
                  id="voucher-value"
                  type="number"
                  min={form.discountType === 'FREE_SHIP' ? 0 : 1}
                  required={form.discountType !== 'FREE_SHIP'}
                  disabled={form.discountType === 'FREE_SHIP'}
                  value={form.discountType === 'FREE_SHIP' ? '0' : form.discountValue}
                  onChange={(e) => setForm((prev) => ({ ...prev, discountValue: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)] disabled:bg-[#F3F6F7]"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div>
                <label
                  htmlFor="voucher-max-discount"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Giảm tối đa (đ)
                </label>
                <input
                  id="voucher-max-discount"
                  type="number"
                  min={1}
                  disabled={form.discountType === 'FIXED'}
                  value={form.maxDiscountAmount}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, maxDiscountAmount: e.target.value }))
                  }
                  placeholder="Không giới hạn"
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)] disabled:bg-[#F3F6F7]"
                />
              </div>

              <div>
                <label
                  htmlFor="voucher-min-order"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Đơn tối thiểu (đ)
                </label>
                <input
                  id="voucher-min-order"
                  type="number"
                  min={0}
                  value={form.minOrderAmount}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, minOrderAmount: e.target.value }))
                  }
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label
                  htmlFor="voucher-limit"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Giới hạn lượt
                </label>
                <input
                  id="voucher-limit"
                  type="number"
                  min={1}
                  required
                  value={form.usageLimit}
                  onChange={(e) => setForm((prev) => ({ ...prev, usageLimit: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="voucher-starts-at"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Bắt đầu
                </label>
                <input
                  id="voucher-starts-at"
                  type="datetime-local"
                  required
                  value={form.startsAt}
                  onChange={(e) => setForm((prev) => ({ ...prev, startsAt: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label
                  htmlFor="voucher-ends-at"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Kết thúc
                </label>
                <input
                  id="voucher-ends-at"
                  type="datetime-local"
                  required
                  value={form.endsAt}
                  onChange={(e) => setForm((prev) => ({ ...prev, endsAt: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>
            </div>

            <label className="inline-flex items-center gap-2 pt-1 text-sm font-medium text-[var(--color-ink)]">
              <input
                type="checkbox"
                checked={form.isActive}
                onChange={(e) => setForm((prev) => ({ ...prev, isActive: e.target.checked }))}
                className="h-4 w-4 rounded border-[#12303A]/25 text-[var(--color-primary)]"
              />
              Kích hoạt ngay
            </label>

            <button
              type="submit"
              disabled={saveMutation.isPending}
              className="btn-press inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
            >
              <Plus className="h-4 w-4" />
              {saveMutation.isPending
                ? 'Đang lưu...'
                : editingId
                  ? 'Lưu thay đổi Voucher'
                  : 'Tạo Voucher'}
            </button>
          </form>
        </section>

        <section className="space-y-4 lg:col-span-7">
          {vouchersQuery.isLoading ? (
            <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 text-center text-sm text-[var(--color-ink-muted)]">
              Đang tải danh sách phiếu giảm giá...
            </div>
          ) : vouchersQuery.isError ? (
            <div className="rounded-3xl border border-[#9A3412]/20 bg-[#FFF0EB] p-6 text-sm text-[#9A3412]">
              {getApiErrorMessage(vouchersQuery.error, 'Không thể tải danh sách voucher.')}
            </div>
          ) : vouchers.length === 0 ? (
            <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 text-center text-sm text-[var(--color-ink-muted)]">
              Chưa có phiếu giảm giá nào.
            </div>
          ) : (
            vouchers.map((voucher) => {
              const usagePercent =
                voucher.usageLimit > 0
                  ? Math.min(100, Math.round((voucher.usedCount / voucher.usageLimit) * 100))
                  : 0
              return (
                <article
                  key={voucher.id}
                  className="card-lift rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-sm"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="space-y-1.5">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="inline-flex items-center gap-1 rounded-full bg-[#12303A] px-3 py-0.5 text-xs font-bold tracking-wide text-[#FFC857]">
                          <Tag className="h-3 w-3" />
                          {voucher.code}
                        </span>
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                            (voucher.voucherScope ?? 'ORDER') === 'SHIPPING'
                              ? 'bg-[#E6F4F3] text-[#0B6B6A]'
                              : 'bg-[#FFF7E0] text-[#78350F]'
                          }`}
                        >
                          {VOUCHER_SCOPE_LABELS[voucher.voucherScope ?? 'ORDER']}
                        </span>
                        <h3 className="text-base font-bold text-[var(--color-ink)]">
                          {voucher.name}
                        </h3>
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                            voucher.isActive
                              ? 'bg-[#ECFDF5] text-[#047857]'
                              : 'bg-[#F3F6F7] text-[#4A636C]'
                          }`}
                        >
                          {voucher.isActive ? 'Đang hoạt động' : 'Tạm ngưng'}
                        </span>
                      </div>

                      {voucher.description && (
                        <p className="text-sm text-[var(--color-ink-muted)]">
                          {voucher.description}
                        </p>
                      )}

                      <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[var(--color-ink)]">
                        <span className="inline-flex items-center gap-1 font-semibold text-[var(--color-primary)]">
                          <TicketPercent className="h-3.5 w-3.5" />
                          {voucher.discountType === 'FREE_SHIP'
                            ? 'Miễn phí vận chuyển'
                            : voucher.discountType === 'PERCENT'
                              ? `Giảm ${voucher.discountValue}%${
                                  (voucher.voucherScope ?? 'ORDER') === 'SHIPPING'
                                    ? ' phí vận chuyển'
                                    : ''
                                }`
                              : `Giảm ${formatVnd(voucher.discountValue)}${
                                  (voucher.voucherScope ?? 'ORDER') === 'SHIPPING'
                                    ? ' phí vận chuyển'
                                    : ''
                                }`}
                          {(voucher.discountType === 'PERCENT' ||
                            voucher.discountType === 'FREE_SHIP') &&
                            voucher.maxDiscountAmount !== null &&
                            ` (tối đa ${formatVnd(voucher.maxDiscountAmount)})`}
                        </span>
                        <span className="text-[var(--color-ink-muted)]">
                          Đơn tối thiểu: {formatVnd(voucher.minOrderAmount ?? 0)}
                        </span>
                      </div>

                      <p className="text-xs text-[var(--color-ink-muted)]">
                        Hiệu lực: {formatDateTimeVi(voucher.startsAt)} &rarr;{' '}
                        {formatDateTimeVi(voucher.endsAt)}
                      </p>
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => startEdit(voucher)}
                        className="inline-flex items-center gap-1 rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)]"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Sửa
                      </button>

                      <button
                        type="button"
                        onClick={() =>
                          toggleStatusMutation.mutate({
                            id: voucher.id,
                            isActive: !voucher.isActive,
                          })
                        }
                        disabled={toggleStatusMutation.isPending}
                        className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)] disabled:opacity-50"
                      >
                        {voucher.isActive ? 'Tạm ngưng' : 'Kích hoạt'}
                      </button>
                    </div>
                  </div>

                  <div className="mt-4 space-y-1.5">
                    <div className="flex items-center justify-between text-xs font-semibold">
                      <span className="text-[var(--color-ink-muted)]">
                        Đã dùng: {voucher.usedCount} / {voucher.usageLimit}
                      </span>
                      <span className="text-[var(--color-primary)]">
                        Còn lại: {voucher.remainingCount}
                      </span>
                    </div>
                    <div
                      role="progressbar"
                      aria-valuenow={voucher.usedCount}
                      aria-valuemin={0}
                      aria-valuemax={voucher.usageLimit}
                      aria-label={`Tỉ lệ sử dụng ${voucher.code}`}
                      className="h-2 w-full overflow-hidden rounded-full bg-[#EAF3F2]"
                    >
                      <div
                        className="h-full rounded-full bg-[var(--color-primary)] transition-all"
                        style={{ width: `${usagePercent}%` }}
                      />
                    </div>
                  </div>
                </article>
              )
            })
          )}
        </section>
      </div>
    </div>
  )
}
