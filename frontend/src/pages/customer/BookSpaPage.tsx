import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  Calendar,
  Clock,
  CreditCard,
  PawPrint,
  Sparkles,
  UserCheck,
} from 'lucide-react'
import { browserNavigation } from '../../lib/api'
import { bookingApi } from '../../lib/bookingApi'
import { paymentApi } from '../../lib/paymentApi'
import { petApi } from '../../lib/petApi'
import { MEMBERSHIP_TIER_LABELS } from '../../types/auth'
import {
  getBookingErrorMessage,
  getTodayDateStr,
  SERVICE_TYPE_LABELS,
  type AvailabilitySlot,
} from '../../types/booking'
import { formatVnd } from '../../types/catalog'
import { SPECIES_LABELS } from '../../types/pet'

export function BookSpaPage() {
  const [searchParams] = useSearchParams()
  const queryClient = useQueryClient()
  const requestedServiceId = Number(searchParams.get('serviceId') ?? '') || null

  const servicesQuery = useQuery({
    queryKey: ['services'],
    queryFn: () => bookingApi.listServices(),
  })

  const petsQuery = useQuery({
    queryKey: ['pets'],
    queryFn: petApi.listPets,
  })

  const services = servicesQuery.data ?? []
  const pets = petsQuery.data ?? []

  const [selectedServiceId, setSelectedServiceId] = useState<number | null>(requestedServiceId)
  const [selectedPetId, setSelectedPetId] = useState<number | null>(null)
  const [date, setDate] = useState<string>(() => getTodayDateStr())
  const [filterGroomerId, setFilterGroomerId] = useState<number | ''>('')
  const [selectedSlotStart, setSelectedSlotStart] = useState<string>('')
  const [chosenGroomerId, setChosenGroomerId] = useState<number | ''>('')
  const [note, setNote] = useState('')
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [createdFallbackCode, setCreatedFallbackCode] = useState<string | null>(null)
  const [redirecting, setRedirecting] = useState(false)

  useEffect(() => {
    if (requestedServiceId) {
      setSelectedServiceId(requestedServiceId)
    }
  }, [requestedServiceId])

  useEffect(() => {
    if (services.length === 0) return
    if (!selectedServiceId || !services.some((s) => s.id === selectedServiceId)) {
      setSelectedServiceId(services[0].id)
    }
  }, [services, selectedServiceId])

  useEffect(() => {
    if (pets.length === 0) return
    if (!selectedPetId || !pets.some((p) => p.id === selectedPetId)) {
      setSelectedPetId(pets[0].id)
    }
  }, [pets, selectedPetId])

  const selectedPet = useMemo(
    () => pets.find((p) => p.id === selectedPetId) ?? null,
    [pets, selectedPetId],
  )
  const petHasValidWeight = Boolean(selectedPet && selectedPet.weightKg != null && selectedPet.weightKg > 0)

  const hasValidService = Boolean(
    selectedServiceId && services.some((s) => s.id === selectedServiceId),
  )

  const quoteQuery = useQuery({
    queryKey: ['services', selectedServiceId, 'quote', selectedPetId],
    queryFn: () => bookingApi.quoteService(selectedServiceId!, selectedPetId!),
    enabled: Boolean(hasValidService && selectedPetId && petHasValidWeight),
  })

  const availabilityQuery = useQuery({
    queryKey: [
      'bookings',
      'availability',
      {
        serviceId: selectedServiceId,
        date,
        petId: selectedPetId,
        groomerId: filterGroomerId || undefined,
      },
    ],
    queryFn: () =>
      bookingApi.getAvailability({
        serviceId: selectedServiceId!,
        date,
        petId: selectedPetId || undefined,
        groomerId: filterGroomerId ? Number(filterGroomerId) : undefined,
      }),
    enabled: Boolean(hasValidService && date && (!selectedPet || petHasValidWeight)),
  })

  const slots = availabilityQuery.data?.slots ?? []
  const backendGroomers = availabilityQuery.data?.groomers ?? []

  const dayGroomerOptions = useMemo(() => {
    const map = new Map<number, string>()
    for (const groomer of backendGroomers) {
      map.set(groomer.id, groomer.fullName)
    }
    for (const slot of slots) {
      for (const groomer of slot.availableGroomers) {
        map.set(groomer.id, groomer.fullName)
      }
    }
    return Array.from(map.entries()).map(([id, fullName]) => ({ id, fullName }))
  }, [backendGroomers, slots])

  const selectedSlot: AvailabilitySlot | null = useMemo(
    () => slots.find((s) => s.startTime === selectedSlotStart) ?? null,
    [slots, selectedSlotStart],
  )

  useEffect(() => {
    setSelectedSlotStart('')
    setChosenGroomerId('')
    setCreatedFallbackCode(null)
    setSubmitError(null)
  }, [selectedServiceId, selectedPetId, date, filterGroomerId])

  const redirectToPayos = async (bookingCode: string) => {
    try {
      setRedirecting(true)
      const payos = await paymentApi.createPayosPayment({ bookingCode })
      browserNavigation.assign(payos.checkoutUrl)
    } catch (payosErr) {
      setRedirecting(false)
      setCreatedFallbackCode(bookingCode)
      setSubmitError(
        getBookingErrorMessage(
          payosErr,
          'Không thể tạo liên kết thanh toán PayOS. Vui lòng thử lại.',
        ),
      )
    }
  }

  const createMutation = useMutation({
    mutationFn: async () => {
      if (createdFallbackCode) {
        await redirectToPayos(createdFallbackCode)
        return
      }

      if (!selectedServiceId || !selectedPetId || !selectedSlot) {
        throw new Error('Vui lòng chọn dịch vụ, thú cưng và khung giờ phù hợp.')
      }
      const effectiveGroomerId =
        chosenGroomerId !== ''
          ? Number(chosenGroomerId)
          : filterGroomerId !== ''
            ? Number(filterGroomerId)
            : undefined

      const created = await bookingApi.createBooking({
        petId: selectedPetId,
        serviceId: selectedServiceId,
        startTime: selectedSlot.startTime,
        groomerId: effectiveGroomerId,
        note: note.trim() || undefined,
      })

      queryClient.invalidateQueries({ queryKey: ['bookings'] })

      await redirectToPayos(created.code)
    },
    onError: (err) => {
      setRedirecting(false)
      setSubmitError(
        getBookingErrorMessage(
          err,
          'Không thể tạo lịch hẹn Spa. Vui lòng kiểm tra thông tin và thử lại.',
        ),
      )
      setSelectedSlotStart('')
      availabilityQuery.refetch()
    },
  })

  if (servicesQuery.isLoading || petsQuery.isLoading) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-12 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang chuẩn bị thông tin đặt lịch Spa...
        </div>
      </div>
    )
  }

  if (servicesQuery.isError || petsQuery.isError) {
    return (
      <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>
            {getBookingErrorMessage(
              servicesQuery.error ?? petsQuery.error,
              'Không thể tải danh sách dịch vụ hoặc thú cưng.',
            )}
          </span>
        </div>
      </div>
    )
  }

  if (pets.length === 0) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center shadow-xs">
          <PawPrint className="mx-auto h-12 w-12 text-[var(--color-primary)] opacity-75" />
          <h1 className="mt-4 text-2xl font-bold text-[#12303A]">Bạn chưa có hồ sơ thú cưng</h1>
          <p className="mt-2 text-sm text-[#4A636C]">
            Hệ thống cần thông tin loài và cân nặng của thú cưng để tính báo giá và thời lượng
            chăm sóc chính xác.
          </p>
          <Link
            to="/pets"
            className="btn-press mt-6 inline-flex h-11 items-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white"
          >
            Thêm thú cưng mới
          </Link>
        </div>
      </div>
    )
  }

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setSubmitError(null)
    createMutation.mutate()
  }

  const quote = quoteQuery.data ?? null

  return (
    <div className="mx-auto max-w-6xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <Link
        to="/services"
        className="inline-flex items-center gap-2 text-sm font-semibold text-[#4A636C] hover:text-[var(--color-primary)]"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại bảng dịch vụ Spa
      </Link>

      <div>
        <h1 className="text-2xl font-bold text-[#12303A] sm:text-3xl">Đặt lịch Spa &amp; Chăm sóc</h1>
        <p className="mt-1 text-sm text-[#4A636C]">
          Chọn thú cưng, ngày hẹn và khung giờ còn trống. Đặt cọc trước 30% qua PayOS (VietQR) để
          giữ chỗ với Groomer.
        </p>
      </div>

      {createdFallbackCode && (
        <div
          role="status"
          className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/30 bg-[var(--color-surface)] p-4 text-sm text-[#12303A]"
        >
          <span>
            Lịch hẹn <strong className="font-mono">{createdFallbackCode}</strong> đã được giữ chỗ
            trong 15 phút, nhưng chưa thể mở cổng thanh toán PayOS ngay lúc này.
          </span>
          <Link
            to={`/bookings/${createdFallbackCode}`}
            className="btn-press inline-flex h-9 items-center rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
          >
            Xem chi tiết lịch hẹn
          </Link>
        </div>
      )}

      {submitError && (
        <div
          role="alert"
          className="flex items-start gap-2.5 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
          <span>{submitError}</span>
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid gap-8 lg:grid-cols-12">
        <div className="space-y-6 lg:col-span-7">
          {/* Step 1: Service & Pet */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <Sparkles className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">1. Dịch vụ &amp; Thú cưng</h2>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="booking-service"
                  className="mb-1.5 block text-xs font-bold text-[#12303A]"
                >
                  Dịch vụ Spa
                </label>
                <select
                  id="booking-service"
                  value={selectedServiceId ?? ''}
                  onChange={(e) => setSelectedServiceId(Number(e.target.value))}
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  {services.map((svc) => (
                    <option key={svc.id} value={svc.id}>
                      {svc.name} ({SERVICE_TYPE_LABELS[svc.type]})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label
                  htmlFor="booking-pet"
                  className="mb-1.5 block text-xs font-bold text-[#12303A]"
                >
                  Thú cưng tham gia
                </label>
                <select
                  id="booking-pet"
                  value={selectedPetId ?? ''}
                  onChange={(e) => setSelectedPetId(Number(e.target.value))}
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  {pets.map((pet) => (
                    <option key={pet.id} value={pet.id}>
                      {pet.name} ({SPECIES_LABELS[pet.species]}
                      {pet.weightKg != null ? ` · ${pet.weightKg} kg` : ' · Chưa có cân nặng'})
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {selectedPet && !petHasValidWeight && (
              <div
                role="alert"
                className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-xs font-medium text-[#9A3412]"
              >
                <span>
                  Thú cưng <strong>{selectedPet.name}</strong> chưa có cân nặng. Vui lòng cập nhật
                  cân nặng để nhận báo giá và đặt lịch.
                </span>
                <Link
                  to={`/pets/${selectedPet.id}`}
                  className="inline-flex h-8 items-center rounded-lg bg-[#9A3412] px-3 text-xs font-semibold text-white"
                >
                  Cập nhật hồ sơ thú cưng
                </Link>
              </div>
            )}
          </section>

          {/* Step 2: Date, Groomer, Slot */}
          <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-4">
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <Calendar className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">2. Chọn ngày &amp; khung giờ</h2>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="booking-date"
                  className="mb-1.5 block text-xs font-bold text-[#12303A]"
                >
                  Ngày hẹn
                </label>
                <input
                  id="booking-date"
                  type="date"
                  value={date}
                  min={getTodayDateStr()}
                  onChange={(e) => setDate(e.target.value)}
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 px-3 text-sm"
                />
              </div>

              <div>
                <label
                  htmlFor="booking-filter-groomer"
                  className="mb-1.5 block text-xs font-bold text-[#12303A]"
                >
                  Lọc Groomer ưu tiên (tùy chọn)
                </label>
                <select
                  id="booking-filter-groomer"
                  value={filterGroomerId}
                  onChange={(e) =>
                    setFilterGroomerId(e.target.value ? Number(e.target.value) : '')
                  }
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  <option value="">Tất cả Groomer</option>
                  {dayGroomerOptions.map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.fullName}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            {!petHasValidWeight ? (
              <p className="text-xs text-[#4A636C]">
                Vui lòng chọn thú cưng có cân nặng để xem khung giờ phù hợp.
              </p>
            ) : availabilityQuery.isLoading ? (
              <div className="rounded-2xl bg-[var(--color-surface-alt)] p-6 text-center text-xs font-semibold text-[#4A636C]">
                Đang kiểm tra lịch trống của các Groomer...
              </div>
            ) : availabilityQuery.isError ? (
              <div
                role="alert"
                className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-3 text-xs text-[#9A3412]"
              >
                {getBookingErrorMessage(
                  availabilityQuery.error,
                  'Không thể tải danh sách khung giờ trống.',
                )}
              </div>
            ) : slots.length === 0 ? (
              <div className="rounded-2xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-6 text-center text-xs font-semibold text-[#4A636C]">
                {filterGroomerId !== ''
                  ? "Groomer đã chọn chưa có ca làm hoặc không còn khung giờ trống trong ngày này. Vui lòng chọn ngày khác hoặc chọn 'Tất cả Groomer'."
                  : 'Không còn khung giờ trống trong ngày này. Vui lòng chọn ngày khác.'}
              </div>
            ) : (
              <div className="space-y-3">
                <p className="text-xs font-bold text-[#12303A]">
                  Khung giờ còn trống ({slots.length})
                </p>
                <div className="grid grid-cols-2 gap-2.5 sm:grid-cols-3">
                  {slots.map((slot) => {
                    const active = selectedSlotStart === slot.startTime
                    return (
                      <button
                        key={slot.startTime}
                        type="button"
                        aria-pressed={active}
                        onClick={() => {
                          setSelectedSlotStart(slot.startTime)
                          setChosenGroomerId('')
                          setCreatedFallbackCode(null)
                          setSubmitError(null)
                        }}
                        className={`rounded-2xl border px-3 py-2.5 text-left text-xs transition-colors ${
                          active
                            ? 'border-[var(--color-primary)] bg-[var(--color-surface)] text-[#12303A] ring-1 ring-[var(--color-primary)]'
                            : 'border-[#12303A]/15 bg-white text-[#12303A] hover:bg-[#FAFCFC]'
                        }`}
                      >
                        <div className="font-bold">{slot.label}</div>
                        <div className="mt-0.5 text-[11px] text-[#4A636C]">
                          {slot.availableGroomers.length} Groomer sẵn sàng
                        </div>
                      </button>
                    )
                  })}
                </div>
              </div>
            )}

            {selectedSlot && selectedSlot.availableGroomers.length > 0 && (
              <div className="rounded-2xl border border-[#12303A]/10 bg-[#FAFCFC] p-4 space-y-2">
                <label
                  htmlFor="booking-slot-groomer"
                  className="flex items-center gap-1.5 text-xs font-bold text-[#12303A]"
                >
                  <UserCheck className="h-4 w-4 text-[var(--color-primary)]" />
                  <span>Chọn Groomer cho khung giờ {selectedSlot.label}</span>
                </label>
                <select
                  id="booking-slot-groomer"
                  value={chosenGroomerId}
                  onChange={(e) =>
                    setChosenGroomerId(e.target.value ? Number(e.target.value) : '')
                  }
                  className="h-10 w-full rounded-xl border border-[#12303A]/18 bg-white px-3 text-sm"
                >
                  <option value="">Tự động phân công Groomer phù hợp</option>
                  {selectedSlot.availableGroomers.map((g) => (
                    <option key={g.id} value={g.id}>
                      {g.fullName}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div>
              <label
                htmlFor="booking-note"
                className="mb-1.5 block text-xs font-bold text-[#12303A]"
              >
                Ghi chú cho Groomer (tùy chọn)
              </label>
              <textarea
                id="booking-note"
                rows={2}
                maxLength={1000}
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="VD: Bé hơi nhát tiếng máy sấy, ưu tiên cắt gọn quanh mắt..."
                className="w-full rounded-xl border border-[#12303A]/18 p-3 text-sm"
              />
            </div>
          </section>
        </div>

        {/* Summary & Quote */}
        <aside className="lg:col-span-5">
          <div className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-xs space-y-5">
            <div className="flex items-center gap-2 border-b border-[#12303A]/10 pb-3">
              <CreditCard className="h-5 w-5 text-[var(--color-primary)]" />
              <h2 className="text-lg font-bold text-[#12303A]">Báo giá &amp; Đặt cọc 30%</h2>
            </div>

            {!petHasValidWeight ? (
              <p className="text-xs text-[#4A636C]">
                Vui lòng cập nhật cân nặng thú cưng để hệ thống tính báo giá chính xác.
              </p>
            ) : quoteQuery.isLoading ? (
              <p className="text-xs text-[#4A636C]">Đang tính báo giá theo cân nặng thú cưng...</p>
            ) : quoteQuery.isError ? (
              <div role="alert" className="rounded-xl bg-[#FFF0EB] p-3 text-xs text-[#9A3412]">
                {getBookingErrorMessage(
                  quoteQuery.error,
                  'Chưa có bảng giá phù hợp cho loài và cân nặng của thú cưng.',
                )}
              </div>
            ) : quote ? (
              <div aria-live="polite" className="space-y-3 text-sm">
                <div className="rounded-2xl bg-[#FAFCFC] p-3.5 text-xs space-y-1">
                  <p className="font-bold text-[#12303A]">{quote.serviceName}</p>
                  <p className="text-[#4A636C]">
                    Bé {quote.petName} ({SPECIES_LABELS[quote.petSpecies]} · {quote.petWeightKg}{' '}
                    kg)
                  </p>
                  <p className="inline-flex items-center gap-1 text-[#4A636C]">
                    <Clock className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                    Thời lượng dự kiến: <strong>{quote.durationMinutes} phút</strong>
                  </p>
                </div>

                {(quote.memberDiscount ?? 0) > 0 && quote.originalPrice != null && (
                  <>
                    <div className="flex justify-between text-[#4A636C]">
                      <span>Giá dịch vụ gốc</span>
                      <span className="font-semibold text-[#12303A]">
                        {formatVnd(quote.originalPrice)}
                      </span>
                    </div>
                    <div className="flex justify-between text-[#0B6B6A]">
                      <span>
                        Ưu đãi thành viên{' '}
                        {quote.memberTier ? MEMBERSHIP_TIER_LABELS[quote.memberTier] : ''} (-
                        {quote.memberDiscountPercent ?? 0}%)
                      </span>
                      <span className="font-semibold">
                        -{formatVnd(quote.memberDiscount ?? 0)}
                      </span>
                    </div>
                  </>
                )}
                <div className="flex justify-between text-[#4A636C]">
                  <span>Tổng chi phí dịch vụ</span>
                  <span className="font-bold text-[#12303A]">{formatVnd(quote.price)}</span>
                </div>
                <div className="flex justify-between text-[#4A636C]">
                  <span>Tiền cọc thanh toán ngay (30%)</span>
                  <span className="font-bold text-[var(--color-primary)]">
                    {formatVnd(quote.depositAmount)}
                  </span>
                </div>
                <div className="flex justify-between border-t border-[#12303A]/10 pt-3 text-xs text-[#4A636C]">
                  <span>Thanh toán còn lại tại quầy (70%)</span>
                  <span className="font-semibold text-[#12303A]">
                    {formatVnd(quote.balanceAmount)}
                  </span>
                </div>
              </div>
            ) : null}

            <div className="rounded-2xl bg-[var(--color-surface-alt)] p-3.5 text-xs leading-relaxed text-[#4A636C]">
              Sau khi bấm đặt lịch, khung giờ được giữ trong <strong>15 phút</strong> để bạn hoàn
              tất thanh toán cọc 30% qua PayOS (VietQR).
            </div>

            <button
              type="submit"
              disabled={
                createMutation.isPending ||
                redirecting ||
                (!createdFallbackCode && (!quote || !selectedSlot || !petHasValidWeight))
              }
              className="btn-press inline-flex h-11 w-full items-center justify-center rounded-xl bg-[var(--color-primary)] px-6 text-sm font-semibold text-white disabled:opacity-50"
            >
              {createMutation.isPending || redirecting
                ? createdFallbackCode
                  ? 'Đang mở cổng thanh toán PayOS...'
                  : 'Đang giữ chỗ & chuyển hướng PayOS...'
                : createdFallbackCode
                  ? 'Thử lại thanh toán cọc PayOS'
                  : 'Đặt lịch & Thanh toán cọc PayOS (30%)'}
            </button>
          </div>
        </aside>
      </form>
    </div>
  )
}
