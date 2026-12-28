package com.petcare.user.dto;

import com.petcare.common.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Admin payload for activating or locking a user account.
 */
public record UpdateUserStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái")
        UserStatus status
) {
}
