package com.petcare.voucher.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.petcare.voucher.domain.Voucher;
import com.petcare.voucher.domain.VoucherDiscountType;
import com.petcare.voucher.domain.VoucherScope;
import java.time.Instant;

/**
 * Voucher API representation including scope, discount rules, and remaining redemption count.
 */
public record VoucherResponse(
        Long id,
        String code,
        String name,
        String description,
        VoucherScope voucherScope,
        VoucherDiscountType discountType,
        Long discountValue,
        Long maxDiscountAmount,
        Long minOrderAmount,
        Integer usageLimit,
        Integer usedCount,
        int remainingCount,
        Instant startsAt,
        Instant endsAt,
        @JsonProperty("isActive") boolean isActive,
        Instant createdAt,
        Instant updatedAt
) {
    public static VoucherResponse from(Voucher voucher) {
        int remaining = Math.max(0, voucher.getUsageLimit() - voucher.getUsedCount());
        return new VoucherResponse(
                voucher.getId(),
                voucher.getCode(),
                voucher.getName(),
                voucher.getDescription(),
                voucher.getVoucherScope(),
                voucher.getDiscountType(),
                voucher.getDiscountValue(),
                voucher.getMaxDiscountAmount(),
                voucher.getMinOrderAmount(),
                voucher.getUsageLimit(),
                voucher.getUsedCount(),
                remaining,
                voucher.getStartsAt(),
                voucher.getEndsAt(),
                voucher.isActive(),
                voucher.getCreatedAt(),
                voucher.getUpdatedAt()
        );
    }
}
