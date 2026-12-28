package com.petcare.voucher.dto;

import com.petcare.voucher.domain.Voucher;

/**
 * Internal result of claiming a voucher during transactional checkout.
 */
public record VoucherClaimResult(
        Voucher voucher,
        long discountAmount
) {
}
