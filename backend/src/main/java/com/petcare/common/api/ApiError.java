package com.petcare.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * Standardized error payload inside {@link ApiResponse}.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(
        String code,
        String message,
        List<String> details
) {
    public ApiError {
        details = details == null ? List.of() : List.copyOf(details);
    }

    public ApiError(String code, String message) {
        this(code, message, List.of());
    }
}
