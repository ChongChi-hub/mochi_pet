package com.petcare.auth.dto;

import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;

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
            UserStatus status
    ) {
    }

    public static AuthResponse from(User user, String accessToken, String refreshToken, long expiresInSeconds) {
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
                        user.getStatus()
                )
        );
    }
}
