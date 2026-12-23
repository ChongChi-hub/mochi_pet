package com.petcare.support.dto;

import com.petcare.support.domain.SupportMessage;
import com.petcare.user.domain.UserRole;
import java.time.Instant;

/**
 * Response representation of a message inside a support ticket thread.
 */
public record SupportMessageResponse(
        Long id,
        Long ticketId,
        Long senderId,
        String senderName,
        UserRole senderRole,
        String content,
        Instant createdAt
) {
    public static SupportMessageResponse from(SupportMessage message) {
        return new SupportMessageResponse(
                message.getId(),
                message.getTicket().getId(),
                message.getSender().getId(),
                message.getSender().getFullName(),
                message.getSenderRole(),
                message.getContent(),
                message.getCreatedAt()
        );
    }
}
