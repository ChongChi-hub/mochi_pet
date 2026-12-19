import { useMemo, useState, type ChangeEvent, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  AlertTriangle,
  Boxes,
  CheckCircle2,
  Eye,
  EyeOff,
  FolderPlus,
  ImagePlus,
  Layers,
  Pencil,
  Plus,
  Search,
  Tag,
  Trash2,
  Upload,
  X,
} from 'lucide-react'
import { adminCatalogApi } from '../lib/adminCatalogApi'
import { getApiErrorMessage } from '../lib/api'
import { catalogApi } from '../lib/catalogApi'
import { uploadApi } from '../lib/uploadApi'
import { useAuthStore } from '../stores/authStore'
import {
  flattenCategories,
  formatPriceRange,
  formatVnd,
  slugifyVietnamese,
  TARGET_AGE_LABELS,
  TARGET_SPECIES_LABELS,
  type AdminProductResponse,
  type ProductStatus,
  type ProductVariantResponse,
  type TargetAgeGroup,
  type TargetSpecies,
} from '../types/catalog'
import { ALLERGEN_LABELS, ALLERGEN_TAGS, type AllergenTag } from '../types/pet'

const PAGE_SIZE = 20

export function AdminCatalogPage() {
  const queryClient = useQueryClient()
  const currentUser = useAuthStore((state) => state.user)
  const isAdmin = currentUser?.role === 'ADMIN'

  const [statusFilter, setStatusFilter] = useState<ProductStatus | ''>('')
  const [searchText, setSearchText] = useState('')
  const [page, setPage] = useState(0)

  const [actionErr, setActionErr] = useState<string | null>(null)
  const [actionMsg, setActionMsg] = useState<string | null>(null)
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null)

  // Category & brand quick creation
  const [taxonomyOpen, setTaxonomyOpen] = useState(false)
  const [catName, setCatName] = useState('')
  const [catSlug, setCatSlug] = useState('')
  const [catSlugTouched, setCatSlugTouched] = useState(false)
  const [catParentId, setCatParentId] = useState('')
  const [brandName, setBrandName] = useState('')
  const [brandLogoUrl, setBrandLogoUrl] = useState('')

  // Product create/edit form state
  const [formOpen, setFormOpen] = useState(false)
  const [editingProduct, setEditingProduct] = useState<AdminProductResponse | null>(null)
  const [name, setName] = useState('')
  const [slug, setSlug] = useState('')
  const [productSlugTouched, setProductSlugTouched] = useState(false)
  const [categoryId, setCategoryId] = useState('')
  const [brandId, setBrandId] = useState('')
  const [description, setDescription] = useState('')
  const [targetSpecies, setTargetSpecies] = useState<TargetSpecies>('DOG')
  const [targetAgeGroup, setTargetAgeGroup] = useState<TargetAgeGroup>('ALL')
  const [isConsumable, setIsConsumable] = useState(true)
  const [allergenTags, setAllergenTags] = useState<AllergenTag[]>([])
  const [ingredients, setIngredients] = useState('')
  const [productStatus, setProductStatus] = useState<ProductStatus>('ACTIVE')

  // Variants & images management panel
  const [managingProductId, setManagingProductId] = useState<number | null>(null)
  const [variantSku, setVariantSku] = useState('')
  const [variantName, setVariantName] = useState('')
  const [variantPrice, setVariantPrice] = useState('')
  const [variantStockQty, setVariantStockQty] = useState('0')
  const [editingVariant, setEditingVariant] = useState<ProductVariantResponse | null>(null)
  const [editVariantSku, setEditVariantSku] = useState('')
  const [editVariantName, setEditVariantName] = useState('')
  const [editVariantPrice, setEditVariantPrice] = useState('')

  const [imageUrlInput, setImageUrlInput] = useState('')
  const [imageSortOrder, setImageSortOrder] = useState('0')
  const [uploadingImage, setUploadingImage] = useState(false)

  const categoriesQuery = useQuery({
    queryKey: ['catalog', 'categories'],
    queryFn: catalogApi.listCategories,
  })

  const brandsQuery = useQuery({
    queryKey: ['catalog', 'brands'],
    queryFn: catalogApi.listBrands,
  })

  const productsQuery = useQuery({
    queryKey: ['admin', 'products', { status: statusFilter, q: searchText, page }],
    queryFn: () =>
      adminCatalogApi.listProducts({
        status: statusFilter,
        q: searchText,
        page,
        size: PAGE_SIZE,
      }),
  })

  const flatCategories = useMemo(
    () => flattenCategories(categoriesQuery.data ?? []),
    [categoriesQuery.data],
  )
  const brands = brandsQuery.data ?? []
  const products = productsQuery.data?.items ?? []
  const meta = productsQuery.data?.meta
  const totalPages = meta ? Math.max(1, Math.ceil(meta.total / meta.size)) : 1

  const managingProduct = useMemo(
    () => products.find((p) => p.id === managingProductId) ?? null,
    [products, managingProductId],
  )

  const invalidateCatalog = () => {
    queryClient.invalidateQueries({ queryKey: ['admin', 'products'] })
    queryClient.invalidateQueries({ queryKey: ['catalog'] })
  }

  const resetProductForm = () => {
    setEditingProduct(null)
    setName('')
    setSlug('')
    setProductSlugTouched(false)
    setCategoryId(flatCategories[0] ? String(flatCategories[0].id) : '')
    setBrandId('')
    setDescription('')
    setTargetSpecies('DOG')
    setTargetAgeGroup('ALL')
    setIsConsumable(true)
    setAllergenTags([])
    setIngredients('')
    setProductStatus('ACTIVE')
  }

  const openCreateForm = () => {
    setActionErr(null)
    resetProductForm()
    setFormOpen(true)
  }

  const openEditForm = (product: AdminProductResponse) => {
    setActionErr(null)
    setEditingProduct(product)
    setName(product.name)
    setSlug(product.slug)
    setProductSlugTouched(true)
    setCategoryId(String(product.categoryId))
    setBrandId(product.brandId ? String(product.brandId) : '')
    setDescription(product.description ?? '')
    setTargetSpecies(product.targetSpecies)
    setTargetAgeGroup(product.targetAgeGroup)
    setIsConsumable(product.isConsumable)
    setAllergenTags(product.allergenTags)
    setIngredients(product.ingredients ?? '')
    setProductStatus(product.status)
    setFormOpen(true)
  }

  const createCategoryMutation = useMutation({
    mutationFn: (payload: Parameters<typeof adminCatalogApi.createCategory>[0]) =>
      adminCatalogApi.createCategory(payload),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['catalog', 'categories'] })
      setActionErr(null)
      setActionMsg(`Đã tạo danh mục "${created.name}".`)
      setCatName('')
      setCatSlug('')
      setCatSlugTouched(false)
      setCatParentId('')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể tạo danh mục.'))
    },
  })

  const createBrandMutation = useMutation({
    mutationFn: (payload: Parameters<typeof adminCatalogApi.createBrand>[0]) =>
      adminCatalogApi.createBrand(payload),
    onSuccess: (created) => {
      queryClient.invalidateQueries({ queryKey: ['catalog', 'brands'] })
      setActionErr(null)
      setActionMsg(`Đã tạo thương hiệu "${created.name}".`)
      setBrandName('')
      setBrandLogoUrl('')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể tạo thương hiệu.'))
    },
  })

  const saveProductMutation = useMutation({
    mutationFn: async () => {
      const payload = {
        categoryId: Number(categoryId),
        brandId: brandId ? Number(brandId) : null,
        name: name.trim(),
        slug: slug.trim(),
        description: description.trim() || undefined,
        targetSpecies,
        targetAgeGroup,
        isConsumable,
        allergenTags,
        ingredients: ingredients.trim() || undefined,
        status: productStatus,
      }
      if (editingProduct) {
        return adminCatalogApi.updateProduct(editingProduct.id, payload)
      }
      return adminCatalogApi.createProduct(payload)
    },
    onSuccess: (saved) => {
      invalidateCatalog()
      setActionErr(null)
      setActionMsg(
        editingProduct
          ? `Đã cập nhật sản phẩm "${saved.name}".`
          : `Đã tạo sản phẩm "${saved.name}".`,
      )
      setFormOpen(false)
      resetProductForm()
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể lưu sản phẩm.'))
    },
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, status }: { id: number; status: ProductStatus }) =>
      adminCatalogApi.updateProductStatus(id, status),
    onSuccess: (updated) => {
      invalidateCatalog()
      setActionErr(null)
      setActionMsg(
        `Sản phẩm "${updated.name}" đã chuyển sang trạng thái ${updated.status}.`,
      )
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật trạng thái sản phẩm.'))
    },
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => adminCatalogApi.deleteProduct(id),
    onSuccess: () => {
      invalidateCatalog()
      setConfirmDeleteId(null)
      setActionErr(null)
      setActionMsg('Đã xóa sản phẩm khỏi danh mục.')
    },
    onError: (err) => {
      setConfirmDeleteId(null)
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể xóa sản phẩm.'))
    },
  })

  const createVariantMutation = useMutation({
    mutationFn: ({
      productId,
      sku,
      variantName: vName,
      price,
      stockQty,
    }: {
      productId: number
      sku: string
      variantName: string
      price: number
      stockQty: number
    }) =>
      adminCatalogApi.createVariant(productId, {
        sku,
        name: vName,
        price,
        stockQty,
      }),
    onSuccess: (created) => {
      invalidateCatalog()
      setActionErr(null)
      setActionMsg(`Đã thêm biến thể ${created.sku} (${created.name}).`)
      setVariantSku('')
      setVariantName('')
      setVariantPrice('')
      setVariantStockQty('0')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể thêm biến thể.'))
    },
  })

  const updateVariantMutation = useMutation({
    mutationFn: ({
      variantId,
      sku,
      name: vName,
      price,
    }: {
      variantId: number
      sku: string
      name: string
      price: number
    }) => adminCatalogApi.updateVariant(variantId, { sku, name: vName, price }),
    onSuccess: (updated) => {
      invalidateCatalog()
      setEditingVariant(null)
      setActionErr(null)
      setActionMsg(`Đã cập nhật biến thể ${updated.sku}.`)
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể cập nhật biến thể.'))
    },
  })

  const addImageMutation = useMutation({
    mutationFn: ({
      productId,
      url,
      sortOrder,
    }: {
      productId: number
      url: string
      sortOrder: number
    }) => adminCatalogApi.addProductImage(productId, { url, sortOrder }),
    onSuccess: () => {
      invalidateCatalog()
      setActionErr(null)
      setActionMsg('Đã thêm ảnh sản phẩm.')
      setImageUrlInput('')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể thêm ảnh sản phẩm.'))
    },
  })

  const deleteImageMutation = useMutation({
    mutationFn: ({ productId, imageId }: { productId: number; imageId: number }) =>
      adminCatalogApi.deleteProductImage(productId, imageId),
    onSuccess: () => {
      invalidateCatalog()
      setActionErr(null)
      setActionMsg('Đã xóa ảnh sản phẩm.')
    },
    onError: (err) => {
      setActionMsg(null)
      setActionErr(getApiErrorMessage(err, 'Không thể xóa ảnh sản phẩm.'))
    },
  })

  const toggleAllergen = (tag: AllergenTag) => {
    setAllergenTags((prev) =>
      prev.includes(tag) ? prev.filter((item) => item !== tag) : [...prev, tag],
    )
  }

  const handleProductSubmit = (e: FormEvent) => {
    e.preventDefault()
    setActionErr(null)
    setActionMsg(null)
    if (!categoryId) {
      setActionErr('Vui lòng chọn danh mục sản phẩm.')
      return
    }
    saveProductMutation.mutate()
  }

  const handleCreateVariant = (e: FormEvent) => {
    e.preventDefault()
    if (!managingProduct) return
    setActionErr(null)
    setActionMsg(null)
    createVariantMutation.mutate({
      productId: managingProduct.id,
      sku: variantSku.trim(),
      variantName: variantName.trim(),
      price: Number(variantPrice),
      stockQty: Number(variantStockQty || 0),
    })
  }

  const handleFileUpload = async (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0]
    e.target.value = ''
    if (!file || !managingProduct) return

    setUploadingImage(true)
    setActionErr(null)
    setActionMsg(null)
    try {
      const uploadedUrl = await uploadApi.uploadImage(file, 'products')
      await addImageMutation.mutateAsync({
        productId: managingProduct.id,
        url: uploadedUrl,
        sortOrder: Number(imageSortOrder || 0),
      })
    } catch (err) {
      setActionErr(getApiErrorMessage(err, 'Không thể tải ảnh sản phẩm lên Cloudinary.'))
    } finally {
      setUploadingImage(false)
    }
  }

  const handleAddImageUrl = (e: FormEvent) => {
    e.preventDefault()
    if (!managingProduct || !imageUrlInput.trim()) return
    addImageMutation.mutate({
      productId: managingProduct.id,
      url: imageUrlInput.trim(),
      sortOrder: Number(imageSortOrder || 0),
    })
  }

  return (
    <div className="mx-auto max-w-7xl space-y-6 px-4 py-10 sm:px-6 lg:px-8">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <span className="inline-flex h-11 w-11 items-center justify-center rounded-2xl bg-[var(--color-primary)] text-white">
            <Layers className="h-5 w-5" />
          </span>
          <div>
            <h1 className="text-2xl font-bold text-[#12303A]">Quản lý danh mục &amp; sản phẩm</h1>
            <p className="text-sm text-[#4A636C]">
              Quản trị sản phẩm, nhãn dị ứng, biến thể SKU và hình ảnh Cloudinary ({currentUser?.role})
            </p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <Link
            to="/admin/inventory"
            className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
          >
            <Boxes className="h-4 w-4 text-[var(--color-primary)]" />
            Quản lý tồn kho
          </Link>
          <button
            type="button"
            onClick={() =>
              setTaxonomyOpen((prev) => {
                const next = !prev
                if (next) {
                  setCatSlugTouched(false)
                }
                return next
              })
            }
            className="inline-flex h-10 items-center gap-2 rounded-xl border border-[#12303A]/15 bg-white px-4 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
          >
            <FolderPlus className="h-4 w-4 text-[var(--color-primary)]" />
            Danh mục &amp; Thương hiệu
          </button>
          <button
            type="button"
            onClick={openCreateForm}
            className="btn-press inline-flex h-10 items-center gap-2 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" />
            Thêm sản phẩm
          </button>
        </div>
      </div>

      {/* Visible Error & Status Feedback outside modals */}
      {actionErr && (
        <div
          role="alert"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[#FF7A59]/40 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          <div className="flex items-start gap-2">
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0" />
            <span>{actionErr}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo lỗi"
            onClick={() => setActionErr(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {actionMsg && (
        <div
          role="status"
          className="flex items-start justify-between gap-3 rounded-2xl border border-[var(--color-primary)]/25 bg-[var(--color-surface)] p-4 text-sm font-medium text-[#12303A]"
        >
          <div className="flex items-start gap-2">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[var(--color-primary)]" />
            <span>{actionMsg}</span>
          </div>
          <button
            type="button"
            aria-label="Đóng thông báo"
            onClick={() => setActionMsg(null)}
            className="rounded-lg p-1 hover:bg-white/60"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      )}

      {/* Quick Category & Brand Creation */}
      {taxonomyOpen && (
        <section className="grid gap-6 rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-6 md:grid-cols-2">
          <form
            onSubmit={(e) => {
              e.preventDefault()
              createCategoryMutation.mutate({
                parentId: catParentId ? Number(catParentId) : null,
                name: catName.trim(),
                slug: catSlug.trim(),
              })
            }}
            className="space-y-3 rounded-2xl bg-white p-4 border border-[#12303A]/10"
          >
            <h2 className="text-sm font-bold text-[#12303A]">Tạo nhanh danh mục</h2>
            <input
              type="text"
              required
              value={catName}
              onChange={(e) => {
                const next = e.target.value
                setCatName(next)
                if (!catSlugTouched) {
                  setCatSlug(slugifyVietnamese(next))
                }
              }}
              placeholder="Tên danh mục (VD: Sữa tắm dịu nhẹ)"
              className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
            />
            <input
              type="text"
              required
              value={catSlug}
              onChange={(e) => {
                setCatSlug(e.target.value)
                setCatSlugTouched(true)
              }}
              placeholder="Slug danh mục (VD: sua-tam-diu-nhe)"
              className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
            />
            <select
              value={catParentId}
              onChange={(e) => setCatParentId(e.target.value)}
              className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
            >
              <option value="">Danh mục gốc (không có cha)</option>
              {flatCategories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.label}
                </option>
              ))}
            </select>
            <button
              type="submit"
              disabled={createCategoryMutation.isPending}
              className="h-9 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
            >
              Lưu danh mục
            </button>
          </form>

          <form
            onSubmit={(e) => {
              e.preventDefault()
              createBrandMutation.mutate({
                name: brandName.trim(),
                logoUrl: brandLogoUrl.trim() || undefined,
              })
            }}
            className="space-y-3 rounded-2xl bg-white p-4 border border-[#12303A]/10"
          >
            <h2 className="text-sm font-bold text-[#12303A]">Tạo nhanh thương hiệu</h2>
            <input
              type="text"
              required
              value={brandName}
              onChange={(e) => setBrandName(e.target.value)}
              placeholder="Tên thương hiệu (VD: Royal Canin)"
              className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
            />
            <input
              type="url"
              value={brandLogoUrl}
              onChange={(e) => setBrandLogoUrl(e.target.value)}
              placeholder="URL logo HTTPS (tùy chọn)"
              className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
            />
            <button
              type="submit"
              disabled={createBrandMutation.isPending}
              className="h-9 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
            >
              Lưu thương hiệu
            </button>
          </form>
        </section>
      )}

      {/* Product Create / Edit Form */}
      {formOpen && (
        <section className="rounded-3xl border border-[#12303A]/12 bg-white p-6 shadow-sm">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-lg font-bold text-[#12303A]">
              {editingProduct ? `Chỉnh sửa: ${editingProduct.name}` : 'Thêm sản phẩm mới'}
            </h2>
            <button
              type="button"
              onClick={() => {
                setFormOpen(false)
                resetProductForm()
              }}
              className="rounded-xl border border-[#12303A]/15 px-3 py-1.5 text-xs font-semibold text-[#4A636C]"
            >
              Đóng
            </button>
          </div>

          <form onSubmit={handleProductSubmit} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <div>
                <label
                  htmlFor="product-name"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Tên sản phẩm
                </label>
                <input
                  id="product-name"
                  type="text"
                  required
                  value={name}
                  onChange={(e) => {
                    const next = e.target.value
                    setName(next)
                    if (!editingProduct && !productSlugTouched) {
                      setSlug(slugifyVietnamese(next))
                    }
                  }}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 px-3 text-sm"
                />
              </div>

              <div>
                <label
                  htmlFor="product-slug"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Slug
                </label>
                <input
                  id="product-slug"
                  type="text"
                  required
                  value={slug}
                  onChange={(e) => {
                    setSlug(e.target.value)
                    setProductSlugTouched(true)
                  }}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 px-3 text-sm font-mono"
                />
              </div>

              <div>
                <label
                  htmlFor="product-category"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Danh mục
                </label>
                <select
                  id="product-category"
                  required
                  value={categoryId}
                  onChange={(e) => setCategoryId(e.target.value)}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
                >
                  <option value="">-- Chọn danh mục --</option>
                  {flatCategories.map((cat) => (
                    <option key={cat.id} value={cat.id}>
                      {cat.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label
                  htmlFor="product-brand"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Thương hiệu
                </label>
                <select
                  id="product-brand"
                  value={brandId}
                  onChange={(e) => setBrandId(e.target.value)}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
                >
                  <option value="">Không chọn thương hiệu</option>
                  {brands.map((brand) => (
                    <option key={brand.id} value={brand.id}>
                      {brand.name}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label
                  htmlFor="product-species"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Loài phù hợp
                </label>
                <select
                  id="product-species"
                  value={targetSpecies}
                  onChange={(e) => setTargetSpecies(e.target.value as TargetSpecies)}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
                >
                  {(['DOG', 'CAT', 'ALL'] as TargetSpecies[]).map((sp) => (
                    <option key={sp} value={sp}>
                      {TARGET_SPECIES_LABELS[sp]}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label
                  htmlFor="product-age"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Độ tuổi phù hợp
                </label>
                <select
                  id="product-age"
                  value={targetAgeGroup}
                  onChange={(e) => setTargetAgeGroup(e.target.value as TargetAgeGroup)}
                  className="h-10 w-full rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
                >
                  {(['PUPPY_KITTEN', 'ADULT', 'SENIOR', 'ALL'] as TargetAgeGroup[]).map((ag) => (
                    <option key={ag} value={ag}>
                      {TARGET_AGE_LABELS[ag]}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-6">
              <label className="inline-flex items-center gap-2 text-sm font-semibold text-[#12303A]">
                <input
                  type="checkbox"
                  checked={isConsumable}
                  onChange={(e) => setIsConsumable(e.target.checked)}
                  className="h-4 w-4 accent-[var(--color-primary)]"
                />
                <span>Sản phẩm tiêu hao / thực phẩm dinh dưỡng</span>
              </label>

              <div className="flex items-center gap-2">
                <label htmlFor="product-status" className="text-xs font-bold text-[#12303A]">
                  Trạng thái:
                </label>
                <select
                  id="product-status"
                  value={productStatus}
                  onChange={(e) => setProductStatus(e.target.value as ProductStatus)}
                  className="h-9 rounded-xl border border-[#12303A]/15 bg-white px-3 text-xs font-semibold"
                >
                  <option value="ACTIVE">ACTIVE</option>
                  <option value="HIDDEN">HIDDEN</option>
                </select>
              </div>
            </div>

            <div>
              <span className="mb-2 block text-xs font-bold text-[#12303A]">
                Thẻ thành phần dễ gây dị ứng (AllergenTags)
              </span>
              <div className="flex flex-wrap gap-2">
                {ALLERGEN_TAGS.map((tag) => {
                  const selected = allergenTags.includes(tag)
                  return (
                    <button
                      key={tag}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => toggleAllergen(tag)}
                      className={`rounded-full border px-3 py-1 text-xs font-semibold ${
                        selected
                          ? 'border-[var(--color-accent)] bg-[#FFF0EB] text-[var(--color-accent)]'
                          : 'border-[#12303A]/15 bg-white text-[#4A636C]'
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
                <label
                  htmlFor="product-ingredients"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Thành phần chi tiết
                </label>
                <textarea
                  id="product-ingredients"
                  rows={2}
                  value={ingredients}
                  onChange={(e) => setIngredients(e.target.value)}
                  className="w-full rounded-xl border border-[#12303A]/15 p-3 text-sm"
                />
              </div>
              <div>
                <label
                  htmlFor="product-description"
                  className="mb-1 block text-xs font-bold text-[#12303A]"
                >
                  Mô tả sản phẩm
                </label>
                <textarea
                  id="product-description"
                  rows={2}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  className="w-full rounded-xl border border-[#12303A]/15 p-3 text-sm"
                />
              </div>
            </div>

            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => {
                  setFormOpen(false)
                  resetProductForm()
                }}
                className="h-10 rounded-xl border border-[#12303A]/15 px-4 text-xs font-semibold text-[#12303A]"
              >
                Hủy
              </button>
              <button
                type="submit"
                disabled={saveProductMutation.isPending}
                className="btn-press h-10 rounded-xl bg-[var(--color-primary)] px-5 text-xs font-semibold text-white"
              >
                Lưu sản phẩm
              </button>
            </div>
          </form>
        </section>
      )}

      {/* Search & Status Filter */}
      <section className="flex flex-wrap items-center gap-3 rounded-2xl border border-[#12303A]/10 bg-white p-4">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-[#4A636C]" />
          <input
            type="search"
            aria-label="Tìm kiếm sản phẩm quản trị"
            value={searchText}
            onChange={(e) => {
              setSearchText(e.target.value)
              setPage(0)
            }}
            placeholder="Tìm theo tên sản phẩm, slug..."
            className="h-10 w-full rounded-xl border border-[#12303A]/15 pr-3 pl-9 text-sm"
          />
        </div>
        <select
          aria-label="Lọc trạng thái sản phẩm"
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value as ProductStatus | '')
            setPage(0)
          }}
          className="h-10 rounded-xl border border-[#12303A]/15 bg-white px-3 text-sm"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">ACTIVE (Đang bán)</option>
          <option value="HIDDEN">HIDDEN (Đang ẩn)</option>
        </select>
      </section>

      {/* Product List */}
      {productsQuery.isLoading ? (
        <div className="rounded-3xl border border-[#12303A]/10 bg-[var(--color-surface-alt)] p-10 text-center text-sm font-semibold text-[#4A636C]">
          Đang tải danh sách sản phẩm...
        </div>
      ) : productsQuery.isError ? (
        <div
          role="alert"
          className="rounded-2xl border border-[#FF7A59]/35 bg-[#FFF0EB] p-4 text-sm font-medium text-[#9A3412]"
        >
          {getApiErrorMessage(productsQuery.error, 'Không thể tải danh sách sản phẩm quản trị.')}
        </div>
      ) : products.length === 0 ? (
        <div className="rounded-3xl border border-dashed border-[#12303A]/20 bg-[#FAFCFC] p-12 text-center text-sm font-semibold text-[#4A636C]">
          Chưa có sản phẩm nào phù hợp.
        </div>
      ) : (
        <div className="space-y-4">
          {products.map((product) => {
            const isHidden = product.status === 'HIDDEN'
            const isConfirmingDelete = confirmDeleteId === product.id
            return (
              <article
                key={product.id}
                className="rounded-3xl border border-[#12303A]/10 bg-white p-5 shadow-xs"
              >
                <div className="flex flex-col justify-between gap-4 lg:flex-row lg:items-center">
                  <div className="flex items-start gap-4">
                    <div className="h-16 w-16 shrink-0 overflow-hidden rounded-2xl bg-[var(--color-surface)] flex items-center justify-center">
                      {product.thumbnailUrl ? (
                        <img
                          src={product.thumbnailUrl}
                          alt={product.name}
                          className="h-full w-full object-cover"
                        />
                      ) : (
                        <Tag className="h-6 w-6 text-[var(--color-primary)]" />
                      )}
                    </div>

                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <h3 className="text-base font-bold text-[#12303A]">{product.name}</h3>
                        <span
                          className={`rounded-full px-2.5 py-0.5 text-[11px] font-bold ${
                            isHidden
                              ? 'bg-[#F3F6F7] text-[#4A636C]'
                              : 'bg-[var(--color-surface)] text-[var(--color-primary)]'
                          }`}
                        >
                          {product.status}
                        </span>
                      </div>
                      <p className="mt-1 text-xs text-[#4A636C]">
                        {product.categoryName}
                        {product.brandName ? ` · ${product.brandName}` : ''} ·{' '}
                        {TARGET_SPECIES_LABELS[product.targetSpecies]} ·{' '}
                        <span className="font-semibold text-[#12303A]">
                          {formatPriceRange(product.minPrice, product.maxPrice)}
                        </span>{' '}
                        · Tồn kho: {product.totalStock} sản phẩm ({product.variants.length} biến thể)
                      </p>
                      {product.allergenTags.length > 0 && (
                        <div className="mt-2 flex flex-wrap gap-1">
                          {product.allergenTags.map((tag) => (
                            <span
                              key={tag}
                              className="rounded-full bg-[#FFF0EB] px-2 py-0.5 text-[10px] font-bold text-[var(--color-accent)]"
                            >
                              {ALLERGEN_LABELS[tag] ?? tag}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    <button
                      type="button"
                      onClick={() => openEditForm(product)}
                      className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[var(--color-surface)]"
                    >
                      <Pencil className="h-3.5 w-3.5" />
                      Sửa
                    </button>

                    <button
                      type="button"
                      onClick={() =>
                        statusMutation.mutate({
                          id: product.id,
                          status: isHidden ? 'ACTIVE' : 'HIDDEN',
                        })
                      }
                      className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A] hover:bg-[#F3F6F7]"
                    >
                      {isHidden ? (
                        <>
                          <Eye className="h-3.5 w-3.5 text-[var(--color-primary)]" />
                          Hiện sản phẩm
                        </>
                      ) : (
                        <>
                          <EyeOff className="h-3.5 w-3.5 text-[#4A636C]" />
                          Ẩn sản phẩm
                        </>
                      )}
                    </button>

                    <button
                      type="button"
                      onClick={() => {
                        setEditingVariant(null)
                        setManagingProductId((prev) =>
                          prev === product.id ? null : product.id,
                        )
                      }}
                      className="inline-flex h-9 items-center gap-1.5 rounded-xl bg-[var(--color-surface)] px-3 text-xs font-semibold text-[var(--color-primary)]"
                    >
                      <ImagePlus className="h-3.5 w-3.5" />
                      Biến thể &amp; Ảnh
                    </button>

                    {isAdmin &&
                      (isConfirmingDelete ? (
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => deleteMutation.mutate(product.id)}
                            className="inline-flex h-9 items-center rounded-xl bg-[#9A3412] px-3 text-xs font-semibold text-white"
                          >
                            Xác nhận xóa
                          </button>
                          <button
                            type="button"
                            onClick={() => setConfirmDeleteId(null)}
                            className="inline-flex h-9 items-center rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A]"
                          >
                            Hủy
                          </button>
                        </div>
                      ) : (
                        <button
                          type="button"
                          onClick={() => setConfirmDeleteId(product.id)}
                          className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-[#FF7A59]/35 bg-[#FFF0EB] px-3 text-xs font-semibold text-[#9A3412]"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                          Xóa sản phẩm
                        </button>
                      ))}
                  </div>
                </div>
              </article>
            )
          })}
        </div>
      )}

      {/* Variants & Images Management Panel */}
      {managingProduct && (
        <section className="rounded-3xl border border-[var(--color-primary)]/30 bg-[var(--color-surface-alt)] p-6 space-y-6">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-[#12303A]">
                Quản lý Biến thể &amp; Hình ảnh — {managingProduct.name}
              </h2>
              <p className="text-xs text-[#4A636C]">
                Tạo SKU mới, cập nhật giá bán hoặc tải ảnh sản phẩm qua Cloudinary signed upload.
              </p>
            </div>
            <button
              type="button"
              onClick={() => {
                setEditingVariant(null)
                setManagingProductId(null)
              }}
              className="rounded-xl border border-[#12303A]/15 bg-white px-3 py-1.5 text-xs font-semibold text-[#12303A]"
            >
              Đóng bảng
            </button>
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            {/* Variants Column */}
            <div className="space-y-4 rounded-2xl border border-[#12303A]/10 bg-white p-4">
              <h3 className="text-sm font-bold text-[#12303A]">Danh sách biến thể SKU</h3>

              {managingProduct.variants.length === 0 ? (
                <p className="text-xs text-[#4A636C]">Chưa có biến thể nào.</p>
              ) : (
                <div className="space-y-2">
                  {managingProduct.variants.map((v) => (
                    <div
                      key={v.id}
                      className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-[#12303A]/10 p-3 text-xs"
                    >
                      <div>
                        <span className="font-mono font-bold text-[#12303A]">{v.sku}</span> ·{' '}
                        <span className="font-semibold">{v.name}</span>
                        <div className="text-[#4A636C]">
                          {formatVnd(v.price)} · Tồn: {v.stockQty}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setEditingVariant(v)
                          setEditVariantSku(v.sku)
                          setEditVariantName(v.name)
                          setEditVariantPrice(String(v.price))
                        }}
                        className="rounded-lg border border-[#12303A]/15 px-2.5 py-1 font-semibold text-[#12303A]"
                      >
                        Sửa SKU
                      </button>
                    </div>
                  ))}
                </div>
              )}

              {editingVariant && (
                <form
                  onSubmit={(e) => {
                    e.preventDefault()
                    updateVariantMutation.mutate({
                      variantId: editingVariant.id,
                      sku: editVariantSku.trim(),
                      name: editVariantName.trim(),
                      price: Number(editVariantPrice),
                    })
                  }}
                  className="space-y-2 rounded-xl border border-[var(--color-primary)]/25 bg-[var(--color-surface-alt)] p-3"
                >
                  <p className="text-xs font-bold text-[#12303A]">
                    Cập nhật SKU: {editingVariant.sku}
                  </p>
                  <div className="grid grid-cols-3 gap-2">
                    <input
                      type="text"
                      required
                      value={editVariantSku}
                      onChange={(e) => setEditVariantSku(e.target.value)}
                      placeholder="SKU"
                      className="h-9 rounded-lg border border-[#12303A]/15 bg-white px-2 text-xs"
                    />
                    <input
                      type="text"
                      required
                      value={editVariantName}
                      onChange={(e) => setEditVariantName(e.target.value)}
                      placeholder="Tên biến thể"
                      className="h-9 rounded-lg border border-[#12303A]/15 bg-white px-2 text-xs"
                    />
                    <input
                      type="number"
                      min={0}
                      required
                      value={editVariantPrice}
                      onChange={(e) => setEditVariantPrice(e.target.value)}
                      placeholder="Giá"
                      className="h-9 rounded-lg border border-[#12303A]/15 bg-white px-2 text-xs"
                    />
                  </div>
                  <div className="flex gap-2">
                    <button
                      type="submit"
                      className="h-8 rounded-lg bg-[var(--color-primary)] px-3 text-xs font-semibold text-white"
                    >
                      Lưu biến thể
                    </button>
                    <button
                      type="button"
                      onClick={() => setEditingVariant(null)}
                      className="h-8 rounded-lg border border-[#12303A]/15 bg-white px-3 text-xs font-semibold"
                    >
                      Hủy
                    </button>
                  </div>
                </form>
              )}

              <form onSubmit={handleCreateVariant} className="space-y-3 border-t pt-3">
                <h4 className="text-xs font-bold text-[#12303A]">Thêm biến thể mới</h4>
                <div className="grid gap-3 sm:grid-cols-2">
                  <div>
                    <label htmlFor="variant-sku" className="mb-1 block text-xs font-semibold">
                      Mã SKU
                    </label>
                    <input
                      id="variant-sku"
                      type="text"
                      required
                      value={variantSku}
                      onChange={(e) => setVariantSku(e.target.value)}
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />
                  </div>
                  <div>
                    <label htmlFor="variant-name" className="mb-1 block text-xs font-semibold">
                      Tên biến thể
                    </label>
                    <input
                      id="variant-name"
                      type="text"
                      required
                      value={variantName}
                      onChange={(e) => setVariantName(e.target.value)}
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />
                  </div>
                  <div>
                    <label htmlFor="variant-price" className="mb-1 block text-xs font-semibold">
                      Giá bán (VND)
                    </label>
                    <input
                      id="variant-price"
                      type="number"
                      min={0}
                      required
                      value={variantPrice}
                      onChange={(e) => setVariantPrice(e.target.value)}
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />
                  </div>
                  <div>
                    <label htmlFor="variant-stock" className="mb-1 block text-xs font-semibold">
                      Tồn kho ban đầu
                    </label>
                    <input
                      id="variant-stock"
                      type="number"
                      min={0}
                      value={variantStockQty}
                      onChange={(e) => setVariantStockQty(e.target.value)}
                      className="h-9 w-full rounded-xl border border-[#12303A]/15 px-3 text-xs"
                    />
                  </div>
                </div>
                <button
                  type="submit"
                  disabled={createVariantMutation.isPending}
                  className="h-9 rounded-xl bg-[var(--color-primary)] px-4 text-xs font-semibold text-white"
                >
                  Thêm biến thể
                </button>
              </form>
            </div>

            {/* Images Column */}
            <div className="space-y-4 rounded-2xl border border-[#12303A]/10 bg-white p-4">
              <h3 className="text-sm font-bold text-[#12303A]">Hình ảnh sản phẩm</h3>

              {managingProduct.images.length === 0 ? (
                <p className="text-xs text-[#4A636C]">Chưa có ảnh nào.</p>
              ) : (
                <div className="grid grid-cols-3 gap-3">
                  {managingProduct.images.map((img) => (
                    <div
                      key={img.id}
                      className="group relative overflow-hidden rounded-xl border border-[#12303A]/10"
                    >
                      <img
                        src={img.url}
                        alt={managingProduct.name}
                        className="aspect-square w-full object-cover"
                      />
                      <button
                        type="button"
                        onClick={() =>
                          deleteImageMutation.mutate({
                            productId: managingProduct.id,
                            imageId: img.id,
                          })
                        }
                        className="absolute top-1.5 right-1.5 rounded-lg bg-[#12303A]/80 px-2 py-1 text-[10px] font-semibold text-white"
                      >
                        Xóa ảnh
                      </button>
                    </div>
                  ))}
                </div>
              )}

              <div className="space-y-3 border-t pt-3">
                <div className="flex items-center gap-3">
                  <label
                    htmlFor="product-image-upload"
                    className="inline-flex cursor-pointer items-center gap-2 rounded-xl bg-[var(--color-surface)] px-3.5 py-2 text-xs font-semibold text-[var(--color-primary)]"
                  >
                    <Upload className="h-3.5 w-3.5" />
                    <span>
                      {uploadingImage
                        ? 'Đang tải ảnh lên...'
                        : 'Tải ảnh sản phẩm lên Cloudinary'}
                    </span>
                    <input
                      id="product-image-upload"
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      onChange={handleFileUpload}
                      className="sr-only"
                    />
                  </label>
                  <input
                    type="number"
                    min={0}
                    aria-label="Thứ tự ảnh"
                    value={imageSortOrder}
                    onChange={(e) => setImageSortOrder(e.target.value)}
                    className="h-9 w-20 rounded-xl border border-[#12303A]/15 px-2 text-xs"
                    placeholder="Thứ tự"
                  />
                </div>

                <form onSubmit={handleAddImageUrl} className="flex gap-2">
                  <input
                    type="url"
                    value={imageUrlInput}
                    onChange={(e) => setImageUrlInput(e.target.value)}
                    placeholder="Hoặc dán URL HTTPS trực tiếp..."
                    className="h-9 flex-1 rounded-xl border border-[#12303A]/15 px-3 text-xs"
                  />
                  <button
                    type="submit"
                    disabled={addImageMutation.isPending}
                    className="h-9 rounded-xl border border-[#12303A]/15 px-3 text-xs font-semibold text-[#12303A]"
                  >
                    Thêm ảnh URL
                  </button>
                </form>
              </div>
            </div>
          </div>
        </section>
      )}

      {totalPages > 1 && (
        <div className="flex items-center justify-between rounded-2xl border border-[#12303A]/10 bg-white px-4 py-3 text-xs">
          <span>
            Trang {page + 1} / {totalPages} ({meta?.total ?? 0} sản phẩm)
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page === 0}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-[#12303A]/15 px-3 py-1 font-semibold disabled:opacity-40"
            >
              Trang sau
            </button>
          </div>
        </div>
      )}
    </div>
  )
}
