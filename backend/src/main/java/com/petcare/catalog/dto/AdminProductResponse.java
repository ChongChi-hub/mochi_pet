package com.petcare.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.catalog.domain.Brand;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import java.time.Instant;
import java.util.List;

/**
 * Admin/Sales catalog product representation including visibility status, variants, and images.
 */
public record AdminProductResponse(
        Long id,
        String name,
        String slug,
        String description,
        Long categoryId,
        String categoryName,
        String categorySlug,
        Long brandId,
        String brandName,
        String brandLogoUrl,
        TargetSpecies targetSpecies,
        TargetAgeGroup targetAgeGroup,
        @JsonProperty("isConsumable") boolean isConsumable,
        List<String> allergenTags,
        String ingredients,
        ProductStatus status,
        Long minPrice,
        Long maxPrice,
        Integer totalStock,
        String thumbnailUrl,
        List<ProductVariantResponse> variants,
        List<ProductImageResponse> images,
        Instant createdAt
) {
    public static AdminProductResponse from(
            Product product,
            List<ProductVariant> variants,
            List<ProductImage> images
    ) {
        Category category = product.getCategory();
        Brand brand = product.getBrand();
        int totalStock = variants.stream()
                .mapToInt(variant -> variant.getStockQty() != null ? variant.getStockQty() : 0)
                .sum();
        String thumbnailUrl = images.isEmpty() ? null : images.getFirst().getUrl();

        return new AdminProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                category.getId(),
                category.getName(),
                category.getSlug(),
                brand != null ? brand.getId() : null,
                brand != null ? brand.getName() : null,
                brand != null ? brand.getLogoUrl() : null,
                product.getTargetSpecies(),
                product.getTargetAgeGroup(),
                product.isConsumable(),
                List.copyOf(product.getAllergenTags()),
                product.getIngredients(),
                product.getStatus(),
                ProductVariantResponse.minPrice(variants),
                ProductVariantResponse.maxPrice(variants),
                totalStock,
                thumbnailUrl,
                ProductVariantResponse.fromList(variants),
                ProductImageResponse.fromList(images),
                product.getCreatedAt()
        );
    }
}
