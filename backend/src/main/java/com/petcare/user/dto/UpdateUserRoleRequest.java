package com.petcare.user.dto;

import com.petcare.user.domain.UserRole;
import jakarta.validation.constraints.NotNull;

/**
 * Admin payload for changing a user's RBAC role.
 */
public record UpdateUserRoleRequest(
        @NotNull(message = "Role is required")
        UserRole role
) {
}
