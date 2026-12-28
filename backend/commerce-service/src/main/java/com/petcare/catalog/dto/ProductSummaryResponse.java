package com.petcare.catalog.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.catalog.domain.Brand;
import com.petcare.catalog.domain.Category;
import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductImage;
import com.petcare.catalog.domain.ProductVariant;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import java.time.Instant;
import java.util.List;

/**
 * Storefront catalog listing item returned by {@code GET /api/v1/products}.
 */
public record ProductSummaryResponse(
        Long id,
        String name,
        String slug,
        Long categoryId,
        String categoryName,
        String categorySlug,
        Long brandId,
        String brandName,
        TargetSpecies targetSpecies,
        TargetAgeGroup targetAgeGroup,
        @JsonProperty("isConsumable") boolean isConsumable,
        List<String> allergenTags,
        Long minPrice,
        Long maxPrice,
        Integer totalStock,
        Double averageRating,
        Long reviewCount,
        String thumbnailUrl,
        List<ProductVariantResponse> variants,
        List<ProductImageResponse> images,
        Instant createdAt
) {
    public static ProductSummaryResponse from(
            Product product,
            List<ProductVariant> variants,
            List<ProductImage> images
    ) {
        return from(product, variants, images, ProductRatingStats.DEFAULT_FIVE_STAR);
    }

    public static ProductSummaryResponse from(
            Product product,
            List<ProductVariant> variants,
            List<ProductImage> images,
            ProductRatingStats ratingStats
    ) {
        Category category = product.getCategory();
        Brand brand = product.getBrand();
        int totalStock = variants.stream()
                .mapToInt(variant -> variant.getStockQty() != null ? variant.getStockQty() : 0)
                .sum();
        String thumbnailUrl = images.isEmpty() ? null : images.getFirst().getUrl();
        ProductRatingStats effectiveStats = ratingStats != null
                ? ratingStats
                : ProductRatingStats.DEFAULT_FIVE_STAR;

        return new ProductSummaryResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                category.getId(),
                category.getName(),
                category.getSlug(),
                brand != null ? brand.getId() : null,
                brand != null ? brand.getName() : null,
                product.getTargetSpecies(),
                product.getTargetAgeGroup(),
                product.isConsumable(),
                List.copyOf(product.getAllergenTags()),
                ProductVariantResponse.minPrice(variants),
                ProductVariantResponse.maxPrice(variants),
                totalStock,
                effectiveStats.averageRating(),
                effectiveStats.reviewCount(),
                thumbnailUrl,
                ProductVariantResponse.fromList(variants),
                ProductImageResponse.fromList(images),
                product.getCreatedAt()
        );
    }
}
