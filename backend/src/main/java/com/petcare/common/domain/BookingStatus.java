package com.petcare.common.domain;

/**
 * Lifecycle states of a spa/grooming/hotel booking.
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
