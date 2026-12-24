import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  AdminProductReviewResponse,
  BrandResponse,
  CategoryResponse,
  CreateProductReviewRequest,
  ListProductsParams,
  ProductDetailResponse,
  ProductReviewSummaryResponse,
  ProductSummaryResponse,
  ReplyProductReviewRequest,
} from '../types/catalog'

/**
 * Public unauthenticated storefront REST client for categories, brands, and products.
 */
export const catalogApi = {
  async listCategories(): Promise<CategoryResponse[]> {
    const res = await api.get<ApiResponse<CategoryResponse[]>>('/categories')
    return res.data.data
  },

  async listBrands(): Promise<BrandResponse[]> {
    const res = await api.get<ApiResponse<BrandResponse[]>>('/brands')
    return res.data.data
  },

  async listProducts(
    params: ListProductsParams = {},
  ): Promise<{ items: ProductSummaryResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<ProductSummaryResponse[]>>('/products', {
      params: {
        q: params.q?.trim() || undefined,
        categoryId: params.categoryId || undefined,
        brandId: params.brandId || undefined,
        species: params.species || undefined,
        ageGroup: params.ageGroup || undefined,
        minPrice: params.minPrice !== undefined ? params.minPrice : undefined,
        maxPrice: params.maxPrice !== undefined ? params.maxPrice : undefined,
        excludeAllergens:
          params.excludeAllergens && params.excludeAllergens.length > 0
            ? params.excludeAllergens.join(',')
            : undefined,
        sort: params.sort || 'newest',
        page: params.page ?? 0,
        size: params.size ?? 12,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 12,
        total: res.data.data.length,
      },
    }
  },

  async getProductBySlug(slug: string): Promise<ProductDetailResponse> {
    const res = await api.get<ApiResponse<ProductDetailResponse>>(
      `/products/${encodeURIComponent(slug)}`,
    )
    return res.data.data
  },

  async getProductReviews(slug: string): Promise<ProductReviewSummaryResponse> {
    const res = await api.get<ApiResponse<ProductReviewSummaryResponse>>(
      `/products/${encodeURIComponent(slug)}/reviews`,
    )
    return res.data.data
  },

  async submitProductReview(
    slug: string,
    payload: CreateProductReviewRequest,
  ): Promise<ProductReviewSummaryResponse> {
    const res = await api.post<ApiResponse<ProductReviewSummaryResponse>>(
      `/products/${encodeURIComponent(slug)}/reviews`,
      payload,
    )
    return res.data.data
  },

  async listAdminReviews(unrepliedOnly = false): Promise<AdminProductReviewResponse[]> {
    const res = await api.get<ApiResponse<AdminProductReviewResponse[]>>('/admin/reviews', {
      params: { unrepliedOnly },
    })
    return res.data.data
  },

  async replyToProductReview(
    reviewId: number,
    payload: ReplyProductReviewRequest,
  ): Promise<AdminProductReviewResponse> {
    const res = await api.put<ApiResponse<AdminProductReviewResponse>>(
      `/admin/reviews/${reviewId}/reply`,
      payload,
    )
    return res.data.data
  },
}
