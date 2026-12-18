import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type {
  PetReminderResponse,
  PetRequest,
  PetResponse,
  VaccinationRequest,
  VaccinationResponse,
} from '../types/pet'

/**
 * REST client for Sprint 2 pet profiles, avatars, vaccinations, and reminders.
 */
export const petApi = {
  async listPets(): Promise<PetResponse[]> {
    const res = await api.get<ApiResponse<PetResponse[]>>('/pets')
    return res.data.data
  },

  async createPet(payload: PetRequest): Promise<PetResponse> {
    const res = await api.post<ApiResponse<PetResponse>>('/pets', payload)
    return res.data.data
  },

  async getPet(id: number): Promise<PetResponse> {
    const res = await api.get<ApiResponse<PetResponse>>(`/pets/${id}`)
    return res.data.data
  },

  async updatePet(id: number, payload: PetRequest): Promise<PetResponse> {
    const res = await api.put<ApiResponse<PetResponse>>(`/pets/${id}`, payload)
    return res.data.data
  },

  async deletePet(id: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/pets/${id}`)
  },

  async updatePetAvatar(id: number, avatarUrl: string): Promise<PetResponse> {
    const res = await api.put<ApiResponse<PetResponse>>(`/pets/${id}/avatar`, { avatarUrl })
    return res.data.data
  },

  async listVaccinations(petId: number): Promise<VaccinationResponse[]> {
    const res = await api.get<ApiResponse<VaccinationResponse[]>>(`/pets/${petId}/vaccinations`)
    return res.data.data
  },

  async createVaccination(
    petId: number,
    payload: VaccinationRequest,
  ): Promise<VaccinationResponse> {
    const res = await api.post<ApiResponse<VaccinationResponse>>(
      `/pets/${petId}/vaccinations`,
      payload,
    )
    return res.data.data
  },

  async updateVaccination(
    petId: number,
    vid: number,
    payload: VaccinationRequest,
  ): Promise<VaccinationResponse> {
    const res = await api.put<ApiResponse<VaccinationResponse>>(
      `/pets/${petId}/vaccinations/${vid}`,
      payload,
    )
    return res.data.data
  },

  async deleteVaccination(petId: number, vid: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/pets/${petId}/vaccinations/${vid}`)
  },

  async listReminders(petId: number): Promise<PetReminderResponse[]> {
    const res = await api.get<ApiResponse<PetReminderResponse[]>>(`/pets/${petId}/reminders`)
    return res.data.data
  },
}
