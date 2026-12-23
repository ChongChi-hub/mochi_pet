export type PetSpecies = 'DOG' | 'CAT' | 'OTHER'

export type PetGender = 'MALE' | 'FEMALE' | 'UNKNOWN'

export type CoatType = 'SHORT' | 'LONG' | 'CURLY'

export type AllergenTag =
  | 'CHICKEN'
  | 'BEEF'
  | 'PORK'
  | 'FISH'
  | 'SEAFOOD'
  | 'DAIRY'
  | 'EGG'
  | 'GRAIN'
  | 'SOY'
  | 'LAMB'

export const ALLERGEN_TAGS: readonly AllergenTag[] = [
  'CHICKEN',
  'BEEF',
  'PORK',
  'FISH',
  'SEAFOOD',
  'DAIRY',
  'EGG',
  'GRAIN',
  'SOY',
  'LAMB',
] as const

export const ALLERGEN_LABELS: Record<AllergenTag, string> = {
  CHICKEN: 'Thịt gà',
  BEEF: 'Thịt bò',
  PORK: 'Thịt heo',
  FISH: 'Cá',
  SEAFOOD: 'Hải sản',
  DAIRY: 'Sữa',
  EGG: 'Trứng',
  GRAIN: 'Ngũ cốc',
  SOY: 'Đậu nành',
  LAMB: 'Thịt cừu',
}

export const SPECIES_LABELS: Record<PetSpecies, string> = {
  DOG: 'Chó',
  CAT: 'Mèo',
  OTHER: 'Khác',
}

export const GENDER_LABELS: Record<PetGender, string> = {
  MALE: 'Đực',
  FEMALE: 'Cái',
  UNKNOWN: 'Chưa rõ',
}

export const COAT_LABELS: Record<CoatType, string> = {
  SHORT: 'Lông ngắn',
  LONG: 'Lông dài',
  CURLY: 'Lông xoăn',
}

export interface PetRequest {
  name: string
  species: PetSpecies
  breed?: string
  gender?: PetGender
  birthDate?: string
  weightKg: number
  coatType?: CoatType
  allergenTags: AllergenTag[]
  allergies?: string
  healthNotes?: string
}

export interface PetResponse {
  id: number
  ownerId: number
  name: string
  species: PetSpecies
  breed: string | null
  gender: PetGender | null
  birthDate: string | null
  weightKg: number | null
  coatType: CoatType | null
  allergenTags: AllergenTag[]
  allergies: string | null
  healthNotes: string | null
  avatarUrl: string | null
  createdAt: string
}

export type VaccinationType = 'VACCINE' | 'DEWORMING'

export type VaccinationSource = 'MANUAL' | 'OCR'

export const VACCINATION_TYPE_LABELS: Record<VaccinationType, string> = {
  VACCINE: 'Tiêm phòng',
  DEWORMING: 'Tẩy giun',
}

export interface VaccinationRequest {
  vaccineName: string
  type: VaccinationType
  vaccinatedAt: string
  nextDueAt?: string
  imageUrl?: string
  source?: VaccinationSource
  note?: string
}

export interface VaccinationResponse {
  id: number
  petId: number
  vaccineName: string
  type: VaccinationType
  vaccinatedAt: string
  nextDueAt: string | null
  imageUrl: string | null
  source: VaccinationSource
  note: string | null
  createdAt: string
}

export type ReminderStatus = 'OVERDUE' | 'DUE_SOON' | 'UPCOMING'

export type ScheduledReminderChannel = 'EMAIL' | 'IN_APP'

export type ScheduledReminderStatus = 'PENDING' | 'SENT' | 'CANCELLED' | 'FAILED'

export const SCHEDULED_REMINDER_CHANNEL_LABELS: Record<ScheduledReminderChannel, string> = {
  EMAIL: 'Email',
  IN_APP: 'Trong ứng dụng',
}

export const SCHEDULED_REMINDER_STATUS_LABELS: Record<ScheduledReminderStatus, string> = {
  PENDING: 'Đã lên lịch',
  SENT: 'Đã gửi',
  FAILED: 'Gửi lỗi',
  CANCELLED: 'Đã hủy',
}

export interface ScheduledReminderSummary {
  id: number
  remindAt: string
  channel: ScheduledReminderChannel
  status: ScheduledReminderStatus
  sentAt: string | null
}

export interface PetReminderResponse {
  vaccinationId: number
  vaccineName: string
  type: VaccinationType
  nextDueAt: string
  daysRemaining: number
  status: ReminderStatus
  scheduledReminders?: ScheduledReminderSummary[]
}

export type UploadFolder = 'pets' | 'vaccinations' | 'profiles' | 'avatars' | 'products' | 'progress'

export type UploadContentType = 'image/jpeg' | 'image/png' | 'image/webp'

export interface UploadSignRequest {
  folder: UploadFolder
  contentType: UploadContentType
  fileSizeBytes: number
}

export interface UploadSignResponse {
  cloudName: string
  apiKey: string
  timestamp: number
  signature: string
  folder: string
  uploadUrl: string
}
