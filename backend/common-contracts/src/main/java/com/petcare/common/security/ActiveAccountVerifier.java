package com.petcare.common.security;

/**
 * Verifies whether an authenticated user id remains active without coupling security filters to JPA repositories.
 */
public interface ActiveAccountVerifier {

    AccountVerificationResult verify(Long userId);

    enum Status {
        ACTIVE,
        LOCKED,
        NOT_FOUND
    }

    record AccountVerificationResult(Status status, AuthPrincipal principal) {
        public static AccountVerificationResult active(AuthPrincipal principal) {
            return new AccountVerificationResult(Status.ACTIVE, principal);
        }

        public static AccountVerificationResult locked() {
            return new AccountVerificationResult(Status.LOCKED, null);
        }

        public static AccountVerificationResult notFound() {
            return new AccountVerificationResult(Status.NOT_FOUND, null);
        }
    }
}
