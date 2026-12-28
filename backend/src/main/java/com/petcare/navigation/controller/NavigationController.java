package com.petcare.navigation.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.navigation.dto.NavigationBadgesResponse;
import com.petcare.navigation.service.NavigationBadgeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated REST endpoint providing role-scoped navigation badge counts.
 */
@RestController
@RequestMapping("/api/v1/navigation")
@PreAuthorize("isAuthenticated()")
public class NavigationController {

    private final NavigationBadgeService navigationBadgeService;

    public NavigationController(NavigationBadgeService navigationBadgeService) {
        this.navigationBadgeService = navigationBadgeService;
    }

    @GetMapping("/badges")
    public ResponseEntity<ApiResponse<NavigationBadgesResponse>> getBadges(
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(navigationBadgeService.getBadges(principal)));
    }
}
