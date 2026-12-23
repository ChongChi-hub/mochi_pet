package com.petcare.order.dto;

/**
 * Nearest-branch distance and VND shipping fee quote for checkout preview.
 */
public record ShippingQuoteResponse(
        Long branchId,
        String branchName,
        String branchAddress,
        Double branchLat,
        Double branchLng,
        Double distanceKm,
        long shippingFee,
        boolean freeShippingApplied
) {
}
