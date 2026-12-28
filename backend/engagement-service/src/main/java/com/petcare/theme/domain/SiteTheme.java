package com.petcare.theme.domain;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Supported site-wide seasonal/holiday themes selectable by Admin.
 */
public enum SiteTheme {
    DEFAULT("default"),
    NEW_YEAR("new_year"),
    TET_NGUYEN_DAN("tet_nguyen_dan"),
    CHRISTMAS("christmas"),
    HUNG_KINGS("hung_kings"),
    NATIONAL_DAY("national_day"),
    MID_AUTUMN("mid_autumn"),
    VIETNAM_CULTURE("vietnam_culture");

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
