package com.petcare.pet.domain;

/**
 * Lifecycle status of a scheduled vaccination or deworming reminder.
 */
public enum ReminderStatus {
    PENDING,
    SENT,
    FAILED,
    CANCELLED
}
