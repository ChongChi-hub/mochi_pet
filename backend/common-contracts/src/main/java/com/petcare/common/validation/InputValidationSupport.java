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
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " phải là đường dẫn HTTP hoặc HTTPS hợp lệ");
        }
        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = URI.create(trimmed);
        } catch (IllegalArgumentException ex) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " phải là đường dẫn HTTP hoặc HTTPS hợp lệ");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if ((!"http".equals(scheme) && !"https".equals(scheme))
                || uri.getHost() == null
                || uri.getHost().isBlank()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, fieldLabel + " phải là đường dẫn HTTP hoặc HTTPS hợp lệ");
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
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Nhãn dị ứng không được để trống");
            }
            String normalized = rawTag.trim().toUpperCase(Locale.ROOT);
            try {
                AllergenTag validTag = AllergenTag.valueOf(normalized);
                deduplicated.add(validTag.name());
            } catch (IllegalArgumentException ex) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Nhãn dị ứng không hợp lệ: " + rawTag.trim());
            }
        }
        return List.copyOf(deduplicated);
    }

    public static Double validateOptionalLatitude(Double latitude) {
        if (latitude == null) {
            return null;
        }
        if (!Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Vĩ độ phải nằm trong khoảng -90 đến 90");
        }
        return latitude;
    }

    public static Double validateOptionalLongitude(Double longitude) {
        if (longitude == null) {
            return null;
        }
        if (!Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Kinh độ phải nằm trong khoảng -180 đến 180");
        }
        return longitude;
    }
}
