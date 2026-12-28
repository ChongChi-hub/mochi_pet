package com.petcare.booking.dto;

import com.petcare.booking.domain.BookingProgress;
import com.petcare.common.domain.BookingProgressStep;
import com.petcare.common.event.BookingProgressEvent;
import java.time.Instant;

/**
 * Timeline entry representing a recorded spa/grooming progress step for a booking.
 */
public record BookingProgressResponse(
        Long id,
        String bookingCode,
        BookingProgressStep step,
        String note,
        String mediaUrl,
        Long updatedById,
        String updatedByName,
        Instant createdAt
) {
    public static BookingProgressResponse from(BookingProgress progress) {
        return from(progress, null);
    }

    public static BookingProgressResponse from(BookingProgress progress, String updatedByName) {
        return new BookingProgressResponse(
                progress.getId(),
                progress.getBooking().getCode(),
                progress.getStep(),
                progress.getNote(),
                progress.getMediaUrl(),
                progress.getUpdatedByUserId(),
                updatedByName,
                progress.getCreatedAt()
        );
    }

    public static BookingProgressResponse from(BookingProgressEvent event) {
        return new BookingProgressResponse(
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
