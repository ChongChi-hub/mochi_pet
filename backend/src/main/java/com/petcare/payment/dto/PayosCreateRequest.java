package com.petcare.payment.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;

/**
 * Request payload to initiate a PayOS VietQR payment link for an existing pending order or booking deposit.
 */
public record PayosCreateRequest(
        String orderCode,
        String bookingCode
) {
    @JsonIgnore
    @AssertTrue(message = "Vui lòng cung cấp đúng một mã đơn hàng hoặc mã lịch hẹn")
    public boolean isTargetValid() {
        boolean hasOrder = orderCode != null && !orderCode.isBlank();
        boolean hasBooking = bookingCode != null && !bookingCode.isBlank();
        return hasOrder ^ hasBooking;
    }
}
