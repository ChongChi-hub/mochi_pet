import { useMemo, useState, type FormEvent } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  Edit3,
  MapPin,
  Phone,
  Plus,
  Trash2,
} from 'lucide-react'
import { LazyLeafletMap as LeafletMap, type LeafletMapMarker } from '../../components/LazyLeafletMap'
import { getApiErrorMessage } from '../../lib/api'
import { branchApi } from '../../lib/branchApi'
import type { BranchRequest, BranchResponse } from '../../types/branch'

interface BranchFormState {
  name: string
  address: string
  phone: string
  latitude: string
  longitude: string
  isHeadquarters: boolean
  isActive: boolean
}

const DEFAULT_BRANCH_FORM: BranchFormState = {
  name: '',
  address: '',
  phone: '',
  latitude: '',
  longitude: '',
  isHeadquarters: false,
  isActive: true,
}

function toFormState(branch: BranchResponse): BranchFormState {
  return {
    name: branch.name,
    address: branch.address,
    phone: branch.phone,
    latitude: String(branch.latitude),
    longitude: String(branch.longitude),
    isHeadquarters: branch.isHeadquarters,
    isActive: branch.isActive,
  }
}

export function AdminBranchesPage() {
  const queryClient = useQueryClient()

  const [editingId, setEditingId] = useState<number | null>(null)
  const [form, setForm] = useState<BranchFormState>(DEFAULT_BRANCH_FORM)
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [actionErr, setActionErr] = useState<string | null>(null)

  const branchesQuery = useQuery({
    queryKey: ['admin', 'branches'],
    queryFn: branchApi.listAdminBranches,
  })

  const saveMutation = useMutation({
    mutationFn: ({ id, payload }: { id: number | null; payload: BranchRequest }) =>
      id ? branchApi.updateBranch(id, payload) : branchApi.createBranch(payload),
    onSuccess: (saved, variables) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'branches'] })
      void queryClient.invalidateQueries({ queryKey: ['branches', 'public'] })
      setActionErr(null)
      setActionMsg(
        variables.id
          ? `Đã cập nhật chi nhánh "${saved.name}".`
          : `Đã thêm chi nhánh "${saved.name}".`,
      )
      setEditingId(null)
      setForm(DEFAULT_BRANCH_FORM)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể lưu thông tin chi nhánh.'))
    },
  })

  const toggleActiveMutation = useMutation({
    mutationFn: (branch: BranchResponse) =>
      branchApi.updateBranch(branch.id, {
        name: branch.name,
        address: branch.address,
        phone: branch.phone,
        latitude: branch.latitude,
        longitude: branch.longitude,
        isHeadquarters: branch.isHeadquarters,
        isActive: !branch.isActive,
      }),
    onSuccess: (updated) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'branches'] })
      void queryClient.invalidateQueries({ queryKey: ['branches', 'public'] })
      setActionErr(null)
      setActionMsg(
        updated.isActive
          ? `Đã kích hoạt chi nhánh "${updated.name}".`
          : `Đã tạm ngưng chi nhánh "${updated.name}".`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật trạng thái chi nhánh.'))
    },
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => branchApi.deleteBranch(id),
    onSuccess: (_, deletedId) => {
      void queryClient.invalidateQueries({ queryKey: ['admin', 'branches'] })
      void queryClient.invalidateQueries({ queryKey: ['branches', 'public'] })
      setConfirmDeleteId(null)
      if (editingId === deletedId) {
        setEditingId(null)
        setForm(DEFAULT_BRANCH_FORM)
      }
      setActionErr(null)
      setActionMsg('Đã xóa chi nhánh thành công.')
    },
    onError: (err) => {
      setConfirmDeleteId(null)
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể xóa chi nhánh.'))
    },
  })

  const branches = branchesQuery.data ?? []

  const parsedLat = Number(form.latitude)
  const parsedLng = Number(form.longitude)
  const hasValidCoords =
    form.latitude.trim() !== '' &&
    form.longitude.trim() !== '' &&
    Number.isFinite(parsedLat) &&
    Number.isFinite(parsedLng)
  const mapCenter: [number, number] | undefined = hasValidCoords
    ? [parsedLat, parsedLng]
    : undefined
  const mapZoom = hasValidCoords ? 15 : undefined

  const mapMarkers = useMemo<LeafletMapMarker[]>(() => {
    const items: LeafletMapMarker[] = branches
      .filter((b) => b.id !== editingId)
      .map((b) => ({
        id: `branch-${b.id}`,
        lat: b.latitude,
        lng: b.longitude,
        label: b.isHeadquarters ? `${b.name} (HQ)` : b.name,
        kind: 'branch',
      }))

    if (hasValidCoords) {
      items.push({
        id: 'draft-branch',
        lat: parsedLat,
        lng: parsedLng,
        label: form.name.trim() || 'Vị trí đang chọn',
        kind: 'customer',
      })
    }
    return items
  }, [branches, editingId, form.name, hasValidCoords, parsedLat, parsedLng])

  function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setActionErr(null)
    setActionMsg(null)

    const lat = Number(form.latitude)
    const lng = Number(form.longitude)
    if (!Number.isFinite(lat) || lat < -90 || lat > 90) {
      setActionErr('Vĩ độ phải là số hợp lệ trong khoảng -90 đến 90.')
      return
    }
    if (!Number.isFinite(lng) || lng < -180 || lng > 180) {
      setActionErr('Kinh độ phải là số hợp lệ trong khoảng -180 đến 180.')
      return
    }

    saveMutation.mutate({
      id: editingId,
      payload: {
        name: form.name.trim(),
        address: form.address.trim(),
        phone: form.phone.trim(),
        latitude: lat,
        longitude: lng,
        isHeadquarters: form.isHeadquarters,
        isActive: form.isActive,
      },
    })
  }

  function startEdit(branch: BranchResponse) {
    setEditingId(branch.id)
    setForm(toFormState(branch))
    setConfirmDeleteId(null)
    setActionErr(null)
    setActionMsg(null)
  }

  function cancelEdit() {
    setEditingId(null)
    setForm(DEFAULT_BRANCH_FORM)
  }

  return (
    <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-4">
        <div>
          <p className="text-xs font-bold tracking-[0.14em] text-[var(--color-primary)] uppercase">
            Quản trị hệ thống cửa hàng
          </p>
          <h1 className="mt-1 font-display text-2xl font-bold text-[var(--color-ink)] sm:text-3xl">
            Cơ sở &amp; Chi nhánh Mochi Pet
          </h1>
          <p className="mt-1 text-sm text-[var(--color-ink-muted)]">
            Thiết lập Cơ sở chính (HQ), các chi nhánh và tọa độ GPS để tính phí giao hàng theo khoảng cách.
          </p>
        </div>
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
              {editingId ? 'Cập nhật chi nhánh' : 'Thêm chi nhánh mới'}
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

          <form onSubmit={handleSubmit} className="space-y-4">
            <div>
              <label
                htmlFor="branch-name"
                className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
              >
                Tên chi nhánh
              </label>
              <input
                id="branch-name"
                type="text"
                required
                value={form.name}
                onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                placeholder="VD: Mochi Pet Quận 1"
                className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label
                htmlFor="branch-address"
                className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
              >
                Địa chỉ
              </label>
              <input
                id="branch-address"
                type="text"
                required
                value={form.address}
                onChange={(e) => setForm((prev) => ({ ...prev, address: e.target.value }))}
                placeholder="VD: 120 Cầu Giấy, Hà Nội hoặc 123 Nguyễn Huệ, TP.HCM"
                className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div>
              <label
                htmlFor="branch-phone"
                className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
              >
                Số điện thoại
              </label>
              <input
                id="branch-phone"
                type="text"
                required
                value={form.phone}
                onChange={(e) => setForm((prev) => ({ ...prev, phone: e.target.value }))}
                placeholder="VD: 02838221100"
                className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label
                  htmlFor="branch-lat"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Vĩ độ (Latitude)
                </label>
                <input
                  id="branch-lat"
                  type="number"
                  step="any"
                  required
                  value={form.latitude}
                  onChange={(e) => setForm((prev) => ({ ...prev, latitude: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>
              <div>
                <label
                  htmlFor="branch-lng"
                  className="mb-1 block text-xs font-semibold text-[var(--color-ink)]"
                >
                  Kinh độ (Longitude)
                </label>
                <input
                  id="branch-lng"
                  type="number"
                  step="any"
                  required
                  value={form.longitude}
                  onChange={(e) => setForm((prev) => ({ ...prev, longitude: e.target.value }))}
                  className="w-full rounded-xl border border-[#12303A]/15 px-3 py-2 text-sm outline-none focus:border-[var(--color-primary)]"
                />
              </div>
            </div>

            <div>
              <p className="mb-1.5 text-xs font-semibold text-[var(--color-ink)]">
                Chọn vị trí trên bản đồ
              </p>
              <LeafletMap
                center={mapCenter}
                zoom={mapZoom}
                markers={mapMarkers}
                interactivePick
                showAddressSearch
                heightClassName="h-60"
                testId="admin-branch-map"
                onPickLocation={(lat, lng, resolvedAddress) => {
                  setForm((prev) => ({
                    ...prev,
                    latitude: String(lat),
                    longitude: String(lng),
                    address:
                      resolvedAddress && !prev.address.trim() ? resolvedAddress : prev.address,
                  }))
                }}
              />
            </div>

            <div className="flex flex-wrap gap-4 pt-1">
              <label className="inline-flex items-center gap-2 text-sm font-medium text-[var(--color-ink)]">
                <input
                  type="checkbox"
                  checked={form.isHeadquarters}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, isHeadquarters: e.target.checked }))
                  }
                  className="h-4 w-4 rounded border-[#12303A]/25 text-[var(--color-primary)]"
                />
                Cơ sở chính (HQ)
              </label>

              <label className="inline-flex items-center gap-2 text-sm font-medium text-[var(--color-ink)]">
                <input
                  type="checkbox"
                  checked={form.isActive}
                  onChange={(e) => setForm((prev) => ({ ...prev, isActive: e.target.checked }))}
                  className="h-4 w-4 rounded border-[#12303A]/25 text-[var(--color-primary)]"
                />
                Đang hoạt động
              </label>
            </div>

            <button
              type="submit"
              disabled={saveMutation.isPending}
              className="btn-press inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[var(--color-primary-hover)] disabled:opacity-60"
            >
              <Plus className="h-4 w-4" />
              {saveMutation.isPending
                ? 'Đang lưu...'
                : editingId
                  ? 'Lưu thay đổi chi nhánh'
                  : 'Thêm chi nhánh'}
            </button>
          </form>
        </section>

        <section className="space-y-4 lg:col-span-7">
          {branchesQuery.isLoading ? (
            <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 text-center text-sm text-[var(--color-ink-muted)]">
              Đang tải danh sách chi nhánh...
            </div>
          ) : branchesQuery.isError ? (
            <div className="rounded-3xl border border-[#9A3412]/20 bg-[#FFF0EB] p-6 text-sm text-[#9A3412]">
              {getApiErrorMessage(branchesQuery.error, 'Không thể tải danh sách chi nhánh.')}
            </div>
          ) : branches.length === 0 ? (
            <div className="rounded-3xl border border-[#12303A]/10 bg-white p-8 text-center text-sm text-[var(--color-ink-muted)]">
              Chưa có chi nhánh nào. Hãy thêm Cơ sở chính (HQ) đầu tiên ở biểu mẫu bên cạnh.
            </div>
          ) : (
            branches.map((branch) => {
              const isConfirmingDelete = confirmDeleteId === branch.id
              return (
                <article
                  key={branch.id}
                  className="card-lift rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-sm"
                >
                  <div className="flex flex-wrap items-start justify-between gap-3">
                    <div className="space-y-1.5">
                      <div className="flex flex-wrap items-center gap-2">
                        <Building2 className="h-4 w-4 text-[var(--color-primary)]" />
                        <h3 className="text-base font-bold text-[var(--color-ink)]">
                          {branch.name}
                        </h3>
                        {branch.isHeadquarters ? (
                          <span className="rounded-full bg-[#12303A] px-2.5 py-0.5 text-xs font-semibold text-[#FFC857]">
                            Cơ sở chính (HQ)
                          </span>
                        ) : (
                          <span className="rounded-full bg-[var(--color-surface)] px-2.5 py-0.5 text-xs font-semibold text-[var(--color-primary)]">
                            Chi nhánh
                          </span>
                        )}
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                            branch.isActive
                              ? 'bg-[#ECFDF5] text-[#047857]'
                              : 'bg-[#F3F6F7] text-[#4A636C]'
                          }`}
                        >
                          {branch.isActive ? 'Đang hoạt động' : 'Tạm ngưng'}
                        </span>
                      </div>

                      <p className="flex items-start gap-1.5 text-sm text-[var(--color-ink-muted)]">
                        <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
                        <span>{branch.address}</span>
                      </p>

                      <div className="flex flex-wrap items-center gap-4 text-xs text-[var(--color-ink-muted)]">
                        <span className="inline-flex items-center gap-1">
                          <Phone className="h-3.5 w-3.5" />
                          {branch.phone}
                        </span>
                        <span>
                          Tọa độ: {branch.latitude.toFixed(5)}, {branch.longitude.toFixed(5)}
                        </span>
                      </div>
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      <button
                        type="button"
                        onClick={() => startEdit(branch)}
                        className="inline-flex items-center gap-1 rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)]"
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Sửa
                      </button>

                      <button
                        type="button"
                        onClick={() => toggleActiveMutation.mutate(branch)}
                        disabled={toggleActiveMutation.isPending}
                        className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[var(--color-ink)] hover:bg-[var(--color-surface-alt)] disabled:opacity-50"
                      >
                        {branch.isActive ? 'Tạm ngưng' : 'Kích hoạt'}
                      </button>

                      {isConfirmingDelete ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => deleteMutation.mutate(branch.id)}
                            disabled={deleteMutation.isPending}
                            className="rounded-xl bg-[#9A3412] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#7C2D12] disabled:opacity-50"
                          >
                            Xác nhận xóa
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteId(null)}
                            className="rounded-xl border border-[#12303A]/15 px-2.5 py-1.5 text-xs font-semibold text-[var(--color-ink-muted)]"
                          >
                            Hủy
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(branch.id)}
                          className="inline-flex items-center gap-1 rounded-xl border border-[#9A3412]/25 px-3 py-1.5 text-xs font-semibold text-[#9A3412] hover:bg-[#FFF0EB]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Xóa
                        </button>
                      )}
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
