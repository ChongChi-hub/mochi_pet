package com.petcare.common.security;

import com.petcare.common.domain.UserRole;

/**
 * Authenticated user claims extracted from a validated JWT access token.
 */
public record AuthPrincipal(Long userId, String email, UserRole role) {
}
