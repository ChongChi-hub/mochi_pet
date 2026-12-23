package com.petcare.payment.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.dto.PayosCreateRequest;
import com.petcare.payment.dto.PayosCreateResponse;
import com.petcare.payment.dto.PayosReturnResponse;
import com.petcare.payment.dto.PayosWebhookRequest;
import com.petcare.payment.dto.PayosWebhookResponse;
import com.petcare.payment.dto.RefundBankInfoRequest;
import com.petcare.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Payment REST endpoints for PayOS VietQR link creation, public return/webhook callbacks, and transaction lookup.
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/payos/create")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PayosCreateResponse>> createPayosPayment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody PayosCreateRequest request
    ) {
        PayosCreateResponse response = paymentService.createPayosPayment(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/payos/return")
    public ResponseEntity<ApiResponse<PayosReturnResponse>> payosReturn(
            @RequestParam(required = false) Long orderCode,
            @RequestParam(required = false) Boolean cancel
    ) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.verifyAndSyncReturn(orderCode, cancel)));
    }

    @PostMapping("/payos/webhook")
    public ResponseEntity<PayosWebhookResponse> payosWebhook(
            @RequestBody(required = false) PayosWebhookRequest payload
    ) {
        return ResponseEntity.ok(paymentService.handlePayosWebhook(payload));
    }

    @GetMapping("/{txnRef}")
    @PreAuthorize("hasAnyRole('CUSTOMER', 'ADMIN', 'SALES')")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable String txnRef
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.getPayment(principal.userId(), principal.role(), txnRef)
        ));
    }

    @PutMapping("/{id}/refund-bank-info")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentResponse>> updateRefundBankInfo(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RefundBankInfoRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.updateRefundBankInfo(principal.userId(), id, request)
        ));
    }
}
