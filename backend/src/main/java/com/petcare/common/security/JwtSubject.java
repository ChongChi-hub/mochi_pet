package com.petcare.common.security;

import com.petcare.common.domain.UserRole;

/**
 * Minimal subject contract required to mint an access token without coupling {@code common.security} to JPA entities.
 */
public interface JwtSubject {

    Long getId();

    String getEmail();

    UserRole getRole();
}
