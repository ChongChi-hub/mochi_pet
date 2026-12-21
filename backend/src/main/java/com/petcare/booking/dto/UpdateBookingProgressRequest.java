package com.petcare.booking.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.petcare.booking.domain.BookingProgressStep;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.Locale;

/**
 * Request payload for recording a spa/grooming progress milestone on an active booking.
 */
public record UpdateBookingProgressRequest(
        @NotNull(message = "Progress step is required")
        BookingProgressStep step,

        @Size(max = 1000, message = "Progress note must not exceed 1000 characters")
        String note,

        @Size(max = 1000, message = "Media URL must not exceed 1000 characters")
        String mediaUrl
) {
    @JsonIgnore
    @AssertTrue(message = "Media URL must start with http://, https://, or /")
    public boolean isMediaUrlValid() {
        return isValidMediaUrl(mediaUrl);
    }

    public static boolean isValidMediaUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return true;
        }
        String trimmed = rawUrl.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            try {
                URI uri = URI.create(trimmed);
                return uri.getHost() != null && !uri.getHost().isBlank();
            } catch (IllegalArgumentException ex) {
                return false;
            }
        }
        return trimmed.startsWith("/") && !trimmed.startsWith("//");
    }
}
