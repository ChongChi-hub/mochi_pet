import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowDownUp,
  Boxes,
  CheckCircle2,
  History,
  Layers,
  PackagePlus,
  Search,
  X,
} from 'lucide-react'
import { adminCatalogApi } from '../../lib/adminCatalogApi'
import { getApiErrorMessage } from '../../lib/api'
import { reportApi } from '../../lib/reportApi'
import {
  formatVnd,
  MOVEMENT_REASON_LABELS,
  type InventoryItemResponse,
} from '../../types/catalog'

const PAGE_SIZE = 20

export function AdminInventoryPage() {
  const queryClient = useQueryClient()

  const [searchText, setSearchText] = useState('')
  const [lowStockOnly, setLowStockOnly] = useState(false)
  const [page, setPage] = useState(0)

  const [actionErr, setActionErr] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)

  const [importItem, setImportItem] = useState<InventoryItemResponse | null>(null)
  const [importQty, setImportQty] = useState('10')
  const [importNote, setImportNote] = useState('')

  const [adjustItem, setAdjustItem] = useState<InventoryItemResponse | null>(null)
  const [adjustDelta, setAdjustDelta] = useState('')
  const [adjustNote, setAdjustNote] = useState('')

  const [historyItem, setHistoryItem] = useState<InventoryItemResponse | null>(null)
  const [historyPage, setHistoryPage] = useState(0)

  const isUsingLowStockReport = lowStockOnly && !searchText.trim()

  const inventoryQuery = useQuery({
    queryKey: isUsingLowStockReport
      ? ['admin', 'reports', 'low-stock', { threshold: 5, page, size: PAGE_SIZE }]
      : ['admin', 'inventory', { lowStockOnly, q: searchText, page }],
    queryFn: () =>
      isUsingLowStockReport
        ? reportApi.getLowStock({ threshold: 5, page, size: PAGE_SIZE })
        : adminCatalogApi.listInventory({
            lowStockThreshold: lowStockOnly ? 5 : undefined,
            q: searchText,
            page,
            size: PAGE_SIZE,
          }),
  })

  const movementsQuery = useQuery({
    queryKey: ['admin', 'inventory', 'movements', historyItem?.variantId, historyPage],
    queryFn: () =>
      adminCatalogApi.listMovements(historyItem!.variantId, historyPage, 15),
    enabled: Boolean(historyItem),
  })

  const invalidateInventory = () => {
    queryClient.invalidateQueries({ queryKey: ['admin', 'inventory'] })
    queryClient.invalidateQueries({ queryKey: ['admin', 'reports', 'low-stock'] })
    queryClient.invalidateQueries({ queryKey: ['admin', 'products'] })
    queryClient.invalidateQueries({ queryKey: ['catalog'] })
  }

  const importMutation = useMutation({
    mutationFn: (payload: Parameters<typeof adminCatalogApi.importStock>[0]) =>
      adminCatalogApi.importStock(payload),
    onSuccess: (updated) => {
      invalidateInventory()
      setActionErr(null)
      setActionMsg(
        `Đã nhập kho SKU ${updated.sku}. Tồn kho hiện tại: ${updated.stockQty}.`,
      )
      setImportItem(null)
      setImportQty('10')
      setImportNote('')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể nhập kho sản phẩm.'))
    },
  })

  const adjustMutation = useMutation({
    mutationFn: (payload: Parameters<typeof adminCatalogApi.adjustStock>[0]) =>
      adminCatalogApi.adjustStock(payload),
    onSuccess: (updated) => {
      invalidateInventory()
      setActionErr(null)
      setActionMsg(
        `Đã điều chỉnh SKU ${updated.sku}. Tồn kho hiện tại: ${updated.stockQty}.`,
      )
      setAdjustItem(null)
      setAdjustDelta('')
      setAdjustNote('')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể điều chỉnh tồn kho.'))
    },
  })

  const handleImportSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!importItem) return
    const qty = Number(importQty)
    if (!Number.isInteger(qty) || qty <= 0) {
      setActionMsg(null)
      setActionErr('Số lượng nhập kho phải là số nguyên lớn hơn 0.')
      return
    }
    importMutation.mutate({
      variantId: importItem.variantId,
      quantity: qty,
      note: importNote.trim() || undefined,
    })
  }

  const handleAdjustSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!adjustItem) return
    const delta = Number(adjustDelta)
    if (!Number.isInteger(delta) || delta === 0) {
      setActionMsg(null)
      setActionErr('Biến động điều chỉnh (delta) phải là số nguyên khác 0.')
      return
    }
    if (!adjustNote.trim()) {
      setActionMsg(null)
      setActionErr('Vui lòng nhập ghi chú lý do điều chỉnh tồn kho.')
      return
    }
    adjustMutation.mutate({
      variantId: adjustItem.variantId,
      delta,
      reason: 'ADJUST',
      note: adjustNote.trim(),
    })
  }

  const items = inventoryQuery.data?.items ?? []
  const meta = inventoryQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  const movements = movementsQuery.data?.items ?? []
  const movementMeta = movementsQuery.data?.meta
  const movementTotalPages = movementMeta
    ? Math.max(1, Math.ceil(movementMeta.total / movementMeta.size))
    : 1

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Boxes className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Quản lý tồn kho &amp; Nhật ký kho</h1>
            <p className="text-sm text-[#4A636C]">
              Theo dõi tồn kho theo SKU, nhập kho, điều chỉnh an toàn (khóa bi quan) và kiểm toán lịch sử biến động.
            </p>
          </div>
        </div>

        <Link
          to="/admin/catalog"
          className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
        >
          <Layers className="h-4 w-4 text-[var(--color-primary)]" />
          Quản lý sản phẩm
        </Link>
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

      {/* Search & Low Stock Filter */}
      <section className="flex flex-wrap items-center justify-between gap-4 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="relative flex-1 min-w-[240px]">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
          <input
            type="search"
            aria-label="Tìm SKU hoặc tên sản phẩm"
            value={searchText}
            onChange={(e) => {
              setSearchText(e.target.value)
              setPage(0)
            }}
            placeholder="Tìm theo mã SKU, tên biến thể hoặc tên sản phẩm..."
            className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
          />
        </div>

        <label className="inline-flex cursor-pointer items-center gap-2 rounded-xl border border-[#12303A]/15 bg-[#FAFCFC] px-3.5 py-2 text-xs font-semibold text-[#12303A]">
          <input
            type="checkbox"
            checked={lowStockOnly}
            onChange={(e) => {
              setLowStockOnly(e.target.checked)
              setPage(0)
            }}
            className="h-4 w-4 accent-[var(--color-accent)]"
          />
          <span>Chỉ hiện sắp hết (&lt;= 5)</span>
        </label>
      </section>

      {/* Import / Adjust Active Forms */}
      {importItem && (
        <section className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-5">
          <h2 className="text-base font-bold text-[#12303A]">
            Nhập kho cho SKU: {importItem.sku} ({importItem.productName} — {importItem.variantName})
          </h2>
          <form onSubmit={handleImportSubmit} className="mt-3 grid gap-3 sm:grid-cols-3">
            <div>
              <label htmlFor="import-qty" className="mb-1 block text-xs font-bold">
                Số lượng nhập (&gt; 0)
              </label>
              <input
                id="import-qty"
                type="number"
                min={1}
                required
                value={importQty}
                onChange={(e) => setImportQty(e.target.value)}
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
              />
            </div>
            <div>
              <label htmlFor="import-note" className="mb-1 block text-xs font-bold">
                Ghi chú nhập hàng
              </label>
              <input
                id="import-note"
                type="text"
                value={importNote}
                onChange={(e) => setImportNote(e.target.value)}
                placeholder="VD: Nhập lô mới từ nhà cung cấp"
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
              />
            </div>
            <div className="flex items-end gap-2">
              <button
                type="submit"
                disabled={importMutation.isPending}
                className="h-10 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
              >
                Xác nhận nhập kho
              </button>
              <button
                type="button"
                onClick={() => setImportItem(null)}
                className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold"
              >
                Hủy
              </button>
            </div>
          </form>
        </section>
      )}

      {adjustItem && (
        <section className="rounded-3xl border border-[#FF7A59]/35 bg-[#FFF7F4] p-5">
          <h2 className="text-base font-bold text-[#12303A]">
            Điều chỉnh tồn kho SKU: {adjustItem.sku} (Hiện có: {adjustItem.stockQty})
          </h2>
          <form onSubmit={handleAdjustSubmit} className="mt-3 grid gap-3 sm:grid-cols-3">
            <div>
              <label htmlFor="adjust-delta" className="mb-1 block text-xs font-bold">
                Biến động (delta ≠ 0, âm để giảm)
              </label>
              <input
                id="adjust-delta"
                type="number"
                required
                value={adjustDelta}
                onChange={(e) => setAdjustDelta(e.target.value)}
                placeholder="VD: -2 hoặc 5"
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
              />
            </div>
            <div>
              <label htmlFor="adjust-note" className="mb-1 block text-xs font-bold">
                Lý do điều chỉnh (bắt buộc)
              </label>
              <input
                id="adjust-note"
                type="text"
                required
                value={adjustNote}
                onChange={(e) => setAdjustNote(e.target.value)}
                placeholder="VD: Kiểm kê thực tế / Hỏng bao bì"
                className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
              />
            </div>
            <div className="flex items-end gap-2">
              <button
                type="submit"
                disabled={adjustMutation.isPending}
                className="h-10 rounded-xl bg-[var(--color-accent)] px-4 text-xs font-semibold text-white"
              >
                Lưu điều chỉnh
              </button>
              <button
                type="button"
                onClick={() => setAdjustItem(null)}
                className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold"
              >
                Hủy
              </button>
            </div>
          </form>
        </section>
      )}

      {/* Inventory Table */}
      {inventoryQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách tồn kho...
        </div>
      ) : inventoryQuery.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          {getApiErrorMessage(inventoryQuery.error, 'Không thể tải dữ liệu tồn kho.')}
        </div>
      ) : items.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          Không có mặt hàng tồn kho nào khớp bộ lọc.
        </div>
      ) : (
        <div className="overflow-x-auto rounded-3xl border border-[#12303A]/10 bg-white">
          <table className="min-w-full divide-y divide-[#12303A]/10 text-left text-sm">
            <caption className="sr-only">Bảng tồn kho sản phẩm theo SKU</caption>
            <thead className="bg-[var(--color-surface-alt)] text-xs font-bold text-[#12303A]">
              <tr>
                <th scope="col" className="px-4 py-3">SKU</th>
                <th scope="col" className="px-4 py-3">Sản phẩm &amp; Biến thể</th>
                <th scope="col" className="px-4 py-3">Trạng thái</th>
                <th scope="col" className="px-4 py-3">Giá bán</th>
                <th scope="col" className="px-4 py-3">Tồn kho</th>
                <th scope="col" className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#12303A]/8">
              {items.map((item) => {
                const isLow = item.stockQty <= 5
                return (
                  <tr key={item.variantId} className="hover:bg-[#FAFCFC]">
                    <td className="px-4 py-3 font-mono text-xs font-bold text-[#12303A]">
                      {item.sku}
                    </td>
                    <td className="px-4 py-3">
                      <div className="font-semibold text-[#12303A]">{item.productName}</div>
                      <div className="text-xs text-[#4A636C]">{item.variantName}</div>
                    </td>
                    <td className="px-4 py-3 text-xs font-bold">
                      <span
                        className={`rounded-full px-2.5 py-0.5 ${
                          item.productStatus === 'ACTIVE'
                            ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                            : 'bg-[#F3F6F7] text-[#4A636C]'
                        }`}
                      >
                        {item.productStatus}
                      </span>
                    </td>
                    <td className="px-4 py-3 font-semibold text-[#12303A]">
                      {formatVnd(item.price)}
                    </td>
                    <td className="px-4 py-3">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-bold ${
                          isLow
                            ? 'bg-[#FFF0EB] text-[#9A3412]'
                            : 'bg-[var(--color-surface)] text-[#0B6B6A]'
                        }`}
                      >
                        {item.stockQty}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <div className="inline-flex flex-wrap justify-end gap-1.5">
                        <button
                          type="button"
                          onClick={() => {
                            setAdjustItem(null)
                            setImportItem(item)
                          }}
                          className="inline-flex h-8 items-center gap-1 rounded-lg bg-[var(--color-surface)] px-2.5 text-xs font-semibold text-[var(--color-primary)]"
                        >
                          <PackagePlus className="h-3.5 w-3.5" />
                          Nhập kho
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setImportItem(null)
                            setAdjustItem(item)
                          }}
                          className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#12303A]/15 px-2.5 text-xs font-semibold text-[#12303A]"
                        >
                          <ArrowDownUp className="h-3.5 w-3.5" />
                          Điều chỉnh
                        </button>
                        <button
                          type="button"
                          onClick={() => {
                            setHistoryItem(item)
                            setHistoryPage(0)
                          }}
                          className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#12303A]/15 px-2.5 text-xs font-semibold text-[#4A636C]"
                        >
                          <History className="h-3.5 w-3.5" />
                          Lịch sử
                        </button>
                      </div>
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-between rounded-2xl border border-[#12303A]/10 bg-white px-4 py-3 text-xs">
          <span>
            Trang {page + 1} / {totalPages} ({meta?.total ?? 0} SKU)
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang sau
            </button>
          </div>
        </div>
      )}

      {/* Movement Audit History Panel */}
      {historyItem && (
        <section className="rounded-3xl border border-[#12303A]/12 bg-white p-6 space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-[#12303A]">
                Lịch sử biến động kho — {historyItem.sku} ({historyItem.productName})
              </h2>
              <p className="text-xs text-[#4A636C]">
                Nhật ký bất biến từ bảng inventory_movements (mới nhất trước).
              </p>
            </div>
            <button
              type="button"
              onClick={() => setHistoryItem(null)}
              className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold"
            >
              Đóng lịch sử
            </button>
          </div>

          {movementsQuery.isLoading ? (
            <p className="text-xs text-[#4A636C]">Đang tải nhật ký biến động...</p>
          ) : movements.length === 0 ? (
            <p className="text-xs text-[#4A636C]">Chưa có biến động kho nào được ghi nhận.</p>
          ) : (
            <div className="overflow-x-auto rounded-2xl border border-[#12303A]/10">
              <table className="min-w-full divide-y divide-[#12303A]/10 text-left text-xs">
                <caption className="sr-only">Nhật ký biến động tồn kho</caption>
                <thead className="bg-[var(--color-surface-alt)] font-bold text-[#12303A]">
                  <tr>
                    <th scope="col" className="px-4 py-2.5">Thời gian</th>
                    <th scope="col" className="px-4 py-2.5">Loại</th>
                    <th scope="col" className="px-4 py-2.5">Biến động</th>
                    <th scope="col" className="px-4 py-2.5">Ghi chú</th>
                    <th scope="col" className="px-4 py-2.5">Người thực hiện (ID)</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#12303A]/8">
                  {movements.map((mv) => (
                    <tr key={mv.id}>
                      <td className="px-4 py-2.5 text-[#4A636C]">
                        {new Date(mv.createdAt).toLocaleString('vi-VN')}
                      </td>
                      <td className="px-4 py-2.5 font-semibold text-[#12303A]">
                        {MOVEMENT_REASON_LABELS[mv.reason] ?? mv.reason}
                      </td>
                      <td
                        className={`px-4 py-2.5 font-mono font-bold ${
                          mv.delta >= 0 ? 'text-[#0B6B6A]' : 'text-[#9A3412]'
                        }`}
                      >
                        {mv.delta > 0 ? `+${mv.delta}` : mv.delta}
                      </td>
                      <td className="px-4 py-2.5 text-[#12303A]">{mv.note || '—'}</td>
                      <td className="px-4 py-2.5 font-mono text-[#4A636C]">
                        {mv.createdBy ?? 'Hệ thống'}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {movementTotalPages > 1 && (
            <div className="flex items-center justify-end gap-2 text-xs">
              <button
                type="button"
                disabled={historyPage === 0}
                onClick={() => setHistoryPage((p) => Math.max(0, p - 1))}
                className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
              >
                Trước
              </button>
              <button
                type="button"
                disabled={historyPage + 1 >= movementTotalPages}
                onClick={() => setHistoryPage((p) => p + 1)}
                className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
              >
                Sau
              </button>
            </div>
          )}
        </section>
      )}
    </div>
  )
}
