package com.petcare.order.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled job cancelling overdue unpaid PayOS orders so reserved inventory returns to stock.
 */
@Component
public class OrderExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationScheduler.class);
    private static final long EXPIRATION_MINUTES = 30L;

    private final OrderService orderService;

    public OrderExpirationScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    @Scheduled(fixedDelay = 60_000)
    public void expirePendingPayosOrders() {
        Instant cutoff = Instant.now().minus(EXPIRATION_MINUTES, ChronoUnit.MINUTES);
        int expiredCount = orderService.expireOverduePendingPayosOrders(cutoff);
        if (expiredCount > 0) {
            log.info("Expired {} overdue PENDING_PAYMENT PayOS orders", expiredCount);
        }
    }
}
