package com.petcare.notification.websocket;

import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.notification.event.BookingProgressEvent;
import com.petcare.notification.event.NotificationPushEvent;
import com.petcare.notification.event.StaffScheduleEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Broadcasts STOMP WebSocket payloads strictly after PostgreSQL transaction commit.
 */
@Component
public class StompEventBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public StompEventBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Pushes a newly persisted notification to the target user's notification queue after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onNotificationPush(NotificationPushEvent event) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(event.userId()),
                "/queue/notifications",
                event.notification()
        );
    }

    /**
     * Pushes a booking progress update to the booking owner's progress queue after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingProgress(BookingProgressEvent event) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(event.customerId()),
                "/queue/bookings/" + event.bookingCode(),
                BookingProgressResponse.from(event)
        );
    }

    /**
     * Broadcasts staff schedule changes to subscribed staff members after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStaffSchedule(StaffScheduleEvent event) {
        messagingTemplate.convertAndSend("/topic/staff/schedule", event);
    }
}
