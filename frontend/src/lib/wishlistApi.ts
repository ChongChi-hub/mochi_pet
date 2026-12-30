import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { ProductSummaryResponse } from '../types/catalog'

export interface WishlistToggleResponse {
  wishlisted: boolean
  productIds: number[]
}

export const wishlistApi = {
  async listWishlist(): Promise<ProductSummaryResponse[]> {
    const res = await api.get<ApiResponse<ProductSummaryResponse[]>>('/wishlist')
    return res.data.data
  },

  async listWishlistIds(): Promise<number[]> {
    const res = await api.get<ApiResponse<number[]>>('/wishlist/ids')
    return res.data.data
  },

  async toggleProduct(productId: number): Promise<WishlistToggleResponse> {
    const res = await api.post<ApiResponse<WishlistToggleResponse>>(
      `/wishlist/${productId}/toggle`,
    )
    return res.data.data
  },

  async removeProduct(productId: number): Promise<WishlistToggleResponse> {
    const res = await api.delete<ApiResponse<WishlistToggleResponse>>(`/wishlist/${productId}`)
    return res.data.data
  },
}
