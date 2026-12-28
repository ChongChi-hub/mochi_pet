package com.petcare.booking.dto;

import com.petcare.common.port.IdentityPort.UserSnapshot;

/**
 * Active groomer option returned for shift management and slot availability selection.
 */
public record GroomerOptionResponse(
        Long id,
        String fullName,
        String email
) {
    public static GroomerOptionResponse from(UserSnapshot user) {
        return new GroomerOptionResponse(
                user.id(),
                user.fullName(),
                user.email()
        );
    }
}
