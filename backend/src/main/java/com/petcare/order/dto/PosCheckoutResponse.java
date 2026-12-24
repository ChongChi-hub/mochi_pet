package com.petcare.order.dto;

/**
 * Response returned when creating an in-store POS order, including PayOS details for bank transfers.
 */
public record PosCheckoutResponse(
        OrderDetailResponse order,
        String paymentUrl,
        String qrCode,
        String txnRef,
        boolean payosLinkAvailable
) {
}
