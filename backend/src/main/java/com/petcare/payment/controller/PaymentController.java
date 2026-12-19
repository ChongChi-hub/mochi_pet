package com.petcare.payment.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.dto.VnpayCreateRequest;
import com.petcare.payment.dto.VnpayCreateResponse;
import com.petcare.payment.dto.VnpayIpnResponse;
import com.petcare.payment.dto.VnpayReturnResponse;
import com.petcare.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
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
 * Payment REST endpoints for VNPay URL creation, public return/IPN callbacks, and transaction lookup.
 */
@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/vnpay/create")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<VnpayCreateResponse>> createVnpayPayment(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody VnpayCreateRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        VnpayCreateResponse response = paymentService.createVnpayPayment(principal.userId(), request, clientIp);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping("/vnpay/return")
    public ResponseEntity<ApiResponse<VnpayReturnResponse>> vnpayReturn(
            @RequestParam Map<String, String> params
    ) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.verifyReturn(params)));
    }

    @GetMapping("/vnpay/ipn")
    public ResponseEntity<VnpayIpnResponse> vnpayIpn(
            @RequestParam Map<String, String> params
    ) {
        return ResponseEntity.ok(paymentService.handleIpn(params));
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

    private static String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            int commaIdx = forwardedFor.indexOf(',');
            String firstIp = commaIdx > 0 ? forwardedFor.substring(0, commaIdx) : forwardedFor;
            if (!firstIp.isBlank()) {
                return firstIp.trim();
            }
        }
        return request.getRemoteAddr();
    }
}
