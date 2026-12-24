package com.petcare.theme.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Supported site-wide seasonal/holiday themes selectable by Admin.
 */
public enum SiteTheme {
    DEFAULT("default"),
    CHRISTMAS("christmas"),
    NEW_YEAR("new_year");

    private final String id;

    SiteTheme(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static Optional<SiteTheme> fromId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }
        String normalized = rawId.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(item -> item.id.equals(normalized))
                .findFirst();
    }
}
