package com.petcare.common.dto;

import com.petcare.common.domain.MembershipTier;

/**
 * Lightweight customer match returned to POS phone/name autocomplete at the store counter.
 */
public record PosCustomerLookupResponse(
        Long id,
        String fullName,
        String phone,
        String email,
        MembershipTier membershipTier,
        String membershipTierLabel,
        int discountPercent,
        long totalSpent
) {
}
