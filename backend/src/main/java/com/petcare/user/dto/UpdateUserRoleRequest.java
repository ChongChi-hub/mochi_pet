package com.petcare.user.dto;

import com.petcare.common.domain.UserRole;
import jakarta.validation.constraints.NotNull;

/**
 * Admin payload for changing a user's RBAC role.
 */
public record UpdateUserRoleRequest(
        @NotNull(message = "Vui lòng chọn vai trò")
        UserRole role
) {
}
