package com.petcare.support.dto;

import com.petcare.support.domain.SupportTicket;
import com.petcare.support.domain.SupportTicketStatus;
import java.time.Instant;

/**
 * Summary response representation of a support ticket for customer and admin queues.
 */
public record SupportTicketResponse(
        Long id,
        String code,
        Long customerId,
        String customerName,
        String customerEmail,
        String subject,
        SupportTicketStatus status,
        boolean unreadByCustomer,
        boolean unreadByAdmin,
        String lastMessagePreview,
        Instant lastMessageAt,
        Instant createdAt,
        Instant updatedAt
) {
    private static final int PREVIEW_MAX_LENGTH = 160;

    public static SupportTicketResponse from(SupportTicket ticket, String lastMessageContent) {
        return new SupportTicketResponse(
                ticket.getId(),
                ticket.getCode(),
                ticket.getCustomer().getId(),
                ticket.getCustomer().getFullName(),
                ticket.getCustomer().getEmail(),
                ticket.getSubject(),
                ticket.getStatus(),
                ticket.isUnreadByCustomer(),
                ticket.isUnreadByAdmin(),
                buildPreview(lastMessageContent),
                ticket.getLastMessageAt(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public static String buildPreview(String rawContent) {
        if (rawContent == null) {
            return "";
        }
        String collapsed = rawContent.replaceAll("\\s+", " ").trim();
        if (collapsed.length() <= PREVIEW_MAX_LENGTH) {
            return collapsed;
        }
        return collapsed.substring(0, PREVIEW_MAX_LENGTH - 3) + "...";
    }
}
