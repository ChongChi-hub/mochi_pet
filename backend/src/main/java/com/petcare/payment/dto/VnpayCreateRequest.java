package com.petcare.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;

/**
 * Request payload to initiate a VNPay sandbox payment URL for an existing pending order or booking deposit.
 */
public record VnpayCreateRequest(
        String orderCode,
        String bookingCode
) {
    @JsonIgnore
    @AssertTrue(message = "Exactly one of orderCode or bookingCode is required")
    public boolean isTargetValid() {
        boolean hasOrder = orderCode != null && !orderCode.isBlank();
        boolean hasBooking = bookingCode != null && !bookingCode.isBlank();
        return hasOrder ^ hasBooking;
    }
}
