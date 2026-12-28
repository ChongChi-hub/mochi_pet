package com.petcare.order.dto;

import java.util.List;

/**
 * Shopping cart summary returned for the authenticated customer.
 */
public record CartResponse(
        List<CartItemResponse> items,
        int totalQuantity,
        long subtotal
) {
}
