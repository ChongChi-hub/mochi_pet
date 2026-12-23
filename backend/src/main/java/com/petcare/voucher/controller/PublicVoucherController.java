package com.petcare.voucher.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.voucher.dto.VoucherPreviewRequest;
import com.petcare.voucher.dto.VoucherPreviewResponse;
import com.petcare.voucher.dto.VoucherResponse;
import com.petcare.voucher.service.VoucherService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public and customer REST endpoints for browsing available vouchers and previewing discounts.
 */
@RestController
@RequestMapping("/api/v1/vouchers")
public class PublicVoucherController {

    private final VoucherService voucherService;

    public PublicVoucherController(VoucherService voucherService) {
        this.voucherService = voucherService;
    }

    @GetMapping("/available")
    public ResponseEntity<ApiResponse<List<VoucherResponse>>> listAvailableVouchers() {
        return ResponseEntity.ok(ApiResponse.ok(voucherService.listAvailableVouchers()));
    }

    @PostMapping("/preview")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<VoucherPreviewResponse>> previewVoucher(
            @Valid @RequestBody VoucherPreviewRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(voucherService.previewVoucher(request)));
    }
}
