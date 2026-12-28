package com.petcare.catalog.controller;

import com.petcare.catalog.dto.InventoryAdjustRequest;
import com.petcare.catalog.dto.InventoryImportRequest;
import com.petcare.catalog.dto.InventoryItemResponse;
import com.petcare.catalog.dto.InventoryMovementResponse;
import com.petcare.catalog.service.InventoryService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin and sales REST endpoints for inventory stock listing, imports, locked adjustments, and movement audit logs.
 */
@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    public AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryItemResponse>>> listInventory(
            @RequestParam(required = false) Integer lowStockThreshold,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<InventoryItemResponse> result = inventoryService.listInventory(lowStockThreshold, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @PostMapping("/import")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> importStock(
            @Valid @RequestBody InventoryImportRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.importStock(request, principal)));
    }

    @PostMapping("/adjust")
    public ResponseEntity<ApiResponse<InventoryItemResponse>> adjustStock(
            @Valid @RequestBody InventoryAdjustRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(inventoryService.adjustStock(request, principal)));
    }

    @GetMapping("/{variantId}/movements")
    public ResponseEntity<ApiResponse<List<InventoryMovementResponse>>> listMovements(
            @PathVariable Long variantId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<InventoryMovementResponse> result = inventoryService.listMovements(variantId, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }
}
