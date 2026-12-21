package com.petcare.notification.websocket;

import com.petcare.booking.repository.BookingRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.security.JwtService;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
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
    private static final String USER_BOOKINGS_QUEUE_PREFIX = "/user/queue/bookings/";
    private static final Set<String> STAFF_ROLES = Set.of("ROLE_ADMIN", "ROLE_SALES", "ROLE_GROOMER");

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public StompJwtChannelInterceptor(
            JwtService jwtService,
            UserRepository userRepository,
            BookingRepository bookingRepository
    ) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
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

        User user = userRepository.findById(parsedPrincipal.userId())
                .orElseThrow(() -> new MessageDeliveryException(message, "User not found"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new MessageDeliveryException(message, "Account is locked");
        }

        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                String.valueOf(user.getId()),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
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
            if (bookingRepository.findByCodeAndCustomerId(rawCode, userId).isEmpty()) {
                throw new MessageDeliveryException(message, "Access denied for booking subscription");
            }
            return;
        }

        if (destination.startsWith("/queue/")) {
            throw new MessageDeliveryException(message, "Direct /queue subscriptions are not permitted");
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

    private static Long parseUserId(Message<?> message, Authentication authentication) {
        try {
            return Long.parseLong(authentication.getName());
        } catch (NumberFormatException ex) {
            throw new MessageDeliveryException(message, "Invalid authenticated principal", ex);
        }
    }
}
