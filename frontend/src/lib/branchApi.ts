import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { BranchRequest, BranchResponse } from '../types/branch'

/**
 * Public and admin REST client for Mochi Pet store branches.
 */
export const branchApi = {
  async listPublicBranches(): Promise<BranchResponse[]> {
    const res = await api.get<ApiResponse<BranchResponse[]>>('/branches')
    return res.data.data
  },

  async listAdminBranches(): Promise<BranchResponse[]> {
    const res = await api.get<ApiResponse<BranchResponse[]>>('/admin/branches')
    return res.data.data
  },

  async createBranch(payload: BranchRequest): Promise<BranchResponse> {
    const res = await api.post<ApiResponse<BranchResponse>>('/admin/branches', payload)
    return res.data.data
  },

  async updateBranch(id: number, payload: BranchRequest): Promise<BranchResponse> {
    const res = await api.put<ApiResponse<BranchResponse>>(`/admin/branches/${id}`, payload)
    return res.data.data
  },

  async deleteBranch(id: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/admin/branches/${id}`)
  },
}
