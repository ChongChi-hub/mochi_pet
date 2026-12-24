import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type { RefundBankInfoRequest } from '../types/commerce'
import type {
  AdminListBookingsParams,
  AdminPriceRuleRequest,
  AdminServiceRequest,
  AvailabilityResponse,
  BookingDetail,
  BookingProgress,
  BookingSummary,
  CreateBookingRequest,
  GroomerOption,
  ListBookingsParams,
  RescheduleBookingRequest,
  ServiceDetail,
  ServicePriceRule,
  ServiceQuote,
  ServiceSummary,
  ServiceType,
  StaffListBookingsParams,
  StaffShift,
  StaffShiftItemRequest,
  UpdateBookingProgressPayload,
} from '../types/booking'

/**
 * REST client for Sprint 5 spa/grooming/hotel services, availability, bookings, and staff shifts.
 */
export const bookingApi = {
  async listServices(type?: ServiceType | ''): Promise<ServiceSummary[]> {
    const res = await api.get<ApiResponse<ServiceSummary[]>>('/services', {
      params: { type: type || undefined },
    })
    return res.data.data
  },

  async getService(id: number): Promise<ServiceDetail> {
    const res = await api.get<ApiResponse<ServiceDetail>>(`/services/${id}`)
    return res.data.data
  },

  async quoteService(id: number, petId: number): Promise<ServiceQuote> {
    const res = await api.get<ApiResponse<ServiceQuote>>(`/services/${id}/quote`, {
      params: { petId },
    })
    return res.data.data
  },

  async getAvailability(params: {
    serviceId: number
    date: string
    petId?: number
    groomerId?: number
  }): Promise<AvailabilityResponse> {
    const res = await api.get<ApiResponse<AvailabilityResponse>>('/bookings/availability', {
      params: {
        serviceId: params.serviceId,
        date: params.date,
        petId: params.petId || undefined,
        groomerId: params.groomerId || undefined,
      },
    })
    return res.data.data
  },

  async createBooking(payload: CreateBookingRequest): Promise<BookingDetail> {
    const res = await api.post<ApiResponse<BookingDetail>>('/bookings', payload)
    return res.data.data
  },

  async listCustomerBookings(
    params: ListBookingsParams = {},
  ): Promise<{ items: BookingSummary[]; meta: ApiMeta }> {
    const page = params.page ?? 0
    const size = params.size ?? 10
    const res = await api.get<ApiResponse<BookingSummary[]>>('/bookings', {
      params: {
        status: params.status || undefined,
        page,
        size,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page, size, total: res.data.data.length },
    }
  },

  async getCustomerBooking(code: string): Promise<BookingDetail> {
    const res = await api.get<ApiResponse<BookingDetail>>(
      `/bookings/${encodeURIComponent(code)}`,
    )
    return res.data.data
  },

  async cancelCustomerBooking(
    code: string,
    refundBankInfo?: RefundBankInfoRequest,
  ): Promise<BookingDetail> {
    const url = `/bookings/${encodeURIComponent(code)}/cancel`
    const res = refundBankInfo
      ? await api.post<ApiResponse<BookingDetail>>(url, refundBankInfo)
      : await api.post<ApiResponse<BookingDetail>>(url)
    return res.data.data
  },

  async rescheduleCustomerBooking(
    code: string,
    payload: RescheduleBookingRequest,
  ): Promise<BookingDetail> {
    const res = await api.post<ApiResponse<BookingDetail>>(
      `/bookings/${encodeURIComponent(code)}/reschedule`,
      payload,
    )
    return res.data.data
  },

  async listAdminServices(): Promise<ServiceDetail[]> {
    const res = await api.get<ApiResponse<ServiceDetail[]>>('/admin/services')
    return res.data.data
  },

  async createAdminService(payload: AdminServiceRequest): Promise<ServiceDetail> {
    const res = await api.post<ApiResponse<ServiceDetail>>('/admin/services', payload)
    return res.data.data
  },

  async updateAdminService(id: number, payload: AdminServiceRequest): Promise<ServiceDetail> {
    const res = await api.put<ApiResponse<ServiceDetail>>(`/admin/services/${id}`, payload)
    return res.data.data
  },

  async deleteAdminService(id: number): Promise<void> {
    await api.delete(`/admin/services/${id}`)
  },

  async createPriceRule(payload: AdminPriceRuleRequest): Promise<ServicePriceRule> {
    const res = await api.post<ApiResponse<ServicePriceRule>>('/admin/price-rules', payload)
    return res.data.data
  },

  async updatePriceRule(id: number, payload: AdminPriceRuleRequest): Promise<ServicePriceRule> {
    const res = await api.put<ApiResponse<ServicePriceRule>>(
      `/admin/price-rules/${id}`,
      payload,
    )
    return res.data.data
  },

  async deletePriceRule(id: number): Promise<void> {
    await api.delete(`/admin/price-rules/${id}`)
  },

  async listGroomers(): Promise<GroomerOption[]> {
    const res = await api.get<ApiResponse<GroomerOption[]>>('/admin/shifts/groomers')
    return res.data.data
  },

  async getStaffShifts(staffId: number): Promise<StaffShift[]> {
    const res = await api.get<ApiResponse<StaffShift[]>>(`/admin/shifts/${staffId}`)
    return res.data.data
  },

  async replaceStaffShifts(
    staffId: number,
    shifts: StaffShiftItemRequest[],
  ): Promise<StaffShift[]> {
    const res = await api.put<ApiResponse<StaffShift[]>>(`/admin/shifts/${staffId}`, {
      shifts,
    })
    return res.data.data
  },

  async listAdminBookings(
    params: AdminListBookingsParams = {},
  ): Promise<{ items: BookingSummary[]; meta: ApiMeta }> {
    const page = params.page ?? 0
    const size = params.size ?? 20
    const res = await api.get<ApiResponse<BookingSummary[]>>('/admin/bookings', {
      params: {
        status: params.status || undefined,
        groomerId: params.groomerId || undefined,
        date: params.date || undefined,
        q: params.q?.trim() || undefined,
        page,
        size,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page, size, total: res.data.data.length },
    }
  },

  async getAdminBooking(code: string): Promise<BookingDetail> {
    const res = await api.get<ApiResponse<BookingDetail>>(
      `/admin/bookings/${encodeURIComponent(code)}`,
    )
    return res.data.data
  },

  async updateAdminBookingStatus(
    code: string,
    status: 'CHECKED_IN' | 'NO_SHOW',
  ): Promise<BookingDetail> {
    const res = await api.put<ApiResponse<BookingDetail>>(
      `/admin/bookings/${encodeURIComponent(code)}/status`,
      { status },
    )
    return res.data.data
  },

  async assignGroomer(code: string, groomerId: number): Promise<BookingDetail> {
    const res = await api.put<ApiResponse<BookingDetail>>(
      `/admin/bookings/${encodeURIComponent(code)}/assign`,
      { groomerId },
    )
    return res.data.data
  },

  async listStaffTodayBookings(groomerId?: number): Promise<BookingSummary[]> {
    const res = await api.get<ApiResponse<BookingSummary[]>>('/staff/bookings/today', {
      params: { groomerId: groomerId || undefined },
    })
    return res.data.data
  },

  async listStaffBookings(
    params: StaffListBookingsParams = {},
  ): Promise<{ items: BookingSummary[]; meta: ApiMeta }> {
    const page = params.page ?? 0
    const size = params.size ?? 20
    const res = await api.get<ApiResponse<BookingSummary[]>>('/staff/bookings', {
      params: {
        status: params.status || undefined,
        date: params.date || undefined,
        groomerId: params.groomerId || undefined,
        page,
        size,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page, size, total: res.data.data.length },
    }
  },

  async startStaffBooking(code: string): Promise<BookingDetail> {
    const res = await api.post<ApiResponse<BookingDetail>>(
      `/staff/bookings/${encodeURIComponent(code)}/start`,
    )
    return res.data.data
  },

  async completeStaffBooking(code: string): Promise<BookingDetail> {
    const res = await api.post<ApiResponse<BookingDetail>>(
      `/staff/bookings/${encodeURIComponent(code)}/complete`,
    )
    return res.data.data
  },

  async addStaffBookingProgress(
    code: string,
    payload: UpdateBookingProgressPayload,
  ): Promise<BookingProgress> {
    const res = await api.post<ApiResponse<BookingProgress>>(
      `/staff/bookings/${encodeURIComponent(code)}/progress`,
      payload,
    )
    return res.data.data
  },

  async getStaffBookingProgress(code: string): Promise<BookingProgress[]> {
    const res = await api.get<ApiResponse<BookingProgress[]>>(
      `/staff/bookings/${encodeURIComponent(code)}/progress`,
    )
    return res.data.data
  },

  async getCustomerBookingProgress(code: string): Promise<BookingProgress[]> {
    const res = await api.get<ApiResponse<BookingProgress[]>>(
      `/bookings/${encodeURIComponent(code)}/progress`,
    )
    return res.data.data
  },

  async getAdminBookingProgress(code: string): Promise<BookingProgress[]> {
    const res = await api.get<ApiResponse<BookingProgress[]>>(
      `/admin/bookings/${encodeURIComponent(code)}/progress`,
    )
    return res.data.data
  },
}
