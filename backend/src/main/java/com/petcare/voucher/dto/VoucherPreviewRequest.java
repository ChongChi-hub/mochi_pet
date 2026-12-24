package com.petcare.voucher.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for previewing a voucher discount against an order subtotal and optional shipping fee.
 */
public record VoucherPreviewRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá")
        String code,

        @Min(value = 0, message = "Tạm tính đơn hàng không được âm")
        long subtotal,

        @Min(value = 0, message = "Phí vận chuyển không được âm")
        Long shippingFee
) {
    public VoucherPreviewRequest(String code, long subtotal) {
        this(code, subtotal, 0L);
    }
}
