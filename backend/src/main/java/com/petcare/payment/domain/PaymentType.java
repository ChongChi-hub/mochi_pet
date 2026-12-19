package com.petcare.payment.domain;

/**
 * Purpose of a {@link Payment} record across orders and future bookings.
 */
public enum PaymentType {
    ORDER_FULL,
    BOOKING_DEPOSIT,
    BOOKING_BALANCE
}
