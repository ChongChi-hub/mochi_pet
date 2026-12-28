package com.petcare.ai.dto;

import com.petcare.common.port.CatalogQueryPort.ProductCardInfo;
import java.util.List;

/**
 * Rich product card metadata generated alongside AI product recommendations.
 */
public record AssistantProductCard(
        Long id,
        String slug,
        String name,
        String categoryName,
        String brandName,
        String thumbnailUrl,
        Long minPrice,
        Long maxPrice,
        Integer totalStock,
        Double averageRating,
        Long reviewCount,
        List<String> allergenTags
) {
    public static AssistantProductCard from(ProductCardInfo p) {
        return new AssistantProductCard(
                p.id(),
                p.slug(),
                p.name(),
                p.categoryName(),
                p.brandName(),
                p.thumbnailUrl(),
                p.minPrice(),
                p.maxPrice(),
                p.totalStock(),
                p.averageRating() != null ? p.averageRating() : 5.0d,
                p.reviewCount() != null ? p.reviewCount() : 0L,
                p.allergenTags()
        );
    }
}
