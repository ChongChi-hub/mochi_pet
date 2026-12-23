package com.petcare.support.dto;

import java.util.List;

/**
 * Detailed support ticket payload including ordered conversation messages.
 */
public record SupportTicketDetailResponse(
        SupportTicketResponse ticket,
        List<SupportMessageResponse> messages
) {
}
