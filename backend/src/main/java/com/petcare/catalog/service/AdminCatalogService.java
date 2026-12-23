package com.petcare.catalog.service;

import com.petcare.catalog.domain.Brand;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.InventoryMovement;
import com.petcare.catalog.domain.InventoryMovementReason;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.dto.AdminBrandRequest;
import com.petcare.catalog.dto.AdminCategoryRequest;
import com.petcare.catalog.dto.AdminCreateVariantRequest;
import com.petcare.catalog.dto.AdminProductImageRequest;
import com.petcare.catalog.dto.AdminProductRequest;
import com.petcare.catalog.dto.AdminProductResponse;
import com.petcare.catalog.dto.AdminProductStatusRequest;
import com.petcare.catalog.dto.AdminUpdateVariantRequest;
import com.petcare.catalog.dto.BrandResponse;
import com.petcare.catalog.dto.CategoryResponse;
import com.petcare.catalog.dto.ProductImageResponse;
import com.petcare.catalog.dto.ProductVariantResponse;
import com.petcare.catalog.repository.AdminProductSearchRepository;
import com.petcare.catalog.repository.BrandRepository;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.InventoryMovementRepository;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.user.domain.User;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin and sales service for catalog categories, brands, products, SKU variants, and images.
 */
@Service
public class AdminCatalogService {

    private static final int MAX_PAGE_SIZE = 100;

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductImageRepository productImageRepository;
    private final InventoryMovementRepository inventoryMovementRepository;
    private final AdminProductSearchRepository adminProductSearchRepository;
    private final UserRepository userRepository;

    public AdminCatalogService(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            ProductImageRepository productImageRepository,
            InventoryMovementRepository inventoryMovementRepository,
            AdminProductSearchRepository adminProductSearchRepository,
            UserRepository userRepository
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.productImageRepository = productImageRepository;
        this.inventoryMovementRepository = inventoryMovementRepository;
        this.adminProductSearchRepository = adminProductSearchRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CategoryResponse createCategory(AdminCategoryRequest request) {
        Category category = new Category();
        applyCategoryRequest(category, request, null);
        Category saved = saveCategoryWithConflictGuard(category);
        return toCategoryResponse(saved);
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, AdminCategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy danh mục"));
        applyCategoryRequest(category, request, id);
        Category saved = saveCategoryWithConflictGuard(category);
        return toCategoryResponse(saved);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy danh mục"));
        if (categoryRepository.existsByParentId(id)) {
            throw new AppException(ErrorCode.CONFLICT, "Không thể xóa danh mục đang có danh mục con");
        }
        if (productRepository.existsByCategoryIdAndDeletedAtIsNull(id)) {
            throw new AppException(ErrorCode.CONFLICT, "Không thể xóa danh mục đang có sản phẩm");
        }
        try {
            categoryRepository.delete(category);
            categoryRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.CONFLICT, "Không thể xóa danh mục đang được sản phẩm sử dụng");
        }
    }

    @Transactional
    public BrandResponse createBrand(AdminBrandRequest request) {
        Brand brand = new Brand();
        applyBrandRequest(brand, request, null);
        Brand saved = saveBrandWithConflictGuard(brand);
        return BrandResponse.from(saved);
    }

    @Transactional
    public BrandResponse updateBrand(Long id, AdminBrandRequest request) {
        Brand brand = brandRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thương hiệu"));
        applyBrandRequest(brand, request, id);
        Brand saved = saveBrandWithConflictGuard(brand);
        return BrandResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<AdminProductResponse> listProducts(ProductStatus status, String query, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        Pageable pageable = PageRequest.of(safePage, safeSize);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);

        Page<Long> idPage = adminProductSearchRepository.searchAdminProductIds(status, normalizedQuery, pageable);
        if (idPage.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, idPage.getTotalElements());
        }

        List<Long> productIds = idPage.getContent();
        Map<Long, Product> productsById = productRepository.findWithCategoryAndBrandByIdIn(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        Map<Long, List<ProductVariant>> variantsByProductId = productVariantRepository
                .findByProductIdInOrderByIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(variant -> variant.getProduct().getId()));
        Map<Long, List<ProductImage>> imagesByProductId = productImageRepository
                .findByProductIdInOrderBySortOrderAscIdAsc(productIds).stream()
                .collect(Collectors.groupingBy(image -> image.getProduct().getId()));

        List<AdminProductResponse> items = new ArrayList<>(productIds.size());
        for (Long productId : productIds) {
            Product product = productsById.get(productId);
            if (product != null) {
                items.add(AdminProductResponse.from(
                        product,
                        variantsByProductId.getOrDefault(productId, List.of()),
                        imagesByProductId.getOrDefault(productId, List.of())
                ));
            }
        }
        return new PageImpl<>(items, pageable, idPage.getTotalElements());
    }

    @Transactional
    public AdminProductResponse createProduct(AdminProductRequest request) {
        Product product = new Product();
        applyProductRequest(product, request, null);
        product.setStatus(request.status() != null ? request.status() : ProductStatus.ACTIVE);
        product.setConsumable(request.isConsumable() != null ? request.isConsumable() : true);
        Product saved = saveProductWithConflictGuard(product);
        return AdminProductResponse.from(saved, List.of(), List.of());
    }

    @Transactional
    public AdminProductResponse updateProduct(Long id, AdminProductRequest request) {
        Product product = findNonDeletedProduct(id);
        applyProductRequest(product, request, id);
        if (request.status() != null) {
            product.setStatus(request.status());
        }
        if (request.isConsumable() != null) {
            product.setConsumable(request.isConsumable());
        }
        Product saved = saveProductWithConflictGuard(product);
        return toAdminProductResponse(saved);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findNonDeletedProduct(id);
        product.setDeletedAt(Instant.now());
        productRepository.save(product);
    }

    @Transactional
    public AdminProductResponse updateProductStatus(Long id, AdminProductStatusRequest request) {
        Product product = findNonDeletedProduct(id);
        product.setStatus(request.status());
        Product saved = productRepository.saveAndFlush(product);
        return toAdminProductResponse(saved);
    }

    @Transactional
    public ProductVariantResponse createVariant(
            Long productId,
            AdminCreateVariantRequest request,
            AuthPrincipal principal
    ) {
        Product product = findNonDeletedProduct(productId);
        String sku = request.sku().trim();
        if (productVariantRepository.existsBySku(sku)) {
            throw new AppException(ErrorCode.CONFLICT, "Mã SKU phân loại đã tồn tại");
        }

        int initialStock = request.stockQty() != null ? request.stockQty() : 0;
        ProductVariant variant = new ProductVariant();
        variant.setProduct(product);
        variant.setSku(sku);
        variant.setName(request.name().trim());
        variant.setPrice(request.price());
        variant.setStockQty(initialStock);

        ProductVariant saved = saveVariantWithConflictGuard(variant);
        if (initialStock > 0) {
            User actor = principal != null ? userRepository.findById(principal.userId()).orElse(null) : null;
            InventoryMovement movement = new InventoryMovement();
            movement.setVariant(saved);
            movement.setDelta(initialStock);
            movement.setReason(InventoryMovementReason.IMPORT);
            movement.setNote("Initial stock on variant creation");
            movement.setCreatedBy(actor);
            inventoryMovementRepository.save(movement);
        }
        return ProductVariantResponse.from(saved);
    }

    @Transactional
    public ProductVariantResponse updateVariant(Long variantId, AdminUpdateVariantRequest request) {
        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy phân loại sản phẩm"));
        if (variant.getProduct().getDeletedAt() != null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm");
        }

        String sku = request.sku().trim();
        productVariantRepository.findBySku(sku)
                .filter(existing -> !existing.getId().equals(variantId))
                .ifPresent(existing -> {
                    throw new AppException(ErrorCode.CONFLICT, "Mã SKU phân loại đã tồn tại");
                });

        variant.setSku(sku);
        variant.setName(request.name().trim());
        variant.setPrice(request.price());

        ProductVariant saved = saveVariantWithConflictGuard(variant);
        return ProductVariantResponse.from(saved);
    }

    @Transactional
    public ProductImageResponse addProductImage(Long productId, AdminProductImageRequest request) {
        Product product = findNonDeletedProduct(productId);
        String validatedUrl = InputValidationSupport.validateHttpUrl(request.url(), "URL hình ảnh");

        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setUrl(validatedUrl);
        image.setSortOrder(request.sortOrder() != null ? request.sortOrder() : 0);
        return ProductImageResponse.from(productImageRepository.save(image));
    }

    @Transactional
    public void deleteProductImage(Long productId, Long imageId) {
        findNonDeletedProduct(productId);
        ProductImage image = productImageRepository.findByIdAndProductId(imageId, productId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy hình ảnh sản phẩm"));
        productImageRepository.delete(image);
    }

    private void applyCategoryRequest(Category category, AdminCategoryRequest request, Long currentCategoryId) {
        String slug = request.slug().trim();
        categoryRepository.findBySlug(slug)
                .filter(existing -> currentCategoryId == null || !existing.getId().equals(currentCategoryId))
                .ifPresent(existing -> {
                    throw new AppException(ErrorCode.CONFLICT, "Đường dẫn (slug) danh mục đã tồn tại");
                });

        Category parent = resolveParentCategory(currentCategoryId, request.parentId());
        category.setParent(parent);
        category.setName(request.name().trim());
        category.setSlug(slug);
    }

    private Category resolveParentCategory(Long currentCategoryId, Long parentId) {
        if (parentId == null) {
            return null;
        }
        if (currentCategoryId != null && currentCategoryId.equals(parentId)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Danh mục không thể là danh mục cha của chính nó");
        }
        Category parent = categoryRepository.findById(parentId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy danh mục cha"));

        if (currentCategoryId != null) {
            Set<Long> visited = new HashSet<>();
            Category cursor = parent;
            while (cursor != null) {
                if (currentCategoryId.equals(cursor.getId())) {
                    throw new AppException(ErrorCode.VALIDATION_ERROR, "Cấu trúc danh mục cha-con không được tạo vòng lặp");
                }
                if (!visited.add(cursor.getId())) {
                    break;
                }
                cursor = cursor.getParent();
            }
        }
        return parent;
    }

    private void applyBrandRequest(Brand brand, AdminBrandRequest request, Long currentBrandId) {
        String name = request.name().trim();
        brandRepository.findByNameIgnoreCase(name)
                .filter(existing -> currentBrandId == null || !existing.getId().equals(currentBrandId))
                .ifPresent(existing -> {
                    throw new AppException(ErrorCode.CONFLICT, "Tên thương hiệu đã tồn tại");
                });

        brand.setName(name);
        brand.setLogoUrl(InputValidationSupport.validateOptionalHttpUrl(request.logoUrl(), "URL logo"));
    }

    private void applyProductRequest(Product product, AdminProductRequest request, Long currentProductId) {
        String slug = request.slug().trim();
        productRepository.findBySlug(slug)
                .filter(existing -> currentProductId == null || !existing.getId().equals(currentProductId))
                .ifPresent(existing -> {
                    throw new AppException(ErrorCode.CONFLICT, "Đường dẫn (slug) sản phẩm đã tồn tại");
                });

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy danh mục"));
        Brand brand = request.brandId() == null
                ? null
                : brandRepository.findById(request.brandId())
                        .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thương hiệu"));

        List<String> normalizedAllergens = InputValidationSupport.normalizeAndValidateAllergenTags(
                request.allergenTags()
        );

        product.setCategory(category);
        product.setBrand(brand);
        product.setName(request.name().trim());
        product.setSlug(slug);
        product.setDescription(InputValidationSupport.normalizeOptionalText(request.description()));
        product.setTargetSpecies(request.targetSpecies());
        product.setTargetAgeGroup(request.targetAgeGroup());
        product.setAllergenTags(normalizedAllergens);
        product.setIngredients(InputValidationSupport.normalizeOptionalText(request.ingredients()));
    }

    private Product findNonDeletedProduct(Long id) {
        return productRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    private AdminProductResponse toAdminProductResponse(Product product) {
        List<ProductVariant> variants = productVariantRepository.findByProductIdOrderByIdAsc(product.getId());
        List<ProductImage> images = productImageRepository.findByProductIdOrderBySortOrderAscIdAsc(product.getId());
        return AdminProductResponse.from(product, variants, images);
    }

    private CategoryResponse toCategoryResponse(Category category) {
        Long parentId = category.getParent() != null ? category.getParent().getId() : null;
        return new CategoryResponse(category.getId(), category.getName(), category.getSlug(), parentId, List.of());
    }

    private Category saveCategoryWithConflictGuard(Category category) {
        try {
            return categoryRepository.saveAndFlush(category);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.CONFLICT, "Đường dẫn (slug) danh mục đã tồn tại");
        }
    }

    private Brand saveBrandWithConflictGuard(Brand brand) {
        try {
            return brandRepository.saveAndFlush(brand);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.CONFLICT, "Tên thương hiệu đã tồn tại");
        }
    }

    private Product saveProductWithConflictGuard(Product product) {
        try {
            return productRepository.saveAndFlush(product);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.CONFLICT, "Đường dẫn (slug) sản phẩm đã tồn tại");
        }
    }

    private ProductVariant saveVariantWithConflictGuard(ProductVariant variant) {
        try {
            return productVariantRepository.saveAndFlush(variant);
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(ErrorCode.CONFLICT, "Mã SKU phân loại đã tồn tại");
        }
    }
}
