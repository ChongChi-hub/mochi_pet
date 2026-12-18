package com.petcare.user.dto;

import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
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
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.getRole(),
                user.getStatus(),
                user.getCreatedAt()
        );
    }
}
