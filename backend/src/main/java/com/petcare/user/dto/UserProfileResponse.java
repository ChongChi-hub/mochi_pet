package com.petcare.user.dto;

import com.petcare.common.domain.MembershipTier;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import java.time.Instant;

/**
 * Public user profile representation returned by self-profile and admin user endpoints.
 */
public record UserProfileResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        String avatarUrl,
        UserRole role,
        UserStatus status,
        Instant createdAt,
        MembershipTier membershipTier,
        String membershipTierLabel,
        int memberDiscountPercent,
        long totalSpent
) {
    public UserProfileResponse(
            Long id,
            String email,
            String fullName,
            String phone,
            String avatarUrl,
            UserRole role,
            UserStatus status,
            Instant createdAt
    ) {
        this(
                id,
                email,
                fullName,
                phone,
                avatarUrl,
                role,
                status,
                createdAt,
                MembershipTier.BRONZE,
                MembershipTier.BRONZE.getLabelVi(),
                MembershipTier.BRONZE.getDiscountPercent(),
                0L
        );
    }

    public static UserProfileResponse from(User user) {
        MembershipTier tier = user.getMembershipTier();
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt(),
                tier,
                tier.getLabelVi(),
                tier.getDiscountPercent(),
                user.getTotalSpent()
        );
    }
}
