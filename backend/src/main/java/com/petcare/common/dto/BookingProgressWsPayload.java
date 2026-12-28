package com.petcare.common.dto;

import com.petcare.common.domain.BookingProgressStep;
import com.petcare.common.event.BookingProgressEvent;
import java.time.Instant;

/**
 * STOMP WebSocket payload matching BookingProgressResponse wire schema.
 */
public record BookingProgressWsPayload(
        Long id,
        String bookingCode,
        BookingProgressStep step,
        String note,
        String mediaUrl,
        Long updatedById,
        String updatedByName,
        Instant createdAt
) {
    public static BookingProgressWsPayload from(BookingProgressEvent event) {
        return new BookingProgressWsPayload(
                event.progressId(),
                event.bookingCode(),
                event.step(),
                event.note(),
                event.mediaUrl(),
                event.updatedById(),
                event.updatedByName(),
                event.createdAt()
        );
    }
}
