package com.petcare.booking.controller;

import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.dto.ServiceDetailResponse;
import com.petcare.booking.dto.ServiceQuoteResponse;
import com.petcare.booking.dto.ServiceSummaryResponse;
import com.petcare.booking.service.ServiceCatalogService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public service catalog browsing and customer pet quote calculation endpoints.
 */
@RestController
@RequestMapping("/api/v1/services")
public class ServiceCatalogController {

    private final ServiceCatalogService serviceCatalogService;

    public ServiceCatalogController(ServiceCatalogService serviceCatalogService) {
        this.serviceCatalogService = serviceCatalogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ServiceSummaryResponse>>> listPublicServices(
            @RequestParam(required = false) ServiceType type
    ) {
        return ResponseEntity.ok(ApiResponse.ok(serviceCatalogService.listPublicServices(type)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> getPublicService(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(serviceCatalogService.getPublicService(id)));
    }

    @GetMapping("/{id}/quote")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<ServiceQuoteResponse>> quoteService(
            @PathVariable Long id,
            @RequestParam Long petId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(serviceCatalogService.quoteForCustomerPet(id, petId, principal)));
    }
}
