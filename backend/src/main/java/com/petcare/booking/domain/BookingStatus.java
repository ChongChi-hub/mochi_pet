package com.petcare.booking.domain;

/**
 * Lifecycle states of a spa/grooming/hotel {@link Booking}.
 */
public enum BookingStatus {
    PENDING_DEPOSIT,
    CONFIRMED,
    CHECKED_IN,
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    EXPIRED,
    NO_SHOW
}
