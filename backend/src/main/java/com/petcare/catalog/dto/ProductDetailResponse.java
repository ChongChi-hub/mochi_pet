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
 * Full active product detail representation returned by {@code GET /api/v1/products/{slug}}.
 */
public record ProductDetailResponse(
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
        Long minPrice,
        Long maxPrice,
        Double averageRating,
        Long reviewCount,
        List<ProductVariantResponse> variants,
        List<ProductImageResponse> images,
        Instant createdAt
) {
    public static ProductDetailResponse from(
            Product product,
            List<ProductVariant> variants,
            List<ProductImage> images
    ) {
        return from(product, variants, images, ProductRatingStats.DEFAULT_FIVE_STAR);
    }

    public static ProductDetailResponse from(
            Product product,
            List<ProductVariant> variants,
            List<ProductImage> images,
            ProductRatingStats ratingStats
    ) {
        Category category = product.getCategory();
        Brand brand = product.getBrand();
        ProductRatingStats effectiveStats = ratingStats != null
                ? ratingStats
                : ProductRatingStats.DEFAULT_FIVE_STAR;
        return new ProductDetailResponse(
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
                ProductVariantResponse.minPrice(variants),
                ProductVariantResponse.maxPrice(variants),
                effectiveStats.averageRating(),
                effectiveStats.reviewCount(),
                ProductVariantResponse.fromList(variants),
                ProductImageResponse.fromList(images),
                product.getCreatedAt()
        );
    }
}
