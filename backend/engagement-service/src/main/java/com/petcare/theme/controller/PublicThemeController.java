package com.petcare.theme.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.theme.dto.ThemeResponse;
import com.petcare.theme.service.SiteThemeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoint returning the active site-wide visual theme for all visitors.
 */
@RestController
@RequestMapping("/api/v1/theme")
public class PublicThemeController {

    private final SiteThemeService siteThemeService;

    public PublicThemeController(SiteThemeService siteThemeService) {
        this.siteThemeService = siteThemeService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ThemeResponse>> getActiveTheme() {
        return ResponseEntity.ok(ApiResponse.ok(siteThemeService.getActiveTheme()));
    }
}
