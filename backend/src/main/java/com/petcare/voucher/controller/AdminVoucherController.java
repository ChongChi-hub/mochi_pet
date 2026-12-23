package com.petcare.voucher.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.voucher.dto.AdminVoucherRequest;
import com.petcare.voucher.dto.AdminVoucherStatusRequest;
import com.petcare.voucher.dto.VoucherResponse;
import com.petcare.voucher.service.VoucherService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only REST endpoints for managing limited-quantity promotional vouchers.
 */
@RestController
@RequestMapping("/api/v1/admin/vouchers")
@PreAuthorize("hasRole('ADMIN')")
public class AdminVoucherController {

    private final VoucherService voucherService;

    public AdminVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> listVouchers() {
        return ResponseEntity.ok(ApiResponse.ok(voucherService.listAllVouchers()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<VoucherResponse>> createVoucher(
            @Valid @RequestBody AdminVoucherRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(voucherService.createVoucher(request)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<VoucherResponse>> updateVoucher(
            @PathVariable Long id,
            @Valid @RequestBody AdminVoucherRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(voucherService.updateVoucher(id, request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<VoucherResponse>> updateVoucherStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminVoucherStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(voucherService.updateVoucherStatus(id, request.isActive())));
    }
}
