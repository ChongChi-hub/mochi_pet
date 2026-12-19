import { api } from './api'
import type { ApiResponse } from '../types/auth'
import type { AddCartItemRequest, CartResponse } from '../types/commerce'

/**
 * Authenticated CUSTOMER shopping cart REST client.
 */
export const cartApi = {
  async getCart(): Promise<CartResponse> {
    const res = await api.get<ApiResponse<CartResponse>>('/cart')
    return res.data.data
  },

  async addItem(payload: AddCartItemRequest): Promise<CartResponse> {
    const res = await api.post<ApiResponse<CartResponse>>('/cart/items', payload)
    return res.data.data
  },

  async updateItemQuantity(itemId: number, quantity: number): Promise<CartResponse> {
    const res = await api.put<ApiResponse<CartResponse>>(`/cart/items/${itemId}`, { quantity })
    return res.data.data
  },

  async removeItem(itemId: number): Promise<CartResponse> {
    const res = await api.delete<ApiResponse<CartResponse>>(`/cart/items/${itemId}`)
    return res.data.data
  },

  async clearCart(): Promise<CartResponse> {
    const res = await api.delete<ApiResponse<CartResponse>>('/cart')
    return res.data.data
  },
}
