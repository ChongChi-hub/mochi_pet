package com.petcare.voucher.dto;

import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;

/**
 * Calculated voucher discount preview returned before checkout.
 */
public record VoucherPreviewResponse(
        String code,
        String name,
        VoucherScope voucherScope,
        VoucherDiscountType discountType,
        long discountAmount,
        int remainingCount
) {
}
