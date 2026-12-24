package com.petcare.user.dto;

import com.petcare.user.domain.MembershipTier;
import com.petcare.user.domain.User;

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
    public static PosCustomerLookupResponse from(User user) {
        MembershipTier tier = user.getMembershipTier();
        return new PosCustomerLookupResponse(
                user.getId(),
                user.getFullName(),
                user.getPhone(),
                user.getEmail(),
                tier,
                tier.getLabelVi(),
                tier.getDiscountPercent(),
                user.getTotalSpent()
        );
    }
}
