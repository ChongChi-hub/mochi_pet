package com.petcare.notification.websocket;

import com.petcare.common.domain.UserStatus;
import com.petcare.common.exception.AppException;
import com.petcare.common.port.BookingLifecyclePort;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.port.OrderLifecyclePort;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.security.JwtService;
import com.petcare.support.repository.SupportTicketRepository;
import java.security.Principal;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP CONNECT frames via Bearer JWT and enforces role/ownership guards on SUBSCRIBE frames.
 */
@Component
public class StompJwtChannelInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String STAFF_TOPIC_PREFIX = "/topic/staff";
    private static final String ADMIN_SUPPORT_TOPIC = "/topic/staff/support";
    private static final String SITE_THEME_TOPIC = "/topic/theme";
    private static final String USER_BOOKINGS_QUEUE_PREFIX = "/user/queue/bookings/";
    private static final String USER_ORDERS_QUEUE_PREFIX = "/user/queue/orders/";
    private static final String USER_SUPPORT_QUEUE = "/user/queue/support";
    private static final String USER_SUPPORT_QUEUE_PREFIX = "/user/queue/support/";
    private static final String ORDER_LOCATION_SUFFIX = "/location";
    private static final Set<String> STAFF_ROLES = Set.of("ROLE_ADMIN", "ROLE_SALES", "ROLE_GROOMER");

    private final JwtService jwtService;
    private final IdentityPort identityPort;
    private final BookingLifecyclePort bookingLifecyclePort;
    private final OrderLifecyclePort orderLifecyclePort;
    private final SupportTicketRepository supportTicketRepository;

    public StompJwtChannelInterceptor(
            JwtService jwtService,
            IdentityPort identityPort,
            BookingLifecyclePort bookingLifecyclePort,
            OrderLifecyclePort orderLifecyclePort,
            SupportTicketRepository supportTicketRepository
    ) {
        this.jwtService = jwtService;
        this.identityPort = identityPort;
        this.bookingLifecyclePort = bookingLifecyclePort;
        this.orderLifecyclePort = orderLifecyclePort;
        this.supportTicketRepository = supportTicketRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        if (accessor.getCommand() == StompCommand.CONNECT) {
            authenticateConnect(message, accessor);
        } else if (accessor.getCommand() == StompCommand.SUBSCRIBE) {
            authorizeSubscribe(message, accessor);
        } else if (accessor.getCommand() == StompCommand.SEND) {
            throw new AccessDeniedException("Client STOMP SEND is not permitted");
        }

        return message;
    }

    private void authenticateConnect(Message<?> message, StompHeaderAccessor accessor) {
        String authHeader = extractAuthorizationHeader(accessor);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            throw new MessageDeliveryException(message, "Missing Authorization Bearer token");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new MessageDeliveryException(message, "Missing Authorization Bearer token");
        }

        AuthPrincipal parsedPrincipal;
        try {
            parsedPrincipal = jwtService.parseAndValidate(token);
        } catch (AppException ex) {
            throw new MessageDeliveryException(message, "Invalid or expired access token", ex);
        }

        UserSnapshot user = identityPort.findUserById(parsedPrincipal.userId())
                .orElseThrow(() -> new MessageDeliveryException(message, "User not found"));

        if (user.status() != UserStatus.ACTIVE) {
            throw new MessageDeliveryException(message, "Account is locked");
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                String.valueOf(user.id()),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role().name()))
        );
        accessor.setUser(authentication);
    }

    private void authorizeSubscribe(Message<?> message, StompHeaderAccessor accessor) {
        Principal principal = accessor.getUser();
        if (!(principal instanceof Authentication authentication) || !authentication.isAuthenticated()) {
            throw new MessageDeliveryException(message, "Authentication required");
        }

        String destination = accessor.getDestination();
        if (destination == null || destination.isBlank()) {
            throw new MessageDeliveryException(message, "Subscription destination is required");
        }

        if (destination.equals(SITE_THEME_TOPIC)) {
            return;
        }

        if (destination.equals(ADMIN_SUPPORT_TOPIC) || destination.startsWith(ADMIN_SUPPORT_TOPIC + "/")) {
            if (!hasRole(authentication, "ROLE_ADMIN")) {
                throw new MessageDeliveryException(message, "Admin role required for support topic");
            }
            return;
        }

        if (destination.equals(STAFF_TOPIC_PREFIX) || destination.startsWith(STAFF_TOPIC_PREFIX + "/")) {
            if (!isStaff(authentication)) {
                throw new MessageDeliveryException(message, "Staff role required for staff schedule topic");
            }
            return;
        }

        if (destination.startsWith(USER_BOOKINGS_QUEUE_PREFIX)) {
            String rawCode = destination.substring(USER_BOOKINGS_QUEUE_PREFIX.length());
            if (rawCode.isEmpty()
                    || rawCode.contains("/")
                    || rawCode.chars().anyMatch(Character::isWhitespace)) {
                throw new MessageDeliveryException(message, "Invalid booking subscription destination");
            }
            if (isStaff(authentication)) {
                return;
            }
            Long userId = parseUserId(message, authentication);
            if (!bookingLifecyclePort.existsBookingOwnedByCustomer(rawCode, userId)) {
                throw new MessageDeliveryException(message, "Access denied for booking subscription");
            }
            return;
        }

        if (destination.startsWith(USER_ORDERS_QUEUE_PREFIX)) {
            if (!destination.endsWith(ORDER_LOCATION_SUFFIX)) {
                throw new MessageDeliveryException(message, "Invalid order subscription destination");
            }
            String rawCode = destination.substring(
                    USER_ORDERS_QUEUE_PREFIX.length(),
                    destination.length() - ORDER_LOCATION_SUFFIX.length()
            );
            if (rawCode.isEmpty()
                    || rawCode.contains("/")
                    || rawCode.chars().anyMatch(Character::isWhitespace)) {
                throw new MessageDeliveryException(message, "Invalid order subscription destination");
            }
            Long userId = parseUserId(message, authentication);
            if (!orderLifecyclePort.existsOrderOwnedByUser(rawCode, userId)) {
                throw new MessageDeliveryException(message, "Access denied for order location subscription");
            }
            return;
        }

        if (destination.equals(USER_SUPPORT_QUEUE)) {
            if (!hasRole(authentication, "ROLE_CUSTOMER") && !hasRole(authentication, "ROLE_ADMIN")) {
                throw new MessageDeliveryException(message, "Access denied for support queue subscription");
            }
            return;
        }

        if (destination.startsWith(USER_SUPPORT_QUEUE_PREFIX)) {
            String rawTicketId = destination.substring(USER_SUPPORT_QUEUE_PREFIX.length());
            if (rawTicketId.isEmpty()
                    || rawTicketId.contains("/")
                    || rawTicketId.chars().anyMatch(Character::isWhitespace)) {
                throw new MessageDeliveryException(message, "Invalid support ticket subscription destination");
            }
            Long ticketId;
            try {
                ticketId = Long.parseLong(rawTicketId);
            } catch (NumberFormatException ex) {
                throw new MessageDeliveryException(message, "Invalid support ticket subscription destination", ex);
            }
            if (hasRole(authentication, "ROLE_ADMIN")) {
                return;
            }
            if (!hasRole(authentication, "ROLE_CUSTOMER")) {
                throw new MessageDeliveryException(message, "Access denied for support ticket subscription");
            }
            Long userId = parseUserId(message, authentication);
            if (!supportTicketRepository.existsByIdAndCustomerId(ticketId, userId)) {
                throw new MessageDeliveryException(message, "Access denied for support ticket subscription");
            }
            return;
        }

        if (destination.startsWith("/queue/") || destination.startsWith("/topic/")) {
            throw new MessageDeliveryException(message, "Subscription destination is not permitted");
        }
    }

    private static String extractAuthorizationHeader(StompHeaderAccessor accessor) {
        String header = accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION);
        if (header == null) {
            header = accessor.getFirstNativeHeader("authorization");
        }
        return header;
    }

    private static boolean isStaff(Authentication authentication) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (STAFF_ROLES.contains(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasRole(Authentication authentication, String role) {
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if (role.equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    private static Long parseUserId(Message<?> message, Authentication authentication) {
        try {
            return Long.parseLong(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new MessageDeliveryException(message, "Invalid authenticated principal", ex);
        }
    }
}
