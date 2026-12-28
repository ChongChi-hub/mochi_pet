package com.petcare.notification.service;

import com.petcare.common.domain.BookingProgressStep;
import com.petcare.common.domain.NotificationType;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.event.AdminRefundRequestedEvent;
import com.petcare.common.event.BookingNotificationEvent;
import com.petcare.common.event.BookingProgressEvent;
import com.petcare.common.event.DeliveryFailedAlertEvent;
import com.petcare.common.event.OrderNotificationEvent;
import com.petcare.common.event.ReminderNotificationEvent;
import com.petcare.common.event.ShipperOrderReadyEvent;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.notification.domain.Notification;
import com.petcare.notification.dto.NotificationResponse;
import com.petcare.notification.dto.UnreadCountResponse;
import com.petcare.notification.event.NotificationPushEvent;
import com.petcare.notification.repository.NotificationRepository;
import java.util.EnumSet;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service managing persistent user notifications, read state, and synchronous transactional event intake.
 */
@Service
public class NotificationService {

    private static final int MAX_PAGE_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final IdentityPort identityPort;
    private final ApplicationEventPublisher eventPublisher;

    public NotificationService(
            NotificationRepository notificationRepository,
            IdentityPort identityPort,
            ApplicationEventPublisher eventPublisher
    ) {
        this.notificationRepository = notificationRepository;
        this.identityPort = identityPort;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Returns paginated notifications for the authenticated user, optionally filtered to unread items only.
     */
    @Transactional(readOnly = true)
    public Page<NotificationResponse> listMyNotifications(Long userId, Boolean unreadOnly, int page, int size) {
        requireUserId(userId);
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(MAX_PAGE_SIZE, Math.max(1, size)));
        Page<Notification> notifications = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDescIdDesc(userId, pageable)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, pageable);
        return notifications.map(NotificationResponse::from);
    }

    /**
     * Counts unread notifications belonging to the authenticated user.
     */
    @Transactional(readOnly = true)
    public UnreadCountResponse countUnread(Long userId) {
        requireUserId(userId);
        return new UnreadCountResponse(notificationRepository.countByUserIdAndIsReadFalse(userId));
    }

    /**
     * Marks a single notification owned by the user as read, throwing 404 NOT_FOUND if absent or owned by another user.
     */
    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        requireUserId(userId);
        if (notificationId == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thông báo");
        }
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy thông báo"));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.saveAndFlush(notification);
        }
        return NotificationResponse.from(notification);
    }

    /**
     * Marks all unread notifications owned by the user as read and returns the updated unread count.
     */
    @Transactional
    public UnreadCountResponse markAllAsRead(Long userId) {
        requireUserId(userId);
        notificationRepository.markAllReadByUserId(userId);
        return new UnreadCountResponse(notificationRepository.countByUserIdAndIsReadFalse(userId));
    }

    /**
     * Persists a notification inside the active transaction and emits a push event for AFTER_COMMIT WebSocket delivery.
     */
    @Transactional
    public NotificationResponse createNotification(
            Long userId,
            NotificationType type,
            String title,
            String content,
            String link
    ) {
        requireUserId(userId);
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setContent(content);
        notification.setLink(link);
        notification.setRead(false);

        Notification saved = notificationRepository.saveAndFlush(notification);
        NotificationResponse response = NotificationResponse.from(saved);
        eventPublisher.publishEvent(new NotificationPushEvent(userId, response));
        return response;
    }

    /**
     * Persists an ORDER notification synchronously inside the publisher's active transaction.
     */
    @EventListener
    public void onOrderNotification(OrderNotificationEvent event) {
        createNotification(event.userId(), NotificationType.ORDER, event.title(), event.content(), event.link());
    }

    /**
     * Persists a BOOKING notification synchronously inside the publisher's active transaction.
     */
    @EventListener
    public void onBookingNotification(BookingNotificationEvent event) {
        createNotification(event.userId(), NotificationType.BOOKING, event.title(), event.content(), event.link());
    }

    /**
     * Persists a REMINDER notification synchronously inside the publisher's active transaction.
     */
    @EventListener
    public void onReminderNotification(ReminderNotificationEvent event) {
        createNotification(event.userId(), NotificationType.REMINDER, event.title(), event.content(), event.link());
    }

    /**
     * Broadcasts a refund-request or refund-bank-update notification to every active ADMIN account.
     */
    @EventListener
    public void onAdminRefundRequested(AdminRefundRequestedEvent event) {
        List<UserSnapshot> activeAdmins = identityPort.findUsersByRoleAndStatus(UserRole.ADMIN, UserStatus.ACTIVE);
        for (UserSnapshot admin : activeAdmins) {
            createNotification(admin.id(), event.type(), event.title(), event.content(), event.link());
        }
    }

    /**
     * Broadcasts an order-ready-for-shipping notification to every active SHIPPER account.
     */
    @EventListener
    public void onShipperOrderReady(ShipperOrderReadyEvent event) {
        List<UserSnapshot> activeShippers = identityPort.findUsersByRoleAndStatus(UserRole.SHIPPER, UserStatus.ACTIVE);
        for (UserSnapshot shipper : activeShippers) {
            createNotification(shipper.id(), NotificationType.ORDER, event.title(), event.content(), event.link());
        }
    }

    /**
     * Broadcasts a delivery-failure alert to every active ADMIN and SALES account.
     */
    @EventListener
    public void onDeliveryFailedAlert(DeliveryFailedAlertEvent event) {
        List<UserSnapshot> recipients = identityPort.findUsersByRolesAndStatus(
                EnumSet.of(UserRole.ADMIN, UserRole.SALES),
                UserStatus.ACTIVE
        );
        String content = "Shipper báo đơn hàng " + event.orderCode()
                + " giao không thành công: " + event.reason() + ".";
        String link = "/admin/orders?code=" + event.orderCode();
        for (UserSnapshot recipient : recipients) {
            createNotification(
                    recipient.id(),
                    NotificationType.ORDER,
                    "Đơn hàng giao không thành công",
                    content,
                    link
            );
        }
    }

    /**
     * Persists a PROGRESS notification synchronously inside the publisher's active transaction.
     */
    @EventListener
    public void onBookingProgress(BookingProgressEvent event) {
        // Admin check-in already sends a dedicated BOOKING notification; skip duplicate alert when no extra note/photo is attached.
        if (event.step() == BookingProgressStep.CHECKED_IN
                && event.note() == null
                && event.mediaUrl() == null) {
            return;
        }
        String stepLabel = progressStepLabel(event.step());
        String title = "Cập nhật tiến trình spa: " + stepLabel;
        String content = event.note() != null && !event.note().isBlank()
                ? "Lịch hẹn " + event.bookingCode() + " (" + stepLabel + "): " + event.note()
                : "Lịch hẹn " + event.bookingCode() + " đang ở bước: " + stepLabel + ".";
        createNotification(
                event.customerId(),
                NotificationType.PROGRESS,
                title,
                content,
                "/bookings/" + event.bookingCode()
        );
    }

    private static String progressStepLabel(BookingProgressStep step) {
        return switch (step) {
            case CHECKED_IN -> "Đã check-in";
            case BATHING -> "Đang tắm rửa";
            case DRYING -> "Đang sấy lông";
            case TRIMMING -> "Đang cắt tỉa";
            case DONE -> "Đã hoàn thành spa";
        };
    }

    private static void requireUserId(Long userId) {
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        }
    }
}
