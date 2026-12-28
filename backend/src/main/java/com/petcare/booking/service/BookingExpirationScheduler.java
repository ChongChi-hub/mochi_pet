package com.petcare.booking.service;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job expiring overdue PENDING_DEPOSIT bookings so held groomer slots return to availability.
 */
@Component
public class BookingExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(BookingExpirationScheduler.class);

    private final BookingService bookingService;

    public BookingExpirationScheduler(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @Scheduled(fixedDelay = 60_000)
    public void expireOverduePendingDeposits() {
        int expiredCount = bookingService.expireOverduePendingDeposits(Instant.now());
        if (expiredCount > 0) {
            log.info("Expired {} overdue PENDING_DEPOSIT bookings", expiredCount);
        }
    }
}
