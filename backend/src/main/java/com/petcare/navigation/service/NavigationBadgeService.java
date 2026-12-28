package com.petcare.navigation.service;

import com.petcare.common.domain.BookingStatus;
import com.petcare.common.domain.NotificationType;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.BookingLifecyclePort;
import com.petcare.common.port.CatalogQueryPort;
import com.petcare.common.port.OrderLifecyclePort;
import com.petcare.common.port.PaymentPort;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.navigation.dto.NavigationBadgesResponse;
import com.petcare.notification.repository.NotificationRepository;
import com.petcare.support.domain.SupportTicketStatus;
import com.petcare.support.repository.SupportTicketRepository;
import java.util.EnumSet;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes role-scoped navbar badge counts without exposing counts belonging to unrelated roles.
 */
@Service
public class NavigationBadgeService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private static final Set<OrderStatus> ADMIN_ORDER_STATUSES = EnumSet.of(
            OrderStatus.CONFIRMED,
            OrderStatus.PROCESSING,
            OrderStatus.DELIVERY_FAILED
    );

    private static final Set<BookingStatus> ADMIN_BOOKING_STATUSES = EnumSet.of(
            BookingStatus.PENDING_DEPOSIT,
            BookingStatus.CONFIRMED
    );

    private static final Set<BookingStatus> STAFF_BOOKING_STATUSES = EnumSet.of(
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN,
            BookingStatus.IN_PROGRESS
    );

    private static final Set<NotificationType> CUSTOMER_BOOKING_NOTIFICATION_TYPES = EnumSet.of(
            NotificationType.BOOKING,
            NotificationType.PROGRESS
    );

    private final OrderLifecyclePort orderLifecyclePort;
    private final BookingLifecyclePort bookingLifecyclePort;
    private final CatalogQueryPort catalogQueryPort;
    private final PaymentPort paymentPort;
    private final SupportTicketRepository supportTicketRepository;
    private final NotificationRepository notificationRepository;

    public NavigationBadgeService(
            OrderLifecyclePort orderLifecyclePort,
            BookingLifecyclePort bookingLifecyclePort,
            CatalogQueryPort catalogQueryPort,
            PaymentPort paymentPort,
            SupportTicketRepository supportTicketRepository,
            NotificationRepository notificationRepository
    ) {
        this.orderLifecyclePort = orderLifecyclePort;
        this.bookingLifecyclePort = bookingLifecyclePort;
        this.catalogQueryPort = catalogQueryPort;
        this.paymentPort = paymentPort;
        this.supportTicketRepository = supportTicketRepository;
        this.notificationRepository = notificationRepository;
    }

    /**
     * Returns only the badge counters relevant to the authenticated user's role.
     */
    @Transactional(readOnly = true)
    public NavigationBadgesResponse getBadges(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null || principal.role() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập");
        }

        Long userId = principal.userId();
        long unreadNotifications = notificationRepository.countByUserIdAndIsReadFalse(userId);

        return switch (principal.role()) {
            case ADMIN -> {
                long adminOrders = orderLifecyclePort.countOrdersByStatuses(ADMIN_ORDER_STATUSES)
                        + paymentPort.countByStatus(PaymentStatus.REFUND_PENDING);
                long adminBookings = bookingLifecyclePort.countBookingsByStatuses(ADMIN_BOOKING_STATUSES);
                long adminInventory = catalogQueryPort.countActiveLowStockVariants(LOW_STOCK_THRESHOLD);
                long adminSupport = supportTicketRepository.countByUnreadByAdminTrueOrStatus(SupportTicketStatus.OPEN);
                long staffBookings = bookingLifecyclePort.countBookingsByStatuses(STAFF_BOOKING_STATUSES);
                long shipperOrders = orderLifecyclePort.countReadyForShippingUnassigned();
                yield new NavigationBadgesResponse(
                        adminOrders,
                        adminBookings,
                        adminInventory,
                        adminSupport,
                        staffBookings,
                        shipperOrders,
                        0L,
                        0L,
                        0L,
                        unreadNotifications
                );
            }
            case SALES -> {
                long adminOrders = orderLifecyclePort.countOrdersByStatuses(ADMIN_ORDER_STATUSES);
                long adminBookings = bookingLifecyclePort.countBookingsByStatuses(ADMIN_BOOKING_STATUSES);
                long adminInventory = catalogQueryPort.countActiveLowStockVariants(LOW_STOCK_THRESHOLD);
                yield new NavigationBadgesResponse(
                        adminOrders,
                        adminBookings,
                        adminInventory,
                        0L,
                        0L,
                        0L,
                        0L,
                        0L,
                        0L,
                        unreadNotifications
                );
            }
            case GROOMER -> {
                long staffBookings = bookingLifecyclePort.countBookingsByGroomerAndStatuses(userId, STAFF_BOOKING_STATUSES);
                yield new NavigationBadgesResponse(
                        0L,
                        0L,
                        0L,
                        0L,
                        staffBookings,
                        0L,
                        0L,
                        0L,
                        0L,
                        unreadNotifications
                );
            }
            case SHIPPER -> {
                long shipperOrders = orderLifecyclePort.countReadyForShippingUnassigned()
                        + orderLifecyclePort.countOrdersByStatusAndShipperId(OrderStatus.DELIVERY_FAILED, userId);
                yield new NavigationBadgesResponse(
                        0L,
                        0L,
                        0L,
                        0L,
                        0L,
                        shipperOrders,
                        0L,
                        0L,
                        0L,
                        unreadNotifications
                );
            }
            case CUSTOMER -> {
                long customerOrders = notificationRepository.countByUserIdAndIsReadFalseAndType(
                        userId,
                        NotificationType.ORDER
                );
                long customerBookings = notificationRepository.countByUserIdAndIsReadFalseAndTypeIn(
                        userId,
                        CUSTOMER_BOOKING_NOTIFICATION_TYPES
                );
                long customerSupport = supportTicketRepository.countByCustomerIdAndUnreadByCustomerTrue(userId);
                yield new NavigationBadgesResponse(
                        0L,
                        0L,
                        0L,
                        0L,
                        0L,
                        0L,
                        customerOrders,
                        customerBookings,
                        customerSupport,
                        unreadNotifications
                );
            }
        };
    }
}
