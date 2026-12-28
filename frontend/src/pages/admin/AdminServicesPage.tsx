import { useEffect, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  CalendarClock,
  CheckCircle2,
  Edit3,
  Plus,
  Scissors,
  Trash2,
  X,
} from 'lucide-react'
import { bookingApi } from '../../lib/bookingApi'
import {
  DAY_OF_WEEK_LABELS,
  getBookingErrorMessage,
  PRICE_RULE_SPECIES_LABELS,
  SERVICE_TYPE_LABELS,
  type AdminPriceRuleRequest,
  type AdminServiceRequest,
  type PriceRuleSpecies,
  type ServiceDetail,
  type ServicePriceRule,
  type ServiceType,
  type StaffShiftItemRequest,
} from '../../types/booking'
import { formatVnd } from '../../types/catalog'

const EMPTY_SERVICE_FORM: AdminServiceRequest = {
  name: '',
  type: 'SPA',
  description: '',
  active: true,
}

interface RuleFormState {
  id: number | null
  serviceId: number
  species: PriceRuleSpecies
  minWeightKg: string
  maxWeightKg: string
  price: string
  durationMinutes: string
}

export function AdminServicesPage() {
  const queryClient = useQueryClient()

  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const [editingServiceId, setEditingServiceId] = useState<number | null>(null)
  const [confirmDeleteServiceId, setConfirmDeleteServiceId] = useState<number | null>(null)
  const [serviceForm, setServiceForm] = useState<AdminServiceRequest>(EMPTY_SERVICE_FORM)
  const [ruleForm, setRuleForm] = useState<RuleFormState | null>(null)

  const [selectedGroomerId, setSelectedGroomerId] = useState<number | ''>('')
  const [shiftDrafts, setShiftDrafts] = useState<StaffShiftItemRequest[]>([])

  const servicesQuery = useQuery({
    queryKey: ['admin', 'services'],
    queryFn: bookingApi.listAdminServices,
  })

  const groomersQuery = useQuery({
    queryKey: ['admin', 'groomers'],
    queryFn: bookingApi.listGroomers,
  })

  const groomers = groomersQuery.data ?? []

  useEffect(() => {
    if (groomers.length > 0 && selectedGroomerId === '') {
      setSelectedGroomerId(groomers[0].id)
    }
  }, [groomers, selectedGroomerId])

  const shiftsQuery = useQuery({
    queryKey: ['admin', 'shifts', selectedGroomerId],
    queryFn: () => bookingApi.getStaffShifts(Number(selectedGroomerId)),
    enabled: Boolean(selectedGroomerId),
  })

  useEffect(() => {
    if (shiftsQuery.data) {
      setShiftDrafts(
        shiftsQuery.data.map((s) => ({
          dayOfWeek: s.dayOfWeek,
          startTime: s.startTime.slice(0, 5),
          endTime: s.endTime.slice(0, 5),
        })),
      )
    }
  }, [shiftsQuery.data])

  const saveServiceMutation = useMutation({
    mutationFn: (payload: AdminServiceRequest) =>
      editingServiceId
        ? bookingApi.updateAdminService(editingServiceId, payload)
        : bookingApi.createAdminService(payload),
    onSuccess: (saved) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'services'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
      setActionErr(null)
      setActionMsg(
        editingServiceId
          ? `Đã cập nhật dịch vụ "${saved.name}".`
          : `Đã tạo dịch vụ mới "${saved.name}".`,
      )
      setEditingServiceId(null)
      setServiceForm(EMPTY_SERVICE_FORM)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể lưu thông tin dịch vụ.'))
    },
  })

  const saveRuleMutation = useMutation({
    mutationFn: (payload: { id: number | null; body: AdminPriceRuleRequest }) =>
      payload.id
        ? bookingApi.updatePriceRule(payload.id, payload.body)
        : bookingApi.createPriceRule(payload.body),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'services'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
      setActionErr(null)
      setActionMsg('Đã lưu quy tắc giá theo loài & cân nặng.')
      setRuleForm(null)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể lưu quy tắc giá.'))
    },
  })

  const deleteServiceMutation = useMutation({
    mutationFn: (id: number) => bookingApi.deleteAdminService(id),
    onSuccess: (_res, deletedId) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'services'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
      setConfirmDeleteServiceId(null)
      if (editingServiceId === deletedId) {
        setEditingServiceId(null)
        setServiceForm(EMPTY_SERVICE_FORM)
      }
      if (ruleForm?.serviceId === deletedId) {
        setRuleForm(null)
      }
      setActionErr(null)
      setActionMsg('Đã xóa dịch vụ Spa thành công.')
    },
    onError: (err) => {
      setConfirmDeleteServiceId(null)
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể xóa dịch vụ này.'))
    },
  })

  const deleteRuleMutation = useMutation({
    mutationFn: (id: number) => bookingApi.deletePriceRule(id),
    onSuccess: (_res, deletedId) => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'services'] })
      queryClient.invalidateQueries({ queryKey: ['services'] })
      if (ruleForm?.id === deletedId) {
        setRuleForm(null)
      }
      setActionErr(null)
      setActionMsg('Đã xóa bậc giá dịch vụ.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể xóa bậc giá dịch vụ.'))
    },
  })

  const saveShiftsMutation = useMutation({
    mutationFn: () => bookingApi.replaceStaffShifts(Number(selectedGroomerId), shiftDrafts),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['admin', 'shifts', selectedGroomerId] })
      setActionErr(null)
      setActionMsg('Đã lưu lịch ca làm việc hàng tuần cho Groomer.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getBookingErrorMessage(err, 'Không thể lưu lịch ca làm việc.'))
    },
  })

  const services = servicesQuery.data ?? []

  const handleServiceSubmit = (e: FormEvent) => {
    e.preventDefault()
    setActionErr(null)
    saveServiceMutation.mutate({
      name: serviceForm.name.trim(),
      type: serviceForm.type,
      description: serviceForm.description?.trim() || undefined,
      active: serviceForm.active,
    })
  }

  const startEditService = (svc: ServiceDetail) => {
    setEditingServiceId(svc.id)
    setServiceForm({
      name: svc.name,
      type: svc.type,
      description: svc.description ?? '',
      active: svc.active,
    })
  }

  const openNewRuleForm = (serviceId: number) => {
    setRuleForm({
      id: null,
      serviceId,
      species: 'ALL',
      minWeightKg: '0',
      maxWeightKg: '10',
      price: '300000',
      durationMinutes: '60',
    })
  }

  const openEditRuleForm = (rule: ServicePriceRule) => {
    setRuleForm({
      id: rule.id,
      serviceId: rule.serviceId,
      species: rule.species,
      minWeightKg: String(rule.minWeightKg),
      maxWeightKg: String(rule.maxWeightKg),
      price: String(rule.price),
      durationMinutes: String(rule.durationMinutes),
    })
  }

  const handleRuleSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!ruleForm) return
    setActionErr(null)
    saveRuleMutation.mutate({
      id: ruleForm.id,
      body: {
        serviceId: ruleForm.serviceId,
        species: ruleForm.species,
        minWeightKg: Number(ruleForm.minWeightKg),
        maxWeightKg: Number(ruleForm.maxWeightKg),
        price: Number(ruleForm.price),
        durationMinutes: Number(ruleForm.durationMinutes),
      },
    })
  }

  const handleAddShift = () => {
    setShiftDrafts((prev) => [...prev, { dayOfWeek: 1, startTime: '09:00', endTime: '17:00' }])
  }

  const handleShiftsSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!selectedGroomerId) return
    setActionErr(null)
    saveShiftsMutation.mutate()
  }

  return (
    <div className="mx-auto max-w-7xl space-y-8 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex items-center gap-3">
        <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
          <Scissors className="h-5 w-5" />
        </span>
        <div>
          <h1 className="text-2xl font-bold text-[#12303A]">Quản trị Dịch vụ &amp; Ca Groomer</h1>
          <p className="text-sm text-[#4A636C]">
            Thiết lập danh mục Spa/Grooming/Hotel, bậc giá theo cân nặng và lịch ca tuần của
            Groomer.
          </p>
        </div>
      </div>

      {actionErr && (
        <div
          role="alert"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <div className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{actionErr}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo lỗi"
            onClick={() => setActionErr(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]"
        >
          <div className="flex items-start gap-2">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
            <span>{actionMsg}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo"
            onClick={() => setActionMsg(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      <div className="grid gap-8 lg:grid-cols-12">
        {/* Left: Service catalog + price rules */}
        <div className="space-y-6 lg:col-span-7">
          <form
            onSubmit={handleServiceSubmit}
            className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4"
          >
            <div className="flex items-center justify-between">
              <h2 className="text-lg font-bold text-[#12303A]">
                {editingServiceId ? 'Cập nhật dịch vụ' : 'Thêm dịch vụ Spa mới'}
              </h2>
              {editingServiceId && (
                <button
                  type="button"
                  onClick={() => {
                    setEditingServiceId(null)
                    setServiceForm(EMPTY_SERVICE_FORM)
                  }}
                  className="text-xs font-semibold text-[#4A636C] hover:underline"
                >
                  Hủy chỉnh sửa
                </button>
              )}
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="admin-svc-name"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Tên dịch vụ
                </label>
                <input
                  id="admin-svc-name"
                  type="text"
                  required
                  maxLength={150}
                  value={serviceForm.name}
                  onChange={(e) => setServiceForm((f) => ({ ...f, name: e.target.value }))}
                  placeholder="VD: Tắm Spa Thư Giãn"
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                />
              </div>

              <div>
                <label
                  htmlFor="admin-svc-type"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Loại dịch vụ
                </label>
                <select
                  id="admin-svc-type"
                  value={serviceForm.type}
                  onChange={(e) =>
                    setServiceForm((f) => ({ ...f, type: e.target.value as ServiceType }))
                  }
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  {(Object.keys(SERVICE_TYPE_LABELS) as ServiceType[]).map((t) => (
                    <option key={t} value={t}>
                      {SERVICE_TYPE_LABELS[t]}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div>
              <label
                htmlFor="admin-svc-desc"
                className="mb-1 block text-xs font-bold text-[#12303A]"
              >
                Mô tả
              </label>
              <textarea
                id="admin-svc-desc"
                rows={2}
                maxLength={2000}
                value={serviceForm.description ?? ''}
                onChange={(e) => setServiceForm((f) => ({ ...f, description: e.target.value }))}
                className="w-full rounded-xl border border-[#12303A]/18 p-3 text-sm"
              />
            </div>

            <div className="flex flex-wrap items-center justify-between gap-3">
              <label className="inline-flex cursor-pointer items-center gap-2 text-xs font-semibold text-[#12303A]">
                <input
                  type="checkbox"
                  checked={serviceForm.active}
                  onChange={(e) => setServiceForm((f) => ({ ...f, active: e.target.checked }))}
                  className="h-4 w-4 accent-[var(--color-primary)]"
                />
                <span>Đang mở đặt lịch</span>
              </label>

              <button
                type="submit"
                disabled={saveServiceMutation.isPending}
                className="btn-press inline-flex h-10 items-center gap-1.5 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white disabled:opacity-50"
              >
                <Plus className="h-4 w-4" />
                <span>{editingServiceId ? 'Lưu cập nhật' : 'Tạo dịch vụ'}</span>
              </button>
            </div>
          </form>

          {/* Price rule editor */}
          {ruleForm && (
            <form
              onSubmit={handleRuleSubmit}
              className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-5 space-y-4"
            >
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-[#12303A]">
                  {ruleForm.id ? 'Chỉnh sửa bậc giá' : 'Thêm bậc giá theo cân nặng'}
                </h3>
                <button
                  type="button"
                  onClick={() => setRuleForm(null)}
                  className="rounded-lg border border-[#12303A]/15 bg-white px-2.5 py-1 text-xs font-semibold"
                >
                  Đóng
                </button>
              </div>
              <div className="grid gap-3 sm:grid-cols-3">
                <div>
                  <label className="mb-1 block text-xs font-bold text-[#12303A]">Loài</label>
                  <select
                    value={ruleForm.species}
                    onChange={(e) =>
                      setRuleForm((r) =>
                        r ? { ...r, species: e.target.value as PriceRuleSpecies } : null,
                      )
                    }
                    className="h-9 w-full rounded-xl border border-[#12303A]/18 bg-white px-2.5 text-xs"
                  >
                    {(Object.keys(PRICE_RULE_SPECIES_LABELS) as PriceRuleSpecies[]).map((sp) => (
                      <option key={sp} value={sp}>
                        {PRICE_RULE_SPECIES_LABELS[sp]}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="mb-1 block text-xs font-bold text-[#12303A]">
                    Cân nặng tối thiểu (kg)
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    max="999.99"
                    required
                    value={ruleForm.minWeightKg}
                    onChange={(e) =>
                      setRuleForm((r) => (r ? { ...r, minWeightKg: e.target.value } : null))
                    }
                    className="h-9 w-full rounded-xl border border-[#12303A]/18 bg-white px-2.5 text-xs"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-bold text-[#12303A]">
                    Cân nặng tối đa (kg)
                  </label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    max="999.99"
                    required
                    value={ruleForm.maxWeightKg}
                    onChange={(e) =>
                      setRuleForm((r) => (r ? { ...r, maxWeightKg: e.target.value } : null))
                    }
                    className="h-9 w-full rounded-xl border border-[#12303A]/18 bg-white px-2.5 text-xs"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-bold text-[#12303A]">Giá (VNĐ)</label>
                  <input
                    type="number"
                    min="0"
                    step="1000"
                    required
                    value={ruleForm.price}
                    onChange={(e) =>
                      setRuleForm((r) => (r ? { ...r, price: e.target.value } : null))
                    }
                    className="h-9 w-full rounded-xl border border-[#12303A]/18 bg-white px-2.5 text-xs"
                  />
                </div>
                <div>
                  <label className="mb-1 block text-xs font-bold text-[#12303A]">
                    Thời lượng (phút)
                  </label>
                  <input
                    type="number"
                    min="1"
                    required
                    value={ruleForm.durationMinutes}
                    onChange={(e) =>
                      setRuleForm((r) => (r ? { ...r, durationMinutes: e.target.value } : null))
                    }
                    className="h-9 w-full rounded-xl border border-[#12303A]/18 bg-white px-2.5 text-xs"
                  />
                </div>
                <div className="flex items-end">
                  <button
                    type="submit"
                    disabled={saveRuleMutation.isPending}
                    className="btn-press inline-flex h-9 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                  >
                    Lưu bậc giá
                  </button>
                </div>
              </div>
            </form>
          )}

          {/* Services list */}
          <div className="space-y-4">
            {servicesQuery.isLoading ? (
              <p className="text-sm text-[#4A636C]">Đang tải danh sách dịch vụ...</p>
            ) : (
              services.map((svc) => (
                <article
                  key={svc.id}
                  className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs space-y-3"
                >
                  <div className="flex flex-wrap items-start justify-between gap-2">
                    <div>
                      <div className="flex items-center gap-2">
                        <h3 className="text-base font-bold text-[#12303A]">{svc.name}</h3>
                        <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-[10px] font-bold text-[#0B6B6A]">
                          {SERVICE_TYPE_LABELS[svc.type]}
                        </span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${
                            svc.active
                              ? 'bg-[#ECFDF5] text-[#047857]'
                              : 'bg-[#F3F6F7] text-[#4A636C]'
                          }`}
                        >
                          {svc.active ? 'Đang mở' : 'Tạm ẩn'}
                        </span>
                      </div>
                      {svc.description && (
                        <p className="mt-1 text-xs text-[#4A636C]">{svc.description}</p>
                      )}
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => startEditService(svc)}
                        className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#12303A]/15 px-2.5 text-xs font-semibold text-[#12303A]"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        <span>Sửa</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => openNewRuleForm(svc.id)}
                        className="inline-flex h-8 items-center gap-1 rounded-lg bg-[var(--color-surface)] px-2.5 text-xs font-semibold text-[var(--color-primary)]"
                      >
                        <Plus className="h-3.5 w-3.5" />
                        <span>Thêm bậc giá</span>
                      </button>
                      {confirmDeleteServiceId === svc.id ? (
                        <div className="inline-flex items-center gap-1.5">
                          <button
                            type="button"
                            disabled={deleteServiceMutation.isPending}
                            onClick={() => deleteServiceMutation.mutate(svc.id)}
                            className="inline-flex h-8 items-center rounded-lg bg-[#DC2626] px-2.5 text-xs font-semibold text-white hover:bg-[#B91C1C] disabled:opacity-50"
                          >
                            Xác nhận xóa
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteServiceId(null)}
                            className="inline-flex h-8 items-center rounded-lg border border-[#12303A]/15 px-2 text-xs font-semibold text-[#4A636C]"
                          >
                            Hủy
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteServiceId(svc.id)}
                          aria-label={`Xóa dịch vụ ${svc.name}`}
                          className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#FF7A59]/35 bg-[#FFF0EB] px-2.5 text-xs font-semibold text-[#9A3412] hover:bg-[#FFE3DA]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          <span>Xóa</span>
                        </button>
                      )}
                    </div>
                  </div>

                  {svc.priceRules.length === 0 ? (
                    <p className="text-xs text-[#4A636C]">Chưa có bậc giá nào.</p>
                  ) : (
                    <div className="divide-y divide-[#12303A]/10 text-xs">
                      {svc.priceRules.map((rule) => (
                        <div
                          key={rule.id}
                          className="flex flex-wrap items-center justify-between gap-2 py-2"
                        >
                          <span>
                            <strong>{PRICE_RULE_SPECIES_LABELS[rule.species]}</strong> ·{' '}
                            {rule.minWeightKg} – {rule.maxWeightKg} kg · {rule.durationMinutes}{' '}
                            phút
                          </span>
                          <div className="flex items-center gap-3">
                            <span className="font-bold text-[var(--color-primary)]">
                              {formatVnd(rule.price)}
                            </span>
                            <button
                              type="button"
                              onClick={() => openEditRuleForm(rule)}
                              className="font-semibold text-[#4A636C] hover:text-[#12303A]"
                            >
                              Sửa giá
                            </button>
                            <button
                              type="button"
                              disabled={deleteRuleMutation.isPending}
                              onClick={() => deleteRuleMutation.mutate(rule.id)}
                              aria-label={`Xóa bậc giá ${rule.id}`}
                              className="font-semibold text-[#B91C1C] hover:underline disabled:opacity-50"
                            >
                              Xóa bậc giá
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </article>
              ))
            )}
          </div>
        </div>

        {/* Right: Groomer Weekly Shifts */}
        <div className="lg:col-span-5">
          <form
            onSubmit={handleShiftsSubmit}
            className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4"
          >
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <CalendarClock className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">Ca làm việc Groomer (Thứ 2 – CN)</h2>
            </div>

            <div>
              <label
                htmlFor="admin-shift-groomer"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Chọn Groomer
              </label>
              <select
                id="admin-shift-groomer"
                value={selectedGroomerId}
                onChange={(e) => setSelectedGroomerId(e.target.value ? Number(e.target.value) : '')}
                className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
              >
                {groomers.length === 0 ? (
                  <option value="">Chưa có tài khoản Groomer</option>
                ) : (
                  groomers.map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.fullName} ({g.email})
                    </option>
                  ))
                )}
              </select>
            </div>

            {shiftsQuery.isLoading ? (
              <p className="text-xs text-[#4A636C]">Đang tải lịch ca làm việc...</p>
            ) : (
              <div className="space-y-2.5">
                {shiftDrafts.length === 0 && (
                  <p className="text-xs text-[#4A636C]">
                    Groomer chưa có ca làm việc nào trong tuần.
                  </p>
                )}

                {shiftDrafts.map((shift, idx) => (
                  <div
                    key={idx}
                    className="flex flex-wrap items-center gap-2 rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-2.5 text-xs"
                  >
                    <select
                      aria-label={`Ngày làm việc ca ${idx + 1}`}
                      value={shift.dayOfWeek}
                      onChange={(e) =>
                        setShiftDrafts((prev) =>
                          prev.map((item, i) =>
                            i === idx ? { ...item, dayOfWeek: Number(e.target.value) } : item,
                          ),
                        )
                      }
                      className="h-8 rounded-lg border border-[#12303A]/15 bg-white px-2"
                    >
                      {[1, 2, 3, 4, 5, 6, 7].map((d) => (
                        <option key={d} value={d}>
                          {DAY_OF_WEEK_LABELS[d]}
                        </option>
                      ))}
                    </select>
                    <input
                      type="time"
                      aria-label={`Giờ bắt đầu ca ${idx + 1}`}
                      value={shift.startTime}
                      onChange={(e) =>
                        setShiftDrafts((prev) =>
                          prev.map((item, i) =>
                            i === idx ? { ...item, startTime: e.target.value } : item,
                          ),
                        )
                      }
                      className="h-8 rounded-lg border border-[#12303A]/15 bg-white px-2"
                    />
                    <span>–</span>
                    <input
                      type="time"
                      aria-label={`Giờ kết thúc ca ${idx + 1}`}
                      value={shift.endTime}
                      onChange={(e) =>
                        setShiftDrafts((prev) =>
                          prev.map((item, i) =>
                            i === idx ? { ...item, endTime: e.target.value } : item,
                          ),
                        )
                      }
                      className="h-8 rounded-lg border border-[#12303A]/15 bg-white px-2"
                    />
                    <button
                      type="button"
                      aria-label="Xóa ca"
                      onClick={() =>
                        setShiftDrafts((prev) => prev.filter((_, i) => i !== idx))
                      }
                      className="ml-auto rounded-lg p-1.5 text-[#9A3412] hover:bg-[#FFF0EB]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}

            <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
              <button
                type="button"
                disabled={!selectedGroomerId}
                onClick={handleAddShift}
                className="inline-flex h-9 items-center gap-1 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-40"
              >
                <Plus className="h-3.5 w-3.5" />
                <span>Thêm ca làm việc</span>
              </button>

              <button
                type="submit"
                disabled={!selectedGroomerId || saveShiftsMutation.isPending}
                className="btn-press inline-flex h-9 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white disabled:opacity-50"
              >
                {saveShiftsMutation.isPending ? 'Đang lưu...' : 'Lưu lịch ca'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  )
}
