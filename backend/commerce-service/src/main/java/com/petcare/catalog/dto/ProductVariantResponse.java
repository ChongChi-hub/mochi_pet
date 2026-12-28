package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductVariant;
import java.util.List;

/**
 * Public purchasable SKU variant representation for storefront catalog responses.
 */
public record ProductVariantResponse(
        Long id,
        String sku,
        String name,
        Long price,
        Integer stockQty
) {
    public static ProductVariantResponse from(ProductVariant variant) {
        return new ProductVariantResponse(
                variant.getId(),
                variant.getSku(),
                variant.getName(),
                variant.getPrice(),
                variant.getStockQty()
        );
    }

    public static List<ProductVariantResponse> fromList(List<ProductVariant> variants) {
        return variants.stream().map(ProductVariantResponse::from).toList();
    }

    public static Long minPrice(List<ProductVariant> variants) {
        return variants.stream()
                .map(ProductVariant::getPrice)
                .min(Long::compareTo)
                .orElse(null);
    }

    public static Long maxPrice(List<ProductVariant> variants) {
        return variants.stream()
                .map(ProductVariant::getPrice)
                .max(Long::compareTo)
                .orElse(null);
    }
}
