package com.petcare.auth.dto;

import com.petcare.common.domain.MembershipTier;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;

/**
 * Authentication response containing JWT access token, opaque refresh token, and user summary.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        UserSummary user
) {

    public record UserSummary(
            Long id,
            String email,
            String fullName,
            String phone,
            String avatarUrl,
            UserRole role,
            UserStatus status,
            MembershipTier membershipTier,
            String membershipTierLabel,
            int memberDiscountPercent,
            long totalSpent
    ) {
        public UserSummary(
                Long id,
                String email,
                String fullName,
                String phone,
                String avatarUrl,
                UserRole role,
                UserStatus status
        ) {
            this(
                    id,
                    email,
                    fullName,
                    phone,
                    avatarUrl,
                    role,
                    status,
                    MembershipTier.BRONZE,
                    MembershipTier.BRONZE.getLabelVi(),
                    MembershipTier.BRONZE.getDiscountPercent(),
                    0L
            );
        }
    }

    public static AuthResponse from(User user, String accessToken, String refreshToken, long expiresInSeconds) {
        MembershipTier tier = user.getMembershipTier();
        return new AuthResponse(
                accessToken,
                refreshToken,
                expiresInSeconds,
                new UserSummary(
                        user.getId(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getPhone(),
                        user.getAvatarUrl(),
                        user.getRole(),
                        user.getStatus(),
                        tier,
                        tier.getLabelVi(),
                        tier.getDiscountPercent(),
                        user.getTotalSpent()
                )
        );
    }
}
