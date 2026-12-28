package com.petcare.catalog.service;

import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import com.petcare.catalog.dto.BrandResponse;
import com.petcare.catalog.dto.CategoryResponse;
import com.petcare.catalog.dto.ProductDetailResponse;
import com.petcare.catalog.dto.ProductRatingStats;
import com.petcare.catalog.dto.ProductSummaryResponse;
import com.petcare.catalog.repository.BrandRepository;
import com.petcare.catalog.repository.CategoryRepository;
import com.petcare.catalog.repository.ProductImageRepository;
import com.petcare.catalog.repository.ProductRepository;
import com.petcare.catalog.repository.ProductVariantRepository;
import com.petcare.catalog.repository.PublicProductSearchRepository;
import com.petcare.catalog.repository.PublicProductSearchRepository.SearchCriteria;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.validation.InputValidationSupport;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only storefront service for public categories, brands, product search, and product details.
 */
@Service
public class PublicCatalogService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORTS = Set.of("newest", "price_asc", "price_desc", "name_asc");

    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductImageRepository productImageRepository;
    private final PublicProductSearchRepository publicProductSearchRepository;
    private final ProductReviewService productReviewService;

    public PublicCatalogService(
            CategoryRepository categoryRepository,
            BrandRepository brandRepository,
            ProductRepository productRepository,
            ProductVariantRepository productVariantRepository,
            ProductImageRepository productImageRepository,
            PublicProductSearchRepository publicProductSearchRepository,
            ProductReviewService productReviewService
    ) {
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.productImageRepository = productImageRepository;
        this.publicProductSearchRepository = publicProductSearchRepository;
        this.productReviewService = productReviewService;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        List<Category> categories = categoryRepository.findAllByOrderByIdAsc();
        Map<Long, List<Category>> childrenByParentId = new LinkedHashMap<>();
        for (Category category : categories) {
            Long parentId = category.getParent() != null ? category.getParent().getId() : null;
            childrenByParentId.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category);
        }
        return buildCategoryTree(null, childrenByParentId);
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> listBrands() {
        return brandRepository.findAllByOrderByNameAscIdAsc().stream()
                .map(BrandResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<ProductSummaryResponse> listProducts(
            String query,
            Long categoryId,
            Long brandId,
            TargetSpecies species,
            TargetAgeGroup ageGroup,
            Long minPrice,
            Long maxPrice,
            List<String> excludeAllergens,
            String sort,
            int page,
            int size
    ) {
        validatePriceRange(minPrice, maxPrice);
        String normalizedSort = normalizeAndValidateSort(sort);
        List<String> normalizedExcludedAllergens = normalizeAndValidateExcludedAllergens(excludeAllergens);
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);

        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        Pageable pageable = PageRequest.of(safePage, safeSize);

        List<Long> categoryIds = categoryId != null ? collectCategoryHierarchyIds(categoryId) : null;
        SearchCriteria criteria = new SearchCriteria(
                normalizedQuery,
                categoryIds,
                brandId,
                species,
                ageGroup,
                minPrice,
                maxPrice,
                normalizedExcludedAllergens,
                normalizedSort
        );

        Page<Long> idPage = publicProductSearchRepository.searchActiveProductIds(criteria, pageable);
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
        Map<Long, ProductRatingStats> ratingsByProductId = productReviewService.getRatingStatsByProductIds(productIds);

        List<ProductSummaryResponse> items = new ArrayList<>(productIds.size());
        for (Long productId : productIds) {
            Product product = productsById.get(productId);
            if (product != null) {
                items.add(ProductSummaryResponse.from(
                        product,
                        variantsByProductId.getOrDefault(productId, List.of()),
                        imagesByProductId.getOrDefault(productId, List.of()),
                        ratingsByProductId.getOrDefault(productId, ProductRatingStats.DEFAULT_FIVE_STAR)
                ));
            }
        }
        return new PageImpl<>(items, pageable, idPage.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductBySlug(String slug) {
        String normalizedSlug = InputValidationSupport.normalizeOptionalText(slug);
        if (normalizedSlug == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm");
        }
        Product product = productRepository.findActiveDetailBySlug(normalizedSlug, ProductStatus.ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy sản phẩm"));

        List<ProductVariant> variants = productVariantRepository.findByProductIdOrderByIdAsc(product.getId());
        List<ProductImage> images = productImageRepository.findByProductIdOrderBySortOrderAscIdAsc(product.getId());
        ProductRatingStats ratingStats = productReviewService
                .getRatingStatsByProductIds(List.of(product.getId()))
                .getOrDefault(product.getId(), ProductRatingStats.DEFAULT_FIVE_STAR);
        return ProductDetailResponse.from(product, variants, images, ratingStats);
    }

    private List<CategoryResponse> buildCategoryTree(
            Long parentId,
            Map<Long, List<Category>> childrenByParentId
    ) {
        List<Category> children = childrenByParentId.getOrDefault(parentId, List.of());
        return children.stream()
                .map(category -> new CategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getSlug(),
                        parentId,
                        buildCategoryTree(category.getId(), childrenByParentId)
                ))
                .toList();
    }

    private List<Long> collectCategoryHierarchyIds(Long rootCategoryId) {
        List<Category> categories = categoryRepository.findAllByOrderByIdAsc();
        Map<Long, List<Long>> childIdsByParentId = new LinkedHashMap<>();
        for (Category category : categories) {
            if (category.getParent() != null) {
                childIdsByParentId
                        .computeIfAbsent(category.getParent().getId(), key -> new ArrayList<>())
                        .add(category.getId());
            }
        }

        Set<Long> collected = new LinkedHashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(rootCategoryId);
        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            if (collected.add(currentId)) {
                queue.addAll(childIdsByParentId.getOrDefault(currentId, List.of()));
            }
        }
        return List.copyOf(collected);
    }

    private void validatePriceRange(Long minPrice, Long maxPrice) {
        if (minPrice != null && minPrice < 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Giá tối thiểu phải lớn hơn hoặc bằng 0");
        }
        if (maxPrice != null && maxPrice < 0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Giá tối đa phải lớn hơn hoặc bằng 0");
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Giá tối thiểu không được lớn hơn giá tối đa");
        }
    }

    private String normalizeAndValidateSort(String rawSort) {
        String normalized = InputValidationSupport.normalizeOptionalText(rawSort);
        if (normalized == null) {
            return "newest";
        }
        if (!ALLOWED_SORTS.contains(normalized)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Tùy chọn sắp xếp không được hỗ trợ: " + normalized);
        }
        return normalized;
    }

    private List<String> normalizeAndValidateExcludedAllergens(List<String> rawAllergens) {
        if (rawAllergens == null || rawAllergens.isEmpty()) {
            return List.of();
        }
        if (rawAllergens.size() == 1 && rawAllergens.getFirst() != null && rawAllergens.getFirst().isEmpty()) {
            return List.of();
        }
        return InputValidationSupport.normalizeAndValidateAllergenTags(rawAllergens);
    }
}
