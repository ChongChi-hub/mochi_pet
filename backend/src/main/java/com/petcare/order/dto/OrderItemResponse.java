package com.petcare.order.dto;

import com.petcare.order.domain.OrderItem;

/**
 * Immutable line-item view returned inside {@link OrderDetailResponse}.
 */
public record OrderItemResponse(
        Long id,
        Long variantId,
        String productName,
        String variantName,
        String sku,
        long unitPrice,
        int quantity,
        long lineTotal
) {
    public static OrderItemResponse from(OrderItem item) {
        long unitPrice = item.getUnitPrice();
        int quantity = item.getQuantity();
        return new OrderItemResponse(
                item.getId(),
                item.getVariant().getId(),
                item.getProductName(),
                item.getVariantName(),
                item.getSku(),
                unitPrice,
                quantity,
                Math.multiplyExact(unitPrice, (long) quantity)
        );
    }
}
