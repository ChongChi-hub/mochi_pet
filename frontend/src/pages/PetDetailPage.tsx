import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowLeft,
  BellRing,
  Calendar,
  Camera,
  Cat,
  Dog,
  ExternalLink,
  PawPrint,
  Pencil,
  Plus,
  Syringe,
  Trash2,
  Upload,
} from 'lucide-react'
import { getApiErrorMessage } from '../lib/api'
import { petApi } from '../lib/petApi'
import { uploadApi } from '../lib/uploadApi'
import { formatDateTimeVi } from '../types/commerce'
import {
  ALLERGEN_LABELS,
  COAT_LABELS,
  GENDER_LABELS,
  SCHEDULED_REMINDER_CHANNEL_LABELS,
  SCHEDULED_REMINDER_STATUS_LABELS,
  SPECIES_LABELS,
  VACCINATION_TYPE_LABELS,
  type PetReminderResponse,
  type PetSpecies,
  type ReminderStatus,
  type ScheduledReminderStatus,
  type VaccinationRequest,
  type VaccinationResponse,
  type VaccinationSource,
  type VaccinationType,
} from '../types/pet'

interface VaccinationFormState {
  vaccineName: string
  type: VaccinationType
  vaccinatedAt: string
  nextDueAt: string
  imageUrl: string
  source: VaccinationSource
  note: string
}

const EMPTY_VACCINATION_FORM: VaccinationFormState = {
  vaccineName: '',
  type: 'VACCINE',
  vaccinatedAt: '',
  nextDueAt: '',
  imageUrl: '',
  source: 'MANUAL',
  note: '',
}

const REMINDER_BADGE_MAP: Record<
  ReminderStatus,
  { label: string; badgeClass: string; cardClass: string }
> = {
  OVERDUE: {
    label: 'Quá hạn',
    badgeClass: 'bg-[#D64026] text-white',
    cardClass: 'border-[#FF7A59]/40 bg-[#FFF2EE]',
  },
  DUE_SOON: {
    label: 'Sắp đến hạn',
    badgeClass: 'bg-[var(--color-badge)] text-[#12303A]',
    cardClass: 'border-[#FFC857]/60 bg-[#FFFBEB]',
  },
  UPCOMING: {
    label: 'Sắp tới',
    badgeClass: 'bg-[var(--color-surface)] text-[var(--color-primary)]',
    cardClass: 'border-[#0E7C7B]/20 bg-[#F4FAF9]',
  },
}

const SCHEDULED_REMINDER_STATUS_CLASSES: Record<ScheduledReminderStatus, string> = {
  PENDING: 'bg-[#E6F4F3] text-[#0E7C7B]',
  SENT: 'bg-[#ECFDF5] text-[#047857]',
  FAILED: 'bg-[#FFF0EB] text-[#9A3412]',
  CANCELLED: 'bg-[#F3F6F7] text-[#4A636C]',
}

function SpeciesAvatarPlaceholder({ species }: { species: PetSpecies }) {
  if (species === 'DOG') {
    return <Dog className="h-9 w-9" />
  }
  if (species === 'CAT') {
    return <Cat className="h-9 w-9" />
  }
  return <PawPrint className="h-9 w-9" />
}

function formatDaysRemaining(reminder: PetReminderResponse): string {
  if (reminder.daysRemaining < 0) {
    return `Quá ${Math.abs(reminder.daysRemaining)} ngày`
  }
  if (reminder.daysRemaining === 0) {
    return 'Đến hạn hôm nay'
  }
  return `Còn ${reminder.daysRemaining} ngày`
}

function toVaccinationFormState(item: VaccinationResponse): VaccinationFormState {
  return {
    vaccineName: item.vaccineName,
    type: item.type,
    vaccinatedAt: item.vaccinatedAt,
    nextDueAt: item.nextDueAt ?? '',
    imageUrl: item.imageUrl ?? '',
    source: item.source,
    note: item.note ?? '',
  }
}

/**
 * Pet detail view showing profile metadata, signed avatar upload + URL fallback,
 * upcoming preventive reminders, and vaccination/deworming timeline CRUD.
 */
export function PetDetailPage() {
  const { id } = useParams<{ id: string }>()
  const queryClient = useQueryClient()
  const petId = Number(id)
  const isValidPetId = Number.isInteger(petId) && petId > 0

  const petQuery = useQuery({
    queryKey: ['pets', petId],
    queryFn: () => petApi.getPet(petId),
    enabled: isValidPetId,
  })

  const vaccinationsQuery = useQuery({
    queryKey: ['pets', petId, 'vaccinations'],
    queryFn: () => petApi.listVaccinations(petId),
    enabled: isValidPetId,
  })

  const remindersQuery = useQuery({
    queryKey: ['pets', petId, 'reminders'],
    queryFn: () => petApi.listReminders(petId),
    enabled: isValidPetId,
  })

  // Avatar state
  const [avatarUrlInput, setAvatarUrlInput] = useState('')
  const [avatarUploading, setAvatarUploading] = useState(false)
  const [avatarMsg, setAvatarMsg] = useState<string | null>(null)
  const [avatarErr, setAvatarErr] = useState<string | null>(null)

  const updateAvatarMutation = useMutation({
    mutationFn: (url: string) => petApi.updatePetAvatar(petId, url),
    onSuccess: (updatedPet) => {
      queryClient.setQueryData(['pets', petId], updatedPet)
      queryClient.invalidateQueries({ queryKey: ['pets'] })
      setAvatarErr(null)
      setAvatarMsg('Đã cập nhật ảnh đại diện cho thú cưng.')
    },
    onError: (err) => {
      setAvatarMsg(null)
      setAvatarErr(getApiErrorMessage(err, 'Không thể cập nhật ảnh đại diện.'))
    },
  })

  const handleAvatarFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) {
      return
    }
    setAvatarErr(null)
    setAvatarMsg(null)
    setAvatarUploading(true)
    try {
      const secureUrl = await uploadApi.uploadImage(file, 'avatars')
      setAvatarUrlInput(secureUrl)
      await updateAvatarMutation.mutateAsync(secureUrl)
    } catch (err) {
      setAvatarErr(getApiErrorMessage(err, 'Không thể tải ảnh đại diện lên.'))
    } finally {
      setAvatarUploading(false)
    }
  }

  const handleAvatarUrlSubmit = (e: FormEvent) => {
    e.preventDefault()
    setAvatarErr(null)
    setAvatarMsg(null)
    const trimmed = avatarUrlInput.trim()
    if (!trimmed) {
      setAvatarErr('Vui lòng nhập URL ảnh hợp lệ.')
      return
    }
    updateAvatarMutation.mutate(trimmed)
  }

  // Vaccination CRUD state
  const [vaxFormOpen, setVaxFormOpen] = useState(false)
  const [editingVaxId, setEditingVaxId] = useState<number | null>(null)
  const [vaxForm, setVaxForm] = useState<VaccinationFormState>(EMPTY_VACCINATION_FORM)
  const [vaxImageUploading, setVaxImageUploading] = useState(false)
  const [vaxFormErr, setVaxFormErr] = useState<string | null>(null)
  const [vaxDeleteErr, setVaxDeleteErr] = useState<string | null>(null)
  const [vaxStatusMsg, setVaxStatusMsg] = useState<string | null>(null)
  const [confirmDeleteVaxId, setConfirmDeleteVaxId] = useState<number | null>(null)

  const saveVaxMutation = useMutation({
    mutationFn: async ({ vid, payload }: { vid: number | null; payload: VaccinationRequest }) => {
      if (vid !== null) {
        return petApi.updateVaccination(petId, vid, payload)
      }
      return petApi.createVaccination(petId, payload)
    },
    onSuccess: (_, variables) => {
      queryClient.invalidateQueries({ queryKey: ['pets', petId, 'vaccinations'] })
      queryClient.invalidateQueries({ queryKey: ['pets', petId, 'reminders'] })
      setVaxFormOpen(false)
      setEditingVaxId(null)
      setVaxForm(EMPTY_VACCINATION_FORM)
      setVaxFormErr(null)
      setVaxStatusMsg(
        variables.vid !== null
          ? 'Đã cập nhật bản ghi tiêm phòng / tẩy giun.'
          : 'Đã thêm bản ghi tiêm phòng / tẩy giun mới.',
      )
    },
    onError: (err) => {
      setVaxFormErr(getApiErrorMessage(err, 'Không thể lưu lịch sử tiêm phòng.'))
    },
  })

  const deleteVaxMutation = useMutation({
    mutationFn: (vid: number) => petApi.deleteVaccination(petId, vid),
    onMutate: () => {
      setVaxDeleteErr(null)
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pets', petId, 'vaccinations'] })
      queryClient.invalidateQueries({ queryKey: ['pets', petId, 'reminders'] })
      setConfirmDeleteVaxId(null)
      setVaxDeleteErr(null)
      setVaxStatusMsg('Đã xóa bản ghi tiêm phòng.')
    },
    onError: (err) => {
      setVaxStatusMsg(null)
      setVaxDeleteErr(getApiErrorMessage(err, 'Không thể xóa bản ghi tiêm phòng.'))
    },
  })

  const handleVaxImageFileChange = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file) {
      return
    }
    setVaxFormErr(null)
    setVaxImageUploading(true)
    try {
      const secureUrl = await uploadApi.uploadImage(file, 'vaccinations')
      setVaxForm((prev) => ({ ...prev, imageUrl: secureUrl }))
    } catch (err) {
      setVaxFormErr(getApiErrorMessage(err, 'Không thể tải ảnh sổ tiêm lên.'))
    } finally {
      setVaxImageUploading(false)
    }
  }

  const handleVaxSubmit = (e: FormEvent) => {
    e.preventDefault()
    setVaxFormErr(null)

    if (!vaxForm.vaccineName.trim()) {
      setVaxFormErr('Vui lòng nhập tên vắc-xin hoặc thuốc tẩy giun.')
      return
    }
    if (!vaxForm.vaccinatedAt) {
      setVaxFormErr('Vui lòng chọn ngày thực hiện.')
      return
    }
    if (vaxForm.nextDueAt && vaxForm.nextDueAt < vaxForm.vaccinatedAt) {
      setVaxFormErr('Ngày hẹn tiếp theo không được trước ngày thực hiện.')
      return
    }

    const payload: VaccinationRequest = {
      vaccineName: vaxForm.vaccineName.trim(),
      type: vaxForm.type,
      vaccinatedAt: vaxForm.vaccinatedAt,
      nextDueAt: vaxForm.nextDueAt || undefined,
      imageUrl: vaxForm.imageUrl.trim() || undefined,
      source: vaxForm.source,
      note: vaxForm.note.trim() || undefined,
    }

    saveVaxMutation.mutate({ vid: editingVaxId, payload })
  }

  const openCreateVaxForm = () => {
    setEditingVaxId(null)
    setVaxForm(EMPTY_VACCINATION_FORM)
    setVaxFormErr(null)
    setVaxDeleteErr(null)
    setVaxStatusMsg(null)
    setVaxFormOpen(true)
  }

  const openEditVaxForm = (item: VaccinationResponse) => {
    setEditingVaxId(item.id)
    setVaxForm(toVaccinationFormState(item))
    setVaxFormErr(null)
    setVaxDeleteErr(null)
    setVaxStatusMsg(null)
    setVaxFormOpen(true)
  }

  if (!isValidPetId) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF2EE] p-6 text-sm font-medium text-[#9D2E14]"
        >
          Mã hồ sơ thú cưng không hợp lệ.
        </div>
        <Link
          to="/pets"
          className="mt-4 inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách thú cưng
        </Link>
      </div>
    )
  }

  if (petQuery.isLoading) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
        <div
          role="status"
          className="rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center text-sm font-medium text-[#4A636C]"
        >
          Đang tải hồ sơ thú cưng...
        </div>
      </div>
    )
  }

  if (petQuery.isError || !petQuery.data) {
    return (
      <div className="mx-auto max-w-5xl px-4 py-10 sm:px-6 lg:px-8">
        <Link
          to="/pets"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách thú cưng
        </Link>
        <div
          role="alert"
          className="mt-4 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF2EE] p-6 text-sm font-medium text-[#9D2E14]"
        >
          {getApiErrorMessage(petQuery.error, 'Không thể tải thông tin thú cưng.')}
        </div>
      </div>
    )
  }

  const pet = petQuery.data
  const vaccinations = vaccinationsQuery.data ?? []
  const reminders = remindersQuery.data ?? []

  return (
    <div className="mx-auto max-w-6xl space-y-8 px-4 py-10 sm:px-6 lg:px-8">
      <div>
        <Link
          to="/pets"
          className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--color-primary)] hover:underline"
        >
          <ArrowLeft className="h-4 w-4" />
          <span>Quay lại danh sách thú cưng</span>
        </Link>
      </div>

      {/* Pet Profile Header & Avatar Upload */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="grid gap-8 lg:grid-cols-12">
          <div className="lg:col-span-7">
            <div className="flex flex-wrap items-start gap-4">
              {pet.avatarUrl ? (
                <img
                  src={pet.avatarUrl}
                  alt={`Ảnh đại diện của ${pet.name}`}
                  className="h-20 w-20 rounded-3xl object-cover ring-2 ring-[var(--color-surface)]"
                />
              ) : (
                <span className="inline-flex h-20 w-20 shrink-0 items-center justify-center rounded-3xl bg-[var(--color-surface)] text-[var(--color-primary)]">
                  <SpeciesAvatarPlaceholder species={pet.species} />
                </span>
              )}

              <div>
                <div className="flex flex-wrap items-center gap-2.5">
                  <h1 className="text-3xl font-bold text-[#12303A]">{pet.name}</h1>
                  <span className="rounded-full bg-[var(--color-badge)] px-3 py-0.5 text-xs font-bold text-[#12303A]">
                    {SPECIES_LABELS[pet.species]}
                  </span>
                  {pet.weightKg !== null && (
                    <span className="rounded-full bg-[var(--color-surface)] px-3 py-0.5 text-xs font-bold text-[var(--color-primary)]">
                      {pet.weightKg} kg
                    </span>
                  )}
                </div>
                <p className="mt-1.5 text-sm text-[#4A636C]">
                  {pet.breed ? `Giống: ${pet.breed}` : 'Chưa cập nhật giống'}
                  {pet.gender ? ` · Giới tính: ${GENDER_LABELS[pet.gender]}` : ''}
                  {pet.coatType ? ` · ${COAT_LABELS[pet.coatType]}` : ''}
                  {pet.birthDate ? ` · Ngày sinh: ${pet.birthDate}` : ''}
                </p>
              </div>
            </div>

            {pet.allergenTags.length > 0 && (
              <div className="mt-5">
                <p className="flex items-center gap-1.5 text-xs font-bold uppercase tracking-wide text-[#9D2E14]">
                  <AlertTriangle className="h-3.5 w-3.5" />
                  Thẻ dị ứng thực phẩm
                </p>
                <div className="mt-2 flex flex-wrap gap-2">
                  {pet.allergenTags.map((tag) => (
                    <span
                      key={tag}
                      className="rounded-full bg-[#FFF0EB] px-3 py-1 text-xs font-semibold text-[#B93A1B]"
                    >
                      {ALLERGEN_LABELS[tag] ?? tag}
                    </span>
                  ))}
                </div>
              </div>
            )}

            {(pet.allergies || pet.healthNotes) && (
              <div className="mt-5 grid gap-3 sm:grid-cols-2">
                {pet.allergies && (
                  <div className="rounded-2xl bg-[#FFF7F5] p-3.5 text-xs text-[#12303A]">
                    <p className="font-bold text-[#9D2E14]">Chi tiết dị ứng khác</p>
                    <p className="mt-1 text-[#4A636C]">{pet.allergies}</p>
                  </div>
                )}
                {pet.healthNotes && (
                  <div className="rounded-2xl bg-[#F4FAF9] p-3.5 text-xs text-[#12303A]">
                    <p className="font-bold text-[var(--color-primary)]">Ghi chú sức khỏe</p>
                    <p className="mt-1 text-[#4A636C]">{pet.healthNotes}</p>
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Avatar Update Box */}
          <div className="rounded-2xl border border-[#12303A]/10 bg-[#F8FBFB] p-5 lg:col-span-5">
            <div className="flex items-center gap-2 text-sm font-bold text-[#12303A]">
              <Camera className="h-4 w-4 text-[var(--color-primary)]" />
              <span>Cập nhật ảnh đại diện</span>
            </div>
            <p className="mt-1 text-xs text-[#4A636C]">
              Hỗ trợ tải trực tiếp lên Cloudinary (JPEG/PNG/WebP tối đa 5MB) hoặc nhập URL HTTPS.
            </p>

            <div className="mt-3">
              <label
                htmlFor="pet-avatar-file"
                className="btn-press inline-flex h-10 cursor-pointer items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
              >
                <Upload className="h-3.5 w-3.5" />
                <span>{avatarUploading ? 'Đang tải ảnh...' : 'Tải ảnh đại diện'}</span>
              </label>
              <input
                id="pet-avatar-file"
                type="file"
                accept="image/jpeg,image/png,image/webp"
                disabled={avatarUploading || updateAvatarMutation.isPending}
                onChange={handleAvatarFileChange}
                className="sr-only"
              />
            </div>

            <form onSubmit={handleAvatarUrlSubmit} className="mt-4 space-y-2">
              <label htmlFor="pet-avatar-url" className="block text-xs font-bold text-[#12303A]">
                Hoặc nhập URL ảnh đại diện (HTTPS)
              </label>
              <div className="flex gap-2">
                <input
                  id="pet-avatar-url"
                  type="url"
                  value={avatarUrlInput}
                  onChange={(e) => setAvatarUrlInput(e.target.value)}
                  placeholder="https://example.com/mochi.jpg"
                  className="min-w-0 flex-1 rounded-xl border border-[#12303A]/15 bg-white px-3 py-2 text-xs text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
                <button
                  type="submit"
                  disabled={updateAvatarMutation.isPending || avatarUploading}
                  className="btn-press rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)] disabled:opacity-60"
                >
                  Lưu URL
                </button>
              </div>
            </form>

            {avatarMsg && (
              <p role="status" className="mt-2.5 text-xs font-semibold text-[var(--color-primary)]">
                {avatarMsg}
              </p>
            )}
            {avatarErr && (
              <p role="alert" className="mt-2.5 text-xs font-semibold text-[#9D2E14]">
                {avatarErr}
              </p>
            )}
          </div>
        </div>
      </section>

      {/* Upcoming Reminders */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex items-center gap-2.5">
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#FFF7E0] text-[#9A6B00]">
            <BellRing className="h-5 w-5" />
          </span>
          <div>
            <h2 className="text-xl font-bold text-[#12303A]">Mốc nhắc sắp tới</h2>
            <p className="text-xs text-[#4A636C]">
              Tổng hợp các mũi tiêm phòng &amp; tẩy giun có ngày hẹn kế tiếp.
            </p>
          </div>
        </div>

        {remindersQuery.isLoading && (
          <p className="mt-4 text-sm text-[#4A636C]">Đang tải lịch nhắc...</p>
        )}

        {remindersQuery.isError && (
          <div
            role="alert"
            className="mt-4 rounded-xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-xs font-medium text-[#9D2E14]"
          >
            {getApiErrorMessage(remindersQuery.error, 'Không thể tải mốc nhắc.')}
          </div>
        )}

        {!remindersQuery.isLoading && !remindersQuery.isError && reminders.length === 0 && (
          <p className="mt-4 rounded-2xl bg-[#F8FBFB] px-4 py-3 text-sm text-[#4A636C]">
            Chưa có mốc nhắc nào sắp tới.
          </p>
        )}

        {!remindersQuery.isLoading && reminders.length > 0 && (
          <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {reminders.map((reminder) => {
              const meta = REMINDER_BADGE_MAP[reminder.status]
              return (
                <div
                  key={reminder.vaccinationId}
                  className={`rounded-2xl border p-4 ${meta.cardClass}`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${meta.badgeClass}`}>
                      {meta.label}
                    </span>
                    <span className="text-xs font-bold text-[#12303A]">
                      {formatDaysRemaining(reminder)}
                    </span>
                  </div>
                  <p className="mt-2.5 text-sm font-bold text-[#12303A]">{reminder.vaccineName}</p>
                  <p className="mt-1 text-xs text-[#4A636C]">
                    {VACCINATION_TYPE_LABELS[reminder.type]} · Hẹn ngày {reminder.nextDueAt}
                  </p>
                  {reminder.scheduledReminders && reminder.scheduledReminders.length > 0 && (
                    <div className="mt-3 space-y-1.5 border-t border-[#12303A]/10 pt-2.5">
                      <p className="text-[11px] font-bold text-[#12303A]">Lịch nhắc tự động</p>
                      <ul className="space-y-1.5">
                        {reminder.scheduledReminders.map((sr) => {
                          const targetTime =
                            sr.status === 'SENT' && sr.sentAt ? sr.sentAt : sr.remindAt
                          return (
                            <li
                              key={sr.id}
                              className="flex flex-wrap items-center justify-between gap-1.5 rounded-xl bg-white/80 px-2.5 py-1.5 text-[11px]"
                            >
                              <div className="flex items-center gap-1.5">
                                <span className="font-semibold text-[#12303A]">
                                  {SCHEDULED_REMINDER_CHANNEL_LABELS[sr.channel]}
                                </span>
                                <span
                                  className={`rounded-full px-2 py-0.5 text-[10px] font-bold ${SCHEDULED_REMINDER_STATUS_CLASSES[sr.status]}`}
                                >
                                  {SCHEDULED_REMINDER_STATUS_LABELS[sr.status]}
                                </span>
                              </div>
                              <span className="text-[#4A636C]">
                                {formatDateTimeVi(targetTime)}
                              </span>
                            </li>
                          )
                        })}
                      </ul>
                    </div>
                  )}
                </div>
              )
            })}
          </div>
        )}
      </section>

      {/* Vaccination Timeline & CRUD */}
      <section className="rounded-3xl border border-[#12303A]/10 bg-white p-6 shadow-sm sm:p-8">
        <div className="flex flex-col justify-between gap-4 border-b border-[#12303A]/10 pb-5 sm:flex-row sm:items-center">
          <div className="flex items-center gap-2.5">
            <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[var(--color-surface)] text-[var(--color-primary)]">
              <Syringe className="h-5 w-5" />
            </span>
            <div>
              <h2 className="text-xl font-bold text-[#12303A]">
                Lịch sử tiêm phòng &amp; tẩy giun
              </h2>
              <p className="text-xs text-[#4A636C]">
                Theo dõi chi tiết các mũi đã thực hiện, ảnh sổ tiêm và ghi chú bác sĩ.
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={openCreateVaxForm}
            className="btn-press inline-flex h-10 items-center justify-center gap-2 rounded-xl bg-[var(--color-accent)] px-4 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" />
            <span>Thêm mũi tiêm / tẩy giun</span>
          </button>
        </div>

        {vaxStatusMsg && (
          <div
            role="status"
            className="mt-4 rounded-xl border border-[#0E7C7B]/25 bg-[var(--color-surface)] px-4 py-3 text-xs font-semibold text-[#12303A]"
          >
            {vaxStatusMsg}
          </div>
        )}

        {vaxDeleteErr && (
          <div
            role="alert"
            className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-xs font-medium text-[#9D2E14]"
          >
            <span>{vaxDeleteErr}</span>
            <button
              type="button"
              aria-label="Đóng thông báo lỗi"
              onClick={() => setVaxDeleteErr(null)}
              className="rounded-lg border border-[#9D2E14]/25 bg-white px-2.5 py-1 text-[11px] font-semibold text-[#9D2E14]"
            >
              Đóng
            </button>
          </div>
        )}

        {vaxFormOpen && (
          <form
            onSubmit={handleVaxSubmit}
            className="mt-5 space-y-4 rounded-2xl border border-[#0E7C7B]/20 bg-[#F8FBFB] p-5"
          >
            <div className="flex items-center justify-between">
              <h3 className="text-base font-bold text-[#12303A]">
                {editingVaxId !== null ? 'Chỉnh sửa mũi tiêm / tẩy giun' : 'Thêm mũi tiêm / tẩy giun mới'}
              </h3>
              <button
                type="button"
                onClick={() => {
                  setVaxFormOpen(false)
                  setEditingVaxId(null)
                  setVaxFormErr(null)
                }}
                className="text-xs font-semibold text-[#4A636C] hover:text-[#12303A]"
              >
                Đóng
              </button>
            </div>

            {vaxFormErr && (
              <div
                role="alert"
                className="rounded-xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-2.5 text-xs font-medium text-[#9D2E14]"
              >
                {vaxFormErr}
              </div>
            )}

            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <div>
                <label htmlFor="vax-name" className="block text-xs font-bold text-[#12303A]">
                  Tên vắc-xin / thuốc *
                </label>
                <input
                  id="vax-name"
                  type="text"
                  required
                  maxLength={150}
                  value={vaxForm.vaccineName}
                  onChange={(e) =>
                    setVaxForm((prev) => ({ ...prev, vaccineName: e.target.value }))
                  }
                  placeholder="Ví dụ: Vắc-xin 7 bệnh, Drontal"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="vax-type" className="block text-xs font-bold text-[#12303A]">
                  Phân loại *
                </label>
                <select
                  id="vax-type"
                  value={vaxForm.type}
                  onChange={(e) =>
                    setVaxForm((prev) => ({ ...prev, type: e.target.value as VaccinationType }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                >
                  <option value="VACCINE">Tiêm phòng (VACCINE)</option>
                  <option value="DEWORMING">Tẩy giun (DEWORMING)</option>
                </select>
              </div>

              <div>
                <label htmlFor="vax-source" className="block text-xs font-bold text-[#12303A]">
                  Nguồn ghi nhận
                </label>
                <select
                  id="vax-source"
                  value={vaxForm.source}
                  onChange={(e) =>
                    setVaxForm((prev) => ({
                      ...prev,
                      source: e.target.value as VaccinationSource,
                    }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                >
                  <option value="MANUAL">Nhập thủ công (MANUAL)</option>
                  <option value="OCR">Quét sổ tiêm (OCR)</option>
                </select>
              </div>

              <div>
                <label htmlFor="vax-date" className="block text-xs font-bold text-[#12303A]">
                  Ngày thực hiện *
                </label>
                <input
                  id="vax-date"
                  type="date"
                  required
                  value={vaxForm.vaccinatedAt}
                  onChange={(e) =>
                    setVaxForm((prev) => ({ ...prev, vaccinatedAt: e.target.value }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="vax-next-due" className="block text-xs font-bold text-[#12303A]">
                  Ngày hẹn tiếp theo
                </label>
                <input
                  id="vax-next-due"
                  type="date"
                  value={vaxForm.nextDueAt}
                  onChange={(e) =>
                    setVaxForm((prev) => ({ ...prev, nextDueAt: e.target.value }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
                <p className="mt-1 text-[11px] text-[#4A636C]">
                  Để trống để tự tính (+1 năm cho Tiêm phòng, +3 tháng cho Tẩy giun).
                </p>
              </div>

              <div>
                <label htmlFor="vax-image-url" className="block text-xs font-bold text-[#12303A]">
                  Ảnh chứng nhận / sổ tiêm (URL HTTPS)
                </label>
                <input
                  id="vax-image-url"
                  type="url"
                  value={vaxForm.imageUrl}
                  onChange={(e) =>
                    setVaxForm((prev) => ({ ...prev, imageUrl: e.target.value }))
                  }
                  placeholder="https://example.com/so-tiem.jpg"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
                <div className="mt-1.5">
                  <label
                    htmlFor="vax-image-file"
                    className="inline-flex cursor-pointer items-center gap-1.5 text-xs font-semibold text-[var(--color-primary)] hover:underline"
                  >
                    <Upload className="h-3.5 w-3.5" />
                    <span>
                      {vaxImageUploading ? 'Đang tải ảnh sổ tiêm...' : 'Hoặc tải ảnh từ thiết bị'}
                    </span>
                  </label>
                  <input
                    id="vax-image-file"
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    disabled={vaxImageUploading}
                    onChange={handleVaxImageFileChange}
                    className="sr-only"
                  />
                </div>
              </div>
            </div>

            <div>
              <label htmlFor="vax-note" className="block text-xs font-bold text-[#12303A]">
                Ghi chú
              </label>
              <textarea
                id="vax-note"
                rows={2}
                value={vaxForm.note}
                onChange={(e) => setVaxForm((prev) => ({ ...prev, note: e.target.value }))}
                placeholder="Ví dụ: Phòng khám thú y Mochi, bé hợp tác tốt..."
                className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
              />
            </div>

            <div className="flex flex-wrap justify-end gap-2.5">
              <button
                type="button"
                onClick={() => {
                  setVaxFormOpen(false)
                  setEditingVaxId(null)
                  setVaxFormErr(null)
                }}
                className="rounded-xl border border-[#12303A]/15 bg-white px-4 py-2 text-xs font-semibold text-[#12303A]"
              >
                Hủy
              </button>
              <button
                type="submit"
                disabled={saveVaxMutation.isPending || vaxImageUploading}
                className="btn-press rounded-xl bg-[var(--color-primary)] px-5 py-2 text-xs font-semibold text-white disabled:opacity-60"
              >
                {saveVaxMutation.isPending ? 'Đang lưu...' : 'Lưu lịch sử tiêm'}
              </button>
            </div>
          </form>
        )}

        {vaccinationsQuery.isLoading && (
          <p className="mt-6 text-sm text-[#4A636C]">Đang tải lịch sử tiêm phòng...</p>
        )}

        {vaccinationsQuery.isError && (
          <div
            role="alert"
            className="mt-6 rounded-xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-xs font-medium text-[#9D2E14]"
          >
            {getApiErrorMessage(vaccinationsQuery.error, 'Không thể tải lịch sử tiêm phòng.')}
          </div>
        )}

        {!vaccinationsQuery.isLoading &&
          !vaccinationsQuery.isError &&
          vaccinations.length === 0 && (
            <p className="mt-6 rounded-2xl bg-[#F8FBFB] px-4 py-6 text-center text-sm text-[#4A636C]">
              Chưa có lịch sử tiêm phòng hoặc tẩy giun. Hãy thêm mũi đầu tiên để hệ thống nhắc lịch tự động!
            </p>
          )}

        {!vaccinationsQuery.isLoading && vaccinations.length > 0 && (
          <ol className="mt-6 space-y-4 border-l-2 border-[var(--color-surface)] pl-5">
            {vaccinations.map((item) => (
              <li
                key={item.id}
                className="relative rounded-2xl border border-[#12303A]/10 bg-[#FAFDFD] p-4 sm:p-5"
              >
                <span className="absolute -left-[27px] top-5 h-3.5 w-3.5 rounded-full border-2 border-white bg-[var(--color-primary)]" />

                <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-start">
                  <div>
                    <div className="flex flex-wrap items-center gap-2">
                      <h3 className="text-base font-bold text-[#12303A]">{item.vaccineName}</h3>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                          item.type === 'VACCINE'
                            ? 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                            : 'bg-[#FFF0EB] text-[#B93A1B]'
                        }`}
                      >
                        {VACCINATION_TYPE_LABELS[item.type]}
                      </span>
                      <span className="rounded-full bg-white px-2 py-0.5 text-[10px] font-bold text-[#4A636C] ring-1 ring-[#12303A]/10">
                        {item.source}
                      </span>
                    </div>

                    <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[#4A636C]">
                      <span className="inline-flex items-center gap-1">
                        <Calendar className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                        Ngày tiêm: <strong className="text-[#12303A]">{item.vaccinatedAt}</strong>
                      </span>
                      {item.nextDueAt && (
                        <span>
                          Hẹn kế tiếp: <strong className="text-[#12303A]">{item.nextDueAt}</strong>
                        </span>
                      )}
                    </div>

                    {item.note && (
                      <p className="mt-2 text-xs leading-relaxed text-[#4A636C]">{item.note}</p>
                    )}

                    {item.imageUrl && (
                      <a
                        href={item.imageUrl}
                        target="_blank"
                        rel="noreferrer"
                        className="mt-2.5 inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--color-primary)] hover:underline"
                      >
                        <ExternalLink className="h-3.5 w-3.5" />
                        <span>Xem ảnh chứng nhận</span>
                      </a>
                    )}
                  </div>

                  {confirmDeleteVaxId === item.id ? (
                    <div className="flex items-center gap-1.5 rounded-xl bg-[#FFF2EE] p-2 text-xs">
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteVaxId(null)}
                        className="rounded-lg border border-[#12303A]/15 bg-white px-2.5 py-1 font-semibold text-[#12303A]"
                      >
                        Hủy
                      </button>
                      <button
                        type="button"
                        disabled={deleteVaxMutation.isPending}
                        onClick={() => deleteVaxMutation.mutate(item.id)}
                        className="rounded-lg bg-[#D64026] px-2.5 py-1 font-semibold text-white"
                      >
                        Xác nhận xóa
                      </button>
                    </div>
                  ) : (
                    <div className="flex shrink-0 items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => openEditVaxForm(item)}
                        className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#12303A]/15 bg-white px-2.5 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                      >
                        <Pencil className="h-3 w-3" />
                        <span>Sửa</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteVaxId(item.id)}
                        className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#FF7A59]/30 bg-white px-2.5 text-xs font-semibold text-[#B93A1B] hover:bg-[#FFF2EE]"
                      >
                        <Trash2 className="h-3 w-3" />
                        <span>Xóa</span>
                      </button>
                    </div>
                  )}
                </div>
              </li>
            ))}
          </ol>
        )}
      </section>
    </div>
  )
}
