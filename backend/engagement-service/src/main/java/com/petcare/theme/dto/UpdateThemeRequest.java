package com.petcare.theme.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for updating the active storefront visual theme.
 */
public record UpdateThemeRequest(
        @NotBlank(message = "Vui lòng chọn chủ đề giao diện.")
        String activeTheme
) {
}
