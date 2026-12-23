package com.petcare.support.dto;

import com.petcare.support.domain.SupportTicketStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Admin request payload for updating the lifecycle status of a support ticket.
 */
public record UpdateSupportStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        SupportTicketStatus status
) {
}
