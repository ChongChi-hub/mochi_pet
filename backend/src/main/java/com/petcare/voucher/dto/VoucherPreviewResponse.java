package com.petcare.voucher.dto;

import com.petcare.voucher.domain.VoucherDiscountType;

/**
 * Calculated voucher discount preview returned before checkout.
 */
public record VoucherPreviewResponse(
        String code,
        String name,
        VoucherDiscountType discountType,
        long discountAmount,
        int remainingCount
) {
}
