package com.petcare.common.validation;

import com.petcare.common.domain.AllergenTag;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shared input normalization, HTTP/HTTPS URL validation, and allergen tag normalization helpers.
 */
public final class InputValidationSupport {

    private InputValidationSupport() {
    }

    public static String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String validateOptionalHttpUrl(String rawUrl, String fieldLabel) {
        String normalized = normalizeOptionalText(rawUrl);
        if (normalized == null) {
            return null;
        }
        return validateHttpUrl(normalized, fieldLabel);
    }

    public static String validateHttpUrl(String rawUrl, String fieldLabel) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " must be a valid HTTP or HTTPS URL");
        }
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

    public static List<String> normalizeAndValidateAllergenTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return List.of();
        }
        Set<String> deduplicated = new LinkedHashSet<>();
        for (String rawTag : rawTags) {
            if (rawTag == null || rawTag.isBlank()) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Allergen tag must not be blank");
            }
            String normalized = rawTag.trim().toUpperCase(Locale.ROOT);
            try {
                AllergenTag validTag = AllergenTag.valueOf(normalized);
                deduplicated.add(validTag.name());
            } catch (IllegalArgumentException ex) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Unknown allergen tag: " + rawTag.trim());
            }
        }
        return List.copyOf(deduplicated);
    }
}
