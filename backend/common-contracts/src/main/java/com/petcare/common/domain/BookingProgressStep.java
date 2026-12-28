package com.petcare.common.domain;

/**
 * Sequential spa/grooming progress milestones recorded for an active booking.
 */
public enum BookingProgressStep {
    CHECKED_IN,
    BATHING,
    DRYING,
    TRIMMING,
    DONE
}
