package com.petcare.theme.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.theme.dto.ThemeResponse;
import com.petcare.theme.dto.UpdateThemeRequest;
import com.petcare.theme.service.SiteThemeService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only REST endpoint for switching the active storefront visual theme.
 */
@RestController
@RequestMapping("/api/v1/admin/theme")
@PreAuthorize("hasRole('ADMIN')")
public class AdminThemeController {

    private final SiteThemeService siteThemeService;

    public AdminThemeController(SiteThemeService siteThemeService) {
        this.siteThemeService = siteThemeService;
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ThemeResponse>> updateActiveTheme(
            @Valid @RequestBody UpdateThemeRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        Long actorUserId = principal != null ? principal.userId() : null;
        return ResponseEntity.ok(ApiResponse.ok(siteThemeService.updateActiveTheme(request, actorUserId)));
    }
}
