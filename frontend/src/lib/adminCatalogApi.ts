import { api } from './api'
import type { ApiMeta, ApiResponse } from '../types/auth'
import type {
  AdminBrandRequest,
  AdminCategoryRequest,
  AdminCreateVariantRequest,
  AdminListProductsParams,
  AdminProductImageRequest,
  AdminProductRequest,
  AdminProductResponse,
  AdminUpdateVariantRequest,
  BrandResponse,
  CategoryResponse,
  InventoryAdjustRequest,
  InventoryImportRequest,
  InventoryItemResponse,
  InventoryMovementResponse,
  ListInventoryParams,
  ProductImageResponse,
  ProductStatus,
  ProductVariantResponse,
} from '../types/catalog'

/**
 * Admin and Sales REST client for catalog CRUD and inventory operations.
 */
export const adminCatalogApi = {
  async createCategory(payload: AdminCategoryRequest): Promise<CategoryResponse> {
    const res = await api.post<ApiResponse<CategoryResponse>>('/admin/categories', payload)
    return res.data.data
  },

  async updateCategory(id: number, payload: AdminCategoryRequest): Promise<CategoryResponse> {
    const res = await api.put<ApiResponse<CategoryResponse>>(`/admin/categories/${id}`, payload)
    return res.data.data
  },

  async deleteCategory(id: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/admin/categories/${id}`)
  },

  async createBrand(payload: AdminBrandRequest): Promise<BrandResponse> {
    const res = await api.post<ApiResponse<BrandResponse>>('/admin/brands', payload)
    return res.data.data
  },

  async updateBrand(id: number, payload: AdminBrandRequest): Promise<BrandResponse> {
    const res = await api.put<ApiResponse<BrandResponse>>(`/admin/brands/${id}`, payload)
    return res.data.data
  },

  async listProducts(
    params: AdminListProductsParams = {},
  ): Promise<{ items: AdminProductResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<AdminProductResponse[]>>('/admin/products', {
      params: {
        status: params.status || undefined,
        q: params.q?.trim() || undefined,
        page: params.page ?? 0,
        size: params.size ?? 20,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 20,
        total: res.data.data.length,
      },
    }
  },

  async createProduct(payload: AdminProductRequest): Promise<AdminProductResponse> {
    const res = await api.post<ApiResponse<AdminProductResponse>>('/admin/products', payload)
    return res.data.data
  },

  async updateProduct(id: number, payload: AdminProductRequest): Promise<AdminProductResponse> {
    const res = await api.put<ApiResponse<AdminProductResponse>>(`/admin/products/${id}`, payload)
    return res.data.data
  },

  async deleteProduct(id: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/admin/products/${id}`)
  },

  async updateProductStatus(id: number, status: ProductStatus): Promise<AdminProductResponse> {
    const res = await api.put<ApiResponse<AdminProductResponse>>(
      `/admin/products/${id}/status`,
      { status },
    )
    return res.data.data
  },

  async createVariant(
    productId: number,
    payload: AdminCreateVariantRequest,
  ): Promise<ProductVariantResponse> {
    const res = await api.post<ApiResponse<ProductVariantResponse>>(
      `/admin/products/${productId}/variants`,
      payload,
    )
    return res.data.data
  },

  async updateVariant(
    variantId: number,
    payload: AdminUpdateVariantRequest,
  ): Promise<ProductVariantResponse> {
    const res = await api.put<ApiResponse<ProductVariantResponse>>(
      `/admin/variants/${variantId}`,
      payload,
    )
    return res.data.data
  },

  async addProductImage(
    productId: number,
    payload: AdminProductImageRequest,
  ): Promise<ProductImageResponse> {
    const res = await api.post<ApiResponse<ProductImageResponse>>(
      `/admin/products/${productId}/images`,
      payload,
    )
    return res.data.data
  },

  async deleteProductImage(productId: number, imageId: number): Promise<void> {
    await api.delete<ApiResponse<null>>(`/admin/products/${productId}/images/${imageId}`)
  },

  async listInventory(
    params: ListInventoryParams = {},
  ): Promise<{ items: InventoryItemResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<InventoryItemResponse[]>>('/admin/inventory', {
      params: {
        lowStockThreshold:
          params.lowStockThreshold !== undefined ? params.lowStockThreshold : undefined,
        q: params.q?.trim() || undefined,
        page: params.page ?? 0,
        size: params.size ?? 20,
      },
    })
    return {
      items: res.data.data,
      meta: res.data.meta ?? {
        page: params.page ?? 0,
        size: params.size ?? 20,
        total: res.data.data.length,
      },
    }
  },

  async importStock(payload: InventoryImportRequest): Promise<InventoryItemResponse> {
    const res = await api.post<ApiResponse<InventoryItemResponse>>(
      '/admin/inventory/import',
      payload,
    )
    return res.data.data
  },

  async adjustStock(payload: InventoryAdjustRequest): Promise<InventoryItemResponse> {
    const res = await api.post<ApiResponse<InventoryItemResponse>>(
      '/admin/inventory/adjust',
      payload,
    )
    return res.data.data
  },

  async listMovements(
    variantId: number,
    page = 0,
    size = 20,
  ): Promise<{ items: InventoryMovementResponse[]; meta: ApiMeta }> {
    const res = await api.get<ApiResponse<InventoryMovementResponse[]>>(
      `/admin/inventory/${variantId}/movements`,
      { params: { page, size } },
    )
    return {
      items: res.data.data,
      meta: res.data.meta ?? { page, size, total: res.data.data.length },
    }
  },
}
