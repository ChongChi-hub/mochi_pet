import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  ArrowRight,
  Cat,
  Dog,
  HeartPulse,
  PawPrint,
  Pencil,
  Plus,
  Sparkles,
  Trash2,
} from 'lucide-react'
import { getApiErrorMessage } from '../../lib/api'
import { optimizeCloudinaryImageUrl } from '../../lib/imageUrl'
import { petApi } from '../../lib/petApi'
import {
  ALLERGEN_LABELS,
  ALLERGEN_TAGS,
  COAT_LABELS,
  GENDER_LABELS,
  SPECIES_LABELS,
  type AllergenTag,
  type CoatType,
  type PetGender,
  type PetRequest,
  type PetResponse,
  type PetSpecies,
} from '../../types/pet'

interface PetFormState {
  name: string
  species: PetSpecies
  breed: string
  gender: PetGender | ''
  birthDate: string
  weightKg: string
  coatType: CoatType | ''
  allergenTags: AllergenTag[]
  allergies: string
  healthNotes: string
}

const EMPTY_PET_FORM: PetFormState = {
  name: '',
  species: 'DOG',
  breed: '',
  gender: '',
  birthDate: '',
  weightKg: '',
  coatType: '',
  allergenTags: [],
  allergies: '',
  healthNotes: '',
}

function SpeciesIcon({ species }: { species: PetSpecies }) {
  if (species === 'DOG') {
    return <Dog className="h-6 w-6" />
  }
  if (species === 'CAT') {
    return <Cat className="h-6 w-6" />
  }
  return <PawPrint className="h-6 w-6" />
}

function toFormState(pet: PetResponse): PetFormState {
  return {
    name: pet.name,
    species: pet.species,
    breed: pet.breed ?? '',
    gender: pet.gender ?? '',
    birthDate: pet.birthDate ?? '',
    weightKg: pet.weightKg !== null ? String(pet.weightKg) : '',
    coatType: pet.coatType ?? '',
    allergenTags: [...pet.allergenTags],
    allergies: pet.allergies ?? '',
    healthNotes: pet.healthNotes ?? '',
  }
}

function buildPetPayload(form: PetFormState): PetRequest {
  const weight = Number(form.weightKg)
  return {
    name: form.name.trim(),
    species: form.species,
    breed: form.breed.trim() || undefined,
    gender: form.gender || undefined,
    birthDate: form.birthDate || undefined,
    weightKg: weight,
    coatType: form.coatType || undefined,
    allergenTags: form.allergenTags,
    allergies: form.allergies.trim() || undefined,
    healthNotes: form.healthNotes.trim() || undefined,
  }
}

/**
 * Customer pet directory page supporting creation, editing, allergen tag chips, and soft deletion.
 */
export function PetsPage() {
  const queryClient = useQueryClient()

  const petsQuery = useQuery({
    queryKey: ['pets'],
    queryFn: petApi.listPets,
  })

  const [formOpen, setFormOpen] = useState(false)
  const [editingPetId, setEditingPetId] = useState<number | null>(null)
  const [form, setForm] = useState<PetFormState>(EMPTY_PET_FORM)
  const [formError, setFormError] = useState<string | null>(null)
  const [deleteError, setDeleteError] = useState<string | null>(null)
  const [statusMessage, setStatusMessage] = useState<string | null>(null)
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null)

  const savePetMutation = useMutation({
    mutationFn: async ({ id, payload }: { id: number | null; payload: PetRequest }) => {
      if (id !== null) {
        return petApi.updatePet(id, payload)
      }
      return petApi.createPet(payload)
    },
    onSuccess: (savedPet, variables) => {
      queryClient.invalidateQueries({ queryKey: ['pets'] })
      setFormOpen(false)
      setEditingPetId(null)
      setForm(EMPTY_PET_FORM)
      setFormError(null)
      setStatusMessage(
        variables.id !== null
          ? `Đã cập nhật hồ sơ bé ${savedPet.name}.`
          : `Đã thêm hồ sơ bé ${savedPet.name}.`,
      )
    },
    onError: (err) => {
      setFormError(getApiErrorMessage(err, 'Không thể lưu hồ sơ thú cưng.'))
    },
  })

  const deletePetMutation = useMutation({
    mutationFn: (id: number) => petApi.deletePet(id),
    onMutate: () => {
      setDeleteError(null)
    },
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['pets'] })
      setConfirmDeleteId(null)
      setDeleteError(null)
      setStatusMessage('Đã xóa hồ sơ thú cưng khỏi danh sách.')
    },
    onError: (err) => {
      setStatusMessage(null)
      setDeleteError(getApiErrorMessage(err, 'Không thể xóa hồ sơ thú cưng.'))
    },
  })

  const openCreateForm = () => {
    setEditingPetId(null)
    setForm(EMPTY_PET_FORM)
    setFormError(null)
    setDeleteError(null)
    setStatusMessage(null)
    setFormOpen(true)
  }

  const openEditForm = (pet: PetResponse) => {
    setEditingPetId(pet.id)
    setForm(toFormState(pet))
    setFormError(null)
    setDeleteError(null)
    setStatusMessage(null)
    setFormOpen(true)
  }

  const toggleAllergenTag = (tag: AllergenTag) => {
    setForm((prev) => ({
      ...prev,
      allergenTags: prev.allergenTags.includes(tag)
        ? prev.allergenTags.filter((item) => item !== tag)
        : [...prev.allergenTags, tag],
    }))
  }

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    setFormError(null)

    if (!form.name.trim()) {
      setFormError('Vui lòng nhập tên thú cưng.')
      return
    }

    const weight = Number(form.weightKg)
    if (!Number.isFinite(weight) || weight <= 0 || weight > 150) {
      setFormError('Cân nặng phải lớn hơn 0 và không vượt quá 150 kg.')
      return
    }

    if (form.birthDate) {
      const today = new Date().toISOString().slice(0, 10)
      if (form.birthDate > today) {
        setFormError('Ngày sinh không thể ở tương lai.')
        return
      }
    }

    savePetMutation.mutate({
      id: editingPetId,
      payload: buildPetPayload(form),
    })
  }

  const pets = petsQuery.data ?? []

  return (
    <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 lg:px-8">
      {/* Header */}
      <section className="relative overflow-hidden rounded-3xl border border-[#0B6B6A]/15 bg-[var(--color-surface)]/70 p-6 sm:p-8">
        <div className="flex flex-col justify-between gap-5 md:flex-row md:items-center">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-white px-3 py-1 text-xs font-bold text-[var(--color-primary)] ring-1 ring-[#0B6B6A]/20">
              <Sparkles className="h-3.5 w-3.5 text-[var(--color-accent)]" />
              Hồ sơ thú cưng Mochi Pet
            </span>
            <h1 className="mt-3 text-3xl font-bold text-[#12303A]">Thú cưng của tôi</h1>
            <p className="mt-1.5 max-w-2xl text-sm text-[#4A636C]">
              Quản lý hồ sơ sức khỏe, cân nặng, thẻ dị ứng thực phẩm và theo dõi lịch tiêm phòng cho từng bé.
            </p>
          </div>

          <button
            type="button"
            onClick={openCreateForm}
            className="btn-press inline-flex h-11 shrink-0 items-center justify-center gap-2 rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white shadow-sm"
          >
            <Plus className="h-4 w-4" />
            <span>Thêm thú cưng</span>
          </button>
        </div>
      </section>

      {statusMessage && (
        <div
          role="status"
          className="mt-5 rounded-2xl border border-[#0B6B6A]/25 bg-[var(--color-surface)] px-4 py-3 text-sm font-medium text-[#12303A]"
        >
          {statusMessage}
        </div>
      )}

      {deleteError && (
        <div
          role="alert"
          className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-sm font-medium text-[#9D2E14]"
        >
          <span>{deleteError}</span>
          <button
            type="button"
            aria-label="Đóng thông báo lỗi"
            onClick={() => setDeleteError(null)}
            className="rounded-lg border border-[#9D2E14]/25 bg-white px-3 py-1 text-xs font-semibold text-[#9D2E14]"
          >
            Đóng
          </button>
        </div>
      )}

      {petsQuery.isError && (
        <div
          role="alert"
          className="mt-5 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-sm font-medium text-[#9D2E14]"
        >
          <span>{getApiErrorMessage(petsQuery.error, 'Không thể tải danh sách thú cưng.')}</span>
          <button
            type="button"
            onClick={() => petsQuery.refetch()}
            className="rounded-lg border border-[#9D2E14]/25 bg-white px-3 py-1 text-xs font-semibold text-[#9D2E14]"
          >
            Thử lại
          </button>
        </div>
      )}

      {/* Create / Edit Form */}
      {formOpen && (
        <section className="mt-6 rounded-3xl border border-[#12303A]/12 bg-white p-6 shadow-sm sm:p-8">
          <div className="flex items-center justify-between gap-4 border-b border-[#12303A]/10 pb-4">
            <div>
              <h2 className="text-xl font-bold text-[#12303A]">
                {editingPetId !== null ? 'Chỉnh sửa hồ sơ thú cưng' : 'Thêm hồ sơ thú cưng mới'}
              </h2>
              <p className="mt-0.5 text-xs text-[#4A636C]">
                Thông tin dị ứng và cân nặng sẽ hỗ trợ gợi ý dinh dưỡng an toàn và báo giá Spa.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                setFormOpen(false)
                setEditingPetId(null)
                setFormError(null)
              }}
              className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[#12303A] hover:bg-[#F3FAF9]"
            >
              Đóng
            </button>
          </div>

          {formError && (
            <div
              role="alert"
              className="mt-4 rounded-xl border border-[#FF7A59]/35 bg-[#FFF2EE] px-4 py-3 text-sm font-medium text-[#9D2E14]"
            >
              {formError}
            </div>
          )}

          <form onSubmit={handleSubmit} className="mt-5 space-y-5">
            <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
              <div>
                <label htmlFor="pet-name" className="block text-xs font-bold text-[#12303A]">
                  Tên thú cưng *
                </label>
                <input
                  id="pet-name"
                  type="text"
                  required
                  maxLength={150}
                  value={form.name}
                  onChange={(e) => setForm((prev) => ({ ...prev, name: e.target.value }))}
                  placeholder="Ví dụ: Mochi"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="pet-species" className="block text-xs font-bold text-[#12303A]">
                  Loài *
                </label>
                <select
                  id="pet-species"
                  value={form.species}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, species: e.target.value as PetSpecies }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                >
                  <option value="DOG">Chó (DOG)</option>
                  <option value="CAT">Mèo (CAT)</option>
                  <option value="OTHER">Khác (OTHER)</option>
                </select>
              </div>

              <div>
                <label htmlFor="pet-breed" className="block text-xs font-bold text-[#12303A]">
                  Giống
                </label>
                <input
                  id="pet-breed"
                  type="text"
                  maxLength={120}
                  value={form.breed}
                  onChange={(e) => setForm((prev) => ({ ...prev, breed: e.target.value }))}
                  placeholder="Ví dụ: Corgi, Anh lông ngắn"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="pet-weight" className="block text-xs font-bold text-[#12303A]">
                  Cân nặng (kg) *
                </label>
                <input
                  id="pet-weight"
                  type="number"
                  required
                  step="0.1"
                  min="0.1"
                  max="150"
                  value={form.weightKg}
                  onChange={(e) => setForm((prev) => ({ ...prev, weightKg: e.target.value }))}
                  placeholder="Ví dụ: 9.5"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="pet-gender" className="block text-xs font-bold text-[#12303A]">
                  Giới tính
                </label>
                <select
                  id="pet-gender"
                  value={form.gender}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, gender: e.target.value as PetGender | '' }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                >
                  <option value="">Chưa chọn</option>
                  <option value="MALE">Đực</option>
                  <option value="FEMALE">Cái</option>
                  <option value="UNKNOWN">Chưa rõ</option>
                </select>
              </div>

              <div>
                <label htmlFor="pet-birthdate" className="block text-xs font-bold text-[#12303A]">
                  Ngày sinh
                </label>
                <input
                  id="pet-birthdate"
                  type="date"
                  value={form.birthDate}
                  onChange={(e) => setForm((prev) => ({ ...prev, birthDate: e.target.value }))}
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="pet-coat" className="block text-xs font-bold text-[#12303A]">
                  Loại lông
                </label>
                <select
                  id="pet-coat"
                  value={form.coatType}
                  onChange={(e) =>
                    setForm((prev) => ({ ...prev, coatType: e.target.value as CoatType | '' }))
                  }
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 bg-white px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                >
                  <option value="">Chưa chọn</option>
                  <option value="SHORT">Lông ngắn</option>
                  <option value="LONG">Lông dài</option>
                  <option value="CURLY">Lông xoăn</option>
                </select>
              </div>
            </div>

            <div>
              <p className="text-xs font-bold text-[#12303A]">
                Thành phần dễ gây dị ứng (Allergen Tags)
              </p>
              <div className="mt-2 flex flex-wrap gap-2">
                {ALLERGEN_TAGS.map((tag) => {
                  const selected = form.allergenTags.includes(tag)
                  return (
                    <button
                      key={tag}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => toggleAllergenTag(tag)}
                      className={`rounded-full px-3 py-1.5 text-xs font-semibold transition-colors ${
                        selected
                          ? 'bg-[var(--color-accent)] text-white ring-1 ring-[var(--color-accent)]'
                          : 'border border-[#12303A]/15 bg-[#F8FBFB] text-[#12303A] hover:bg-[var(--color-surface)]'
                      }`}
                    >
                      {ALLERGEN_LABELS[tag]}
                    </button>
                  )
                })}
              </div>
            </div>

            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="pet-allergies" className="block text-xs font-bold text-[#12303A]">
                  Chi tiết dị ứng khác
                </label>
                <textarea
                  id="pet-allergies"
                  rows={2}
                  value={form.allergies}
                  onChange={(e) => setForm((prev) => ({ ...prev, allergies: e.target.value }))}
                  placeholder="Ví dụ: Dị ứng phấn hoa hoặc thức ăn nhiều dầu"
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>

              <div>
                <label htmlFor="pet-health-notes" className="block text-xs font-bold text-[#12303A]">
                  Ghi chú sức khỏe
                </label>
                <textarea
                  id="pet-health-notes"
                  rows={2}
                  value={form.healthNotes}
                  onChange={(e) => setForm((prev) => ({ ...prev, healthNotes: e.target.value }))}
                  placeholder="Ví dụ: Nhạy cảm tiếng ồn máy sấy, tiền sử bệnh..."
                  className="mt-1.5 w-full rounded-xl border border-[#12303A]/15 px-3.5 py-2.5 text-sm text-[#12303A] outline-none focus:border-[var(--color-primary)]"
                />
              </div>
            </div>

            <div className="flex flex-wrap items-center justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={() => {
                  setFormOpen(false)
                  setEditingPetId(null)
                  setFormError(null)
                }}
                className="inline-flex h-10 items-center justify-center rounded-xl border border-[#12303A]/15 bg-white px-4 text-sm font-semibold text-[#12303A]"
              >
                Hủy
              </button>
              <button
                type="submit"
                disabled={savePetMutation.isPending}
                className="btn-press inline-flex h-10 items-center justify-center rounded-xl bg-[var(--color-primary)] px-5 text-sm font-semibold text-white disabled:opacity-60"
              >
                {savePetMutation.isPending
                  ? 'Đang lưu...'
                  : editingPetId !== null
                    ? 'Cập nhật hồ sơ thú cưng'
                    : 'Lưu hồ sơ thú cưng'}
              </button>
            </div>
          </form>
        </section>
      )}

      {/* Loading State */}
      {petsQuery.isLoading && (
        <div
          role="status"
          className="mt-8 rounded-3xl border border-[#12303A]/10 bg-white p-10 text-center text-sm font-medium text-[#4A636C]"
        >
          Đang tải danh sách thú cưng...
        </div>
      )}

      {/* Empty State */}
      {!petsQuery.isLoading && !petsQuery.isError && pets.length === 0 && (
        <div className="mt-8 rounded-3xl border border-dashed border-[#0B6B6A]/30 bg-white p-10 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
            <PawPrint className="h-7 w-7" />
          </div>
          <h2 className="mt-4 text-xl font-bold text-[#12303A]">
            Bạn chưa có hồ sơ thú cưng nào
          </h2>
          <p className="mt-2 text-sm text-[#4A636C]">
            Tạo hồ sơ đầu tiên để theo dõi cân nặng, dị ứng thực phẩm và nhắc lịch tiêm phòng.
          </p>
          <button
            type="button"
            onClick={openCreateForm}
            className="btn-press mt-5 inline-flex h-11 items-center gap-2 rounded-xl bg-[var(--color-accent)] px-5 text-sm font-semibold text-white"
          >
            <Plus className="h-4 w-4" />
            <span>Tạo hồ sơ thú cưng đầu tiên</span>
          </button>
        </div>
      )}

      {/* Pet Cards Grid */}
      {!petsQuery.isLoading && pets.length > 0 && (
        <div className="mt-8 grid gap-6 md:grid-cols-2 lg:grid-cols-3">
          {pets.map((pet) => (
            <article
              key={pet.id}
              className="card-lift flex flex-col justify-between rounded-3xl border border-[#12303A]/10 bg-white p-6"
            >
              <div>
                <div className="flex items-start justify-between gap-3">
                  <div className="flex items-center gap-3.5">
                    {pet.avatarUrl ? (
                      <img
                        src={optimizeCloudinaryImageUrl(pet.avatarUrl, 200) ?? pet.avatarUrl}
                        alt={`Ảnh đại diện của ${pet.name}`}
                        width={56}
                        height={56}
                        loading="lazy"
                        decoding="async"
                        className="h-14 w-14 rounded-2xl object-cover ring-2 ring-[var(--color-surface)]"
                      />
                    ) : (
                      <span className="inline-flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-[var(--color-surface)] text-[var(--color-primary)]">
                        <SpeciesIcon species={pet.species} />
                      </span>
                    )}
                    <div>
                      <h2 className="text-lg font-bold text-[#12303A]">{pet.name}</h2>
                      <p className="text-xs font-medium text-[#4A636C]">
                        {SPECIES_LABELS[pet.species]}
                        {pet.breed ? ` · ${pet.breed}` : ''}
                      </p>
                    </div>
                  </div>
                  <span className="rounded-full bg-[#FFF7E0] px-2.5 py-1 text-xs font-bold text-[#8A5D00]">
                    {pet.weightKg !== null ? `${pet.weightKg} kg` : 'Chưa rõ cân nặng'}
                  </span>
                </div>

                <div className="mt-4 flex flex-wrap gap-2 text-xs text-[#4A636C]">
                  {pet.gender && (
                    <span className="rounded-lg bg-[#F4FAF9] px-2.5 py-1 font-medium text-[#12303A]">
                      {GENDER_LABELS[pet.gender]}
                    </span>
                  )}
                  {pet.coatType && (
                    <span className="rounded-lg bg-[#F4FAF9] px-2.5 py-1 font-medium text-[#12303A]">
                      {COAT_LABELS[pet.coatType]}
                    </span>
                  )}
                  {pet.birthDate && (
                    <span className="rounded-lg bg-[#F4FAF9] px-2.5 py-1 font-medium text-[#12303A]">
                      Sinh: {pet.birthDate}
                    </span>
                  )}
                </div>

                {pet.allergenTags.length > 0 && (
                  <div className="mt-4">
                    <p className="flex items-center gap-1 text-[11px] font-bold uppercase tracking-wide text-[#9D2E14]">
                      <AlertTriangle className="h-3.5 w-3.5" />
                      Dị ứng cần tránh
                    </p>
                    <div className="mt-1.5 flex flex-wrap gap-1.5">
                      {pet.allergenTags.map((tag) => (
                        <span
                          key={tag}
                          className="rounded-full bg-[#FFF0EB] px-2.5 py-0.5 text-xs font-semibold text-[#B93A1B]"
                        >
                          {ALLERGEN_LABELS[tag] ?? tag}
                        </span>
                      ))}
                    </div>
                  </div>
                )}

                {pet.healthNotes && (
                  <p className="mt-3 flex items-start gap-1.5 text-xs leading-relaxed text-[#4A636C]">
                    <HeartPulse className="mt-0.5 h-3.5 w-3.5 shrink-0 text-[var(--color-primary)]" />
                    <span>{pet.healthNotes}</span>
                  </p>
                )}
              </div>

              <div className="mt-5 border-t border-[#12303A]/8 pt-4">
                {confirmDeleteId === pet.id ? (
                  <div className="flex items-center justify-between gap-2 rounded-xl bg-[#FFF2EE] p-2.5 text-xs">
                    <span className="font-semibold text-[#9D2E14]">Xóa bé {pet.name}?</span>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => setConfirmDeleteId(null)}
                        className="rounded-lg border border-[#12303A]/15 bg-white px-2.5 py-1 font-semibold text-[#12303A]"
                      >
                        Hủy
                      </button>
                      <button
                        type="button"
                        disabled={deletePetMutation.isPending}
                        onClick={() => deletePetMutation.mutate(pet.id)}
                        className="rounded-lg bg-[#D64026] px-2.5 py-1 font-semibold text-white disabled:opacity-60"
                      >
                        Xác nhận xóa
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="flex items-center justify-between gap-2">
                    <Link
                      to={`/pets/${pet.id}`}
                      className="btn-press inline-flex h-9 items-center gap-1.5 rounded-xl bg-[var(--color-surface)] px-3.5 text-xs font-bold text-[var(--color-primary)] hover:bg-[#CCE9E4]"
                    >
                      <span>Xem chi tiết &amp; Sổ tiêm</span>
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        aria-label={`Sửa ${pet.name}`}
                        onClick={() => openEditForm(pet)}
                        className="inline-flex h-9 items-center gap-1 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[#F4FAF9]"
                      >
                        <Pencil className="h-3.5 w-3.5" />
                        <span>Sửa</span>
                      </button>
                      <button
                        type="button"
                        aria-label={`Xóa ${pet.name}`}
                        onClick={() => setConfirmDeleteId(pet.id)}
                        className="inline-flex h-9 items-center gap-1 rounded-xl border border-[#FF7A59]/30 px-3 text-xs font-semibold text-[#B93A1B] hover:bg-[#FFF2EE]"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        <span>Xóa</span>
                      </button>
                    </div>
                  </div>
                )}
              </div>
            </article>
          ))}
        </div>
      )}
    </div>
  )
}
