package com.petcare.notification.websocket;

import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.notification.event.BookingProgressEvent;
import com.petcare.notification.event.NotificationPushEvent;
import com.petcare.notification.event.OrderLocationEvent;
import com.petcare.notification.event.StaffScheduleEvent;
import com.petcare.notification.event.SupportPushEvent;
import com.petcare.notification.event.ThemePushEvent;
import com.petcare.order.dto.OrderLocationPayload;
import com.petcare.theme.dto.ThemeResponse;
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

    /**
     * Pushes a shipper's live GPS location update to the order owner's tracking queue after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderLocation(OrderLocationEvent event) {
        messagingTemplate.convertAndSendToUser(
                String.valueOf(event.userId()),
                "/queue/orders/" + event.orderCode() + "/location",
                OrderLocationPayload.from(event)
        );
    }

    /**
     * Broadcasts a new support ticket message to the customer's ticket/badge queues and staff support topic after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSupportPush(SupportPushEvent event) {
        String userDestination = String.valueOf(event.customerId());
        messagingTemplate.convertAndSendToUser(
                userDestination,
                "/queue/support/" + event.ticketId(),
                event.message()
        );
        messagingTemplate.convertAndSendToUser(
                userDestination,
                "/queue/support",
                event.message()
        );
        messagingTemplate.convertAndSend("/topic/staff/support", event.message());
    }

    /**
     * Broadcasts an updated storefront visual theme to all connected clients after commit.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onThemeChange(ThemePushEvent event) {
        messagingTemplate.convertAndSend(
                "/topic/theme",
                new ThemeResponse(event.activeTheme(), event.updatedAt())
        );
    }
}
