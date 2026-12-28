package com.petcare.catalog.dto;

import com.petcare.catalog.domain.Product;
import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.ProductVariant;

/**
 * Admin/Sales inventory item view combining SKU variant stock and parent product status.
 */
public record InventoryItemResponse(
        Long variantId,
        String sku,
        String variantName,
        Long productId,
        String productName,
        ProductStatus productStatus,
        Long price,
        Integer stockQty
) {
    public static InventoryItemResponse from(ProductVariant variant) {
        Product product = variant.getProduct();
        return new InventoryItemResponse(
                variant.getId(),
                variant.getSku(),
                variant.getName(),
                product.getId(),
                product.getName(),
                product.getStatus(),
                variant.getPrice(),
                variant.getStockQty()
        );
    }
}
