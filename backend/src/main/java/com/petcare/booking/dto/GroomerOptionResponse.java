package com.petcare.booking.dto;

import com.petcare.user.domain.User;

/**
 * Active groomer option returned for shift management and slot availability selection.
 */
public record GroomerOptionResponse(
        Long id,
        String fullName,
        String email
) {
    public static GroomerOptionResponse from(User user) {
        return new GroomerOptionResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail()
        );
    }
}
