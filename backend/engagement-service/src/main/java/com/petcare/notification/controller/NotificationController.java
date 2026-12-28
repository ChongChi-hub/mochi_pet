package com.petcare.notification.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.notification.dto.NotificationResponse;
import com.petcare.notification.dto.UnreadCountResponse;
import com.petcare.notification.service.NotificationService;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated user REST endpoints for listing notifications, unread count, and marking items as read.
 */
@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> listNotifications(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<NotificationResponse> result = notificationService.listMyNotifications(
                principal.userId(),
                unreadOnly,
                page,
                size
        );
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> unreadCount(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.countUnread(principal.userId())));
    }

    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.markAsRead(principal.userId(), id)));
    }

    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<UnreadCountResponse>> markAllAsRead(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.markAllAsRead(principal.userId())));
    }
}
