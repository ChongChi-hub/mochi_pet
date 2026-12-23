package com.petcare.voucher.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for previewing a voucher discount against a cart/order subtotal.
 */
public record VoucherPreviewRequest(
        @NotBlank(message = "Vui lòng nhập mã giảm giá")
        String code,

        @Min(value = 0, message = "Tạm tính đơn hàng không được âm")
        long subtotal
) {
}
