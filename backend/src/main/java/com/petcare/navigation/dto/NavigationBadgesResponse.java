package com.petcare.navigation.dto;

/**
 * Role-scoped navbar badge counters returned for the authenticated user.
 */
public record NavigationBadgesResponse(
        long adminOrders,
        long adminBookings,
        long adminInventory,
        long adminSupport,
        long staffBookings,
        long shipperOrders,
        long customerOrders,
        long customerBookings,
        long customerSupport,
        long unreadNotifications
) {
}
