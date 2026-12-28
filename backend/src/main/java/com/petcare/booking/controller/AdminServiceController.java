package com.petcare.booking.controller;

import com.petcare.booking.dto.AdminPriceRuleRequest;
import com.petcare.booking.dto.AdminServiceRequest;
import com.petcare.booking.dto.GroomerOptionResponse;
import com.petcare.booking.dto.ServiceDetailResponse;
import com.petcare.booking.dto.ServicePriceRuleResponse;
import com.petcare.booking.dto.StaffShiftResponse;
import com.petcare.booking.dto.UpdateStaffShiftsRequest;
import com.petcare.booking.service.AdminServiceCatalogService;
import com.petcare.common.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin REST endpoints for managing services, pricing rules, and groomer shifts.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminServiceController {

    private final AdminServiceCatalogService adminServiceCatalogService;

    public AdminServiceController(AdminServiceCatalogService adminServiceCatalogService) {
        this.adminServiceCatalogService = adminServiceCatalogService;
    }

    @GetMapping("/services")
    public ResponseEntity<ApiResponse<List<ServiceDetailResponse>>> listAllServices() {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.listAllServices()));
    }

    @PostMapping("/services")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> createService(
            @Valid @RequestBody AdminServiceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminServiceCatalogService.createService(request)));
    }

    @PutMapping("/services/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> updateService(
            @PathVariable Long id,
            @Valid @RequestBody AdminServiceRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.updateService(id, request)));
    }

    @DeleteMapping("/services/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteService(@PathVariable Long id) {
        adminServiceCatalogService.deleteService(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/price-rules")
    public ResponseEntity<ApiResponse<ServicePriceRuleResponse>> createPriceRule(
            @Valid @RequestBody AdminPriceRuleRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(adminServiceCatalogService.createPriceRule(request)));
    }

    @PutMapping("/price-rules/{id}")
    public ResponseEntity<ApiResponse<ServicePriceRuleResponse>> updatePriceRule(
            @PathVariable Long id,
            @Valid @RequestBody AdminPriceRuleRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.updatePriceRule(id, request)));
    }

    @DeleteMapping("/price-rules/{id}")
    public ResponseEntity<ApiResponse<Void>> deletePriceRule(@PathVariable Long id) {
        adminServiceCatalogService.deletePriceRule(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/shifts/groomers")
    public ResponseEntity<ApiResponse<List<GroomerOptionResponse>>> listGroomers() {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.listGroomers()));
    }

    @GetMapping("/shifts/{staffId}")
    public ResponseEntity<ApiResponse<List<StaffShiftResponse>>> getStaffShifts(@PathVariable Long staffId) {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.getStaffShifts(staffId)));
    }

    @PutMapping("/shifts/{staffId}")
    public ResponseEntity<ApiResponse<List<StaffShiftResponse>>> replaceStaffShifts(
            @PathVariable Long staffId,
            @Valid @RequestBody UpdateStaffShiftsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminServiceCatalogService.replaceStaffShifts(staffId, request)));
    }
}
