import type { AllergenTag } from './pet'

export type TargetSpecies = 'DOG' | 'CAT' | 'ALL'

export type TargetAgeGroup = 'PUPPY_KITTEN' | 'ADULT' | 'SENIOR' | 'ALL'

export type ProductStatus = 'ACTIVE' | 'HIDDEN'

export type ProductSortOption = 'newest' | 'price_asc' | 'price_desc' | 'name_asc'

export type InventoryMovementReason = 'ORDER' | 'CANCEL' | 'IMPORT' | 'ADJUST'

export const TARGET_SPECIES_LABELS: Record<TargetSpecies, string> = {
  DOG: 'Chó',
  CAT: 'Mèo',
  ALL: 'Chó & Mèo',
}

export const TARGET_AGE_LABELS: Record<TargetAgeGroup, string> = {
  PUPPY_KITTEN: 'Chó con / Mèo con',
  ADULT: 'Trưởng thành',
  SENIOR: 'Lớn tuổi',
  ALL: 'Mọi độ tuổi',
}

export const PRODUCT_SORT_LABELS: Record<ProductSortOption, string> = {
  newest: 'Mới nhất',
  price_asc: 'Giá tăng dần',
  price_desc: 'Giá giảm dần',
  name_asc: 'Tên A–Z',
}

export const MOVEMENT_REASON_LABELS: Record<InventoryMovementReason, string> = {
  IMPORT: 'Nhập kho',
  ADJUST: 'Điều chỉnh',
  ORDER: 'Đơn hàng',
  CANCEL: 'Hoàn hủy đơn',
}

export interface CategoryResponse {
  id: number
  name: string
  slug: string
  parentId: number | null
  children: CategoryResponse[]
}

export interface FlatCategoryOption {
  id: number
  name: string
  slug: string
  parentId: number | null
  depth: number
  label: string
}

export interface BrandResponse {
  id: number
  name: string
  logoUrl: string | null
}

export interface ProductVariantResponse {
  id: number
  sku: string
  name: string
  price: number
  stockQty: number
}

export interface ProductImageResponse {
  id: number
  url: string
  sortOrder: number
}

export interface ProductSummaryResponse {
  id: number
  name: string
  slug: string
  categoryId: number
  categoryName: string
  categorySlug: string
  brandId: number | null
  brandName: string | null
  targetSpecies: TargetSpecies
  targetAgeGroup: TargetAgeGroup
  isConsumable: boolean
  allergenTags: AllergenTag[]
  minPrice: number | null
  maxPrice: number | null
  totalStock: number
  averageRating?: number
  reviewCount?: number
  thumbnailUrl: string | null
  variants: ProductVariantResponse[]
  images: ProductImageResponse[]
  createdAt: string
}

export interface ProductDetailResponse {
  id: number
  name: string
  slug: string
  description: string | null
  categoryId: number
  categoryName: string
  categorySlug: string
  brandId: number | null
  brandName: string | null
  brandLogoUrl: string | null
  targetSpecies: TargetSpecies
  targetAgeGroup: TargetAgeGroup
  isConsumable: boolean
  allergenTags: AllergenTag[]
  ingredients: string | null
  minPrice: number | null
  maxPrice: number | null
  averageRating?: number
  reviewCount?: number
  variants: ProductVariantResponse[]
  images: ProductImageResponse[]
  createdAt: string
}

export interface ProductReviewItemResponse {
  id: number
  customerName: string
  rating: number
  comment: string | null
  verifiedPurchase: boolean
  mine: boolean
  adminReply?: string | null
  adminReplyAuthorName?: string | null
  adminRepliedAt?: string | null
  createdAt: string
  updatedAt: string
}

export interface ProductReviewSummaryResponse {
  averageRating: number
  reviewCount: number
  ratingCounts: Record<string, number>
  reviews: ProductReviewItemResponse[]
}

export interface CreateProductReviewRequest {
  rating: number
  comment?: string
}

export interface AdminProductReviewResponse {
  id: number
  productId: number
  productName: string
  productSlug: string
  customerName: string
  rating: number
  comment: string | null
  verifiedPurchase: boolean
  adminReply: string | null
  adminReplyAuthorName: string | null
  adminRepliedAt: string | null
  createdAt: string
  updatedAt: string
}

export interface ReplyProductReviewRequest {
  reply: string
}

export interface AdminProductResponse extends ProductDetailResponse {
  status: ProductStatus
  totalStock: number
  thumbnailUrl: string | null
}

export interface ListProductsParams {
  q?: string
  categoryId?: number
  brandId?: number
  species?: TargetSpecies | ''
  ageGroup?: TargetAgeGroup | ''
  minPrice?: number
  maxPrice?: number
  excludeAllergens?: AllergenTag[]
  sort?: ProductSortOption
  page?: number
  size?: number
}

export interface AdminListProductsParams {
  status?: ProductStatus | ''
  q?: string
  page?: number
  size?: number
}

export interface AdminCategoryRequest {
  parentId?: number | null
  name: string
  slug: string
}

export interface AdminBrandRequest {
  name: string
  logoUrl?: string
}

export interface AdminProductRequest {
  categoryId: number
  brandId?: number | null
  name: string
  slug: string
  description?: string
  targetSpecies: TargetSpecies
  targetAgeGroup: TargetAgeGroup
  isConsumable: boolean
  allergenTags: AllergenTag[]
  ingredients?: string
  status?: ProductStatus
}

export interface AdminCreateVariantRequest {
  sku: string
  name: string
  price: number
  stockQty?: number
}

export interface AdminUpdateVariantRequest {
  sku: string
  name: string
  price: number
}

export interface AdminProductImageRequest {
  url: string
  sortOrder?: number
}

export interface InventoryItemResponse {
  variantId: number
  sku: string
  variantName: string
  productId: number
  productName: string
  productStatus: ProductStatus
  price: number
  stockQty: number
}

export interface ListInventoryParams {
  lowStockThreshold?: number
  q?: string
  page?: number
  size?: number
}

export interface InventoryImportRequest {
  variantId: number
  quantity: number
  note?: string
}

export interface InventoryAdjustRequest {
  variantId: number
  delta: number
  reason: 'IMPORT' | 'ADJUST'
  note: string
}

export interface InventoryMovementResponse {
  id: number
  variantId: number
  delta: number
  reason: InventoryMovementReason
  refId: number | null
  note: string | null
  createdBy: number | null
  createdAt: string
}

/**
 * Formats integer VND amounts consistently for Vietnamese storefront display.
 */
export function formatVnd(amount: number | null | undefined): string {
  if (amount == null) {
    return 'Liên hệ'
  }
  return `${new Intl.NumberFormat('vi-VN').format(amount)} ₫`
}

/**
 * Formats min-max product price range or single price in VND.
 */
export function formatPriceRange(
  minPrice: number | null | undefined,
  maxPrice: number | null | undefined,
): string {
  if (minPrice == null) {
    return 'Liên hệ'
  }
  if (maxPrice == null || maxPrice === minPrice) {
    return formatVnd(minPrice)
  }
  return `${formatVnd(minPrice)} – ${formatVnd(maxPrice)}`
}

/**
 * Flattens a hierarchical category tree into indented select options.
 */
export function flattenCategories(
  categories: CategoryResponse[],
  depth = 0,
): FlatCategoryOption[] {
  const options: FlatCategoryOption[] = []
  for (const cat of categories) {
    const prefix = depth > 0 ? `${'— '.repeat(depth)}` : ''
    options.push({
      id: cat.id,
      name: cat.name,
      slug: cat.slug,
      parentId: cat.parentId,
      depth,
      label: `${prefix}${cat.name}`,
    })
    if (cat.children && cat.children.length > 0) {
      options.push(...flattenCategories(cat.children, depth + 1))
    }
  }
  return options
}

/**
 * Converts a Vietnamese product/category name into a clean URL slug.
 */
export function slugifyVietnamese(input: string): string {
  return input
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '')
}
