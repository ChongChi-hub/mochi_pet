package com.petcare.booking.dto;

import com.petcare.booking.domain.BookingProgress;
import com.petcare.booking.domain.BookingProgressStep;
import com.petcare.notification.event.BookingProgressEvent;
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
        return new BookingProgressResponse(
                progress.getId(),
                progress.getBooking().getCode(),
                progress.getStep(),
                progress.getNote(),
                progress.getMediaUrl(),
                progress.getUpdatedBy() != null ? progress.getUpdatedBy().getId() : null,
                progress.getUpdatedBy() != null ? progress.getUpdatedBy().getFullName() : null,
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
