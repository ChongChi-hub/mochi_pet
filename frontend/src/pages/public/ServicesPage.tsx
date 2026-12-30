import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { AlertTriangle, CalendarPlus, ChevronDown, ChevronUp, Clock, Scissors } from 'lucide-react'
import { bookingApi } from '../../lib/bookingApi'
import { MochiMascot } from '../../components/MochiMascot'
import { buildServicesJsonLd, useDocumentMeta } from '../../lib/seo'
import {
  getBookingErrorMessage,
  PRICE_RULE_SPECIES_LABELS,
  SERVICE_TYPE_LABELS,
  type ServiceType,
} from '../../types/booking'
import { formatPriceRange, formatVnd } from '../../types/catalog'

const SERVICE_TABS: Array<{ value: ServiceType | ''; label: string }> = [
  { value: '', label: 'Tất cả dịch vụ' },
  { value: 'SPA', label: SERVICE_TYPE_LABELS.SPA },
  { value: 'GROOMING', label: SERVICE_TYPE_LABELS.GROOMING },
  { value: 'HOTEL', label: SERVICE_TYPE_LABELS.HOTEL },
]

export function ServicesPage() {
  const [typeFilter, setTypeFilter] = useState<ServiceType | ''>('')
  const [expandedServiceId, setExpandedServiceId] = useState<number | null>(null)

  const servicesQuery = useQuery({
    queryKey: ['services', typeFilter],
    queryFn: () => bookingApi.listServices(typeFilter || undefined),
  })

  const detailQuery = useQuery({
    queryKey: ['service', expandedServiceId],
    queryFn: () => bookingApi.getService(expandedServiceId!),
    enabled: Boolean(expandedServiceId),
  })

  const services = servicesQuery.data ?? []
  const servicesJsonLd = useMemo(
    () => (services.length > 0 ? buildServicesJsonLd(services) : null),
    [services],
  )

  useDocumentMeta({
    title: 'Dịch vụ Spa & Chăm sóc Boss — Mochi Pet',
    description:
      'Bảng giá dịch vụ Tắm Spa, Cắt tỉa lông (Grooming) và Lưu trú cho Boss theo cân nặng tại Mochi Pet. Đặt lịch chọn chuyên viên Groomer giữ chỗ cọc 30% cho Sen.',
    robots: 'index, follow',
    canonicalPath: '/services',
    jsonLd: servicesJsonLd,
  })

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <MochiMascot variant="bath" className="float-gentle hidden h-14 w-12 shrink-0 sm:block" />
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white sm:hidden">
            <Scissors className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">
              Dịch vụ Spa &amp; Chăm sóc Boss
            </h1>
            <p className="mt-1 text-sm text-[#4A636C]">
              Bảng giá minh bạch theo loài và cân nặng. Đặt lịch trực tuyến giữ ca Groomer riêng
              với tiền cọc 30%.
            </p>
          </div>
        </div>

        <Link
          to="/bookings/new"
          className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
        >
          <CalendarPlus className="h-4 w-4" />
          <span>Đặt lịch Spa ngay</span>
        </Link>
      </div>

      {/* Type filter tabs */}
      <div className="flex flex-wrap gap-2">
        {SERVICE_TABS.map((tab) => {
          const active = typeFilter === tab.value
          return (
            <button
              key={tab.label}
              type="button"
              onClick={() => setTypeFilter(tab.value)}
              className={`rounded-xl px-3.5 py-2 text-xs font-semibold transition-colors ${
                active
                  ? 'bg-[var(--color-primary)] text-white'
                  : 'border border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[var(--color-surface)]'
              }`}
            >
              {tab.label}
            </button>
          )
        })}
      </div>

      {servicesQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách dịch vụ Spa...
        </div>
      ) : servicesQuery.isError ? (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{getBookingErrorMessage(servicesQuery.error, 'Không thể tải danh sách dịch vụ.')}</span>
        </div>
      ) : services.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          Hiện chưa có dịch vụ nào thuộc nhóm này.
        </div>
      ) : (
        <div className="grid gap-5 md:grid-cols-2">
          {services.map((svc) => {
            const isExpanded = expandedServiceId === svc.id
            const rules =
              isExpanded && detailQuery.data?.id === svc.id ? detailQuery.data.priceRules : []
            return (
              <article
                key={svc.id}
                className="card-lift flex flex-col justify-between rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4"
              >
                <div className="space-y-3">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="rounded-full bg-[var(--color-surface)] px-3 py-1 text-[11px] font-bold text-[var(--color-primary)]">
                      {SERVICE_TYPE_LABELS[svc.type]}
                    </span>
                    {svc.minDurationMinutes != null && (
                      <span className="inline-flex items-center gap-1 text-xs font-semibold text-[#4A636C]">
                        <Clock className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                        Từ {svc.minDurationMinutes} phút
                      </span>
                    )}
                  </div>

                  <div>
                    <h2 className="text-lg font-bold text-[#12303A]">{svc.name}</h2>
                    {svc.description && (
                      <p className="mt-1 text-sm leading-relaxed text-[#4A636C]">
                        {svc.description}
                      </p>
                    )}
                  </div>

                  <div className="rounded-2xl bg-[#FAFCFC] p-3.5">
                    <span className="text-xs text-[#4A636C]">Khoảng giá tham khảo</span>
                    <p className="text-base font-bold text-[var(--color-primary)]">
                      {formatPriceRange(svc.minPrice, svc.maxPrice)}
                    </p>
                    <p className="mt-0.5 text-[11px] text-[#4A636C]">
                      {svc.priceRulesCount} mức giá theo loài &amp; cân nặng
                    </p>
                  </div>

                  {isExpanded && (
                    <div className="rounded-2xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-3.5 space-y-2">
                      <h3 className="text-xs font-bold text-[#12303A]">Bảng giá chi tiết</h3>
                      {detailQuery.isLoading ? (
                        <p className="text-xs text-[#4A636C]">Đang tải bảng giá...</p>
                      ) : rules.length === 0 ? (
                        <p className="text-xs text-[#4A636C]">Chưa có bậc giá chi tiết.</p>
                      ) : (
                        <div className="divide-y divide-[#12303A]/10 text-xs">
                          {rules.map((r) => (
                            <div
                              key={r.id}
                              className="flex items-center justify-between gap-2 py-1.5"
                            >
                              <span className="text-[#12303A]">
                                <strong>{PRICE_RULE_SPECIES_LABELS[r.species]}</strong> ·{' '}
                                {r.minWeightKg} – {r.maxWeightKg} kg ({r.durationMinutes} phút)
                              </span>
                              <span className="font-bold text-[var(--color-primary)]">
                                {formatVnd(r.price)}
                              </span>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                  )}
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() =>
                      setExpandedServiceId((prev) => (prev === svc.id ? null : svc.id))
                    }
                    className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                  >
                    {isExpanded ? (
                      <>
                        <ChevronUp className="h-4 w-4" />
                        <span>Thu gọn bảng giá</span>
                      </>
                    ) : (
                      <>
                        <ChevronDown className="h-4 w-4" />
                        <span>Xem bảng giá chi tiết</span>
                      </>
                    )}
                  </button>

                  <Link
                    to={`/bookings/new?serviceId=${svc.id}`}
                    className="btn-press inline-flex h-10 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                  >
                    Đặt lịch ngay
                  </Link>
                </div>
              </article>
            )
          })}
        </div>
      )}
    </div>
  )
}
