package com.petcare.pet.service;

import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Hourly scheduled job dispatching due pet vaccination and deworming reminders.
 */
@Component
public class ReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);

    private final ReminderDispatchService reminderDispatchService;
    private final Clock clock;

    @Autowired
    public ReminderScheduler(ReminderDispatchService reminderDispatchService) {
        this(reminderDispatchService, Clock.systemUTC());
    }

    ReminderScheduler(ReminderDispatchService reminderDispatchService, Clock clock) {
        this.reminderDispatchService = reminderDispatchService;
        this.clock = clock;
    }

    @Scheduled(fixedDelay = 3_600_000)
    public void dispatchDueReminders() {
        int sentCount = reminderDispatchService.processDueReminders(Instant.now(clock));
        if (sentCount > 0) {
            log.info("Dispatched {} due vaccination reminders", sentCount);
        }
    }
}
