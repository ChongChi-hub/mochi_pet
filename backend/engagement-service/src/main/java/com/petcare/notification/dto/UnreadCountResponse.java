package com.petcare.notification.dto;

/**
 * Unread notification counter response for the authenticated user.
 */
public record UnreadCountResponse(long unreadCount) {
}
