package com.petcare.pet.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.net.URI;
import java.util.Locale;

/**
 * Shared input normalization and HTTP/HTTPS URL validation helpers for pet services.
 */
final class PetValidationSupport {

    private PetValidationSupport() {
    }

    static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String validateOptionalHttpUrl(String rawUrl, String fieldLabel) {
        String normalized = normalizeOptionalText(rawUrl);
        if (normalized == null) {
            return null;
        }
        return validateHttpUrl(normalized, fieldLabel);
    }

    static String validateHttpUrl(String rawUrl, String fieldLabel) {
        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " must be a valid HTTP or HTTPS URL");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if ((!"http".equals(scheme) && !"https".equals(scheme))
                || uri.getHost() == null
                || uri.getHost().isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " must be a valid HTTP or HTTPS URL");
        }
        return trimmed;
    }
}
