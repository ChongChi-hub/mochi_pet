package com.petcare.payment.controller;

import com.petcare.common.api.ApiResponse;
import com.petcare.payment.dto.BalancePaymentRequest;
import com.petcare.payment.dto.BalancePaymentResponse;
import com.petcare.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Staff and admin REST endpoints for collecting remaining 70% spa booking balances.
 */
@RestController
@RequestMapping("/api/v1/admin/bookings")
@PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'GROOMER')")
public class AdminBookingPaymentController {

    private final PaymentService paymentService;

    public AdminBookingPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{code}/balance-payment")
    public ResponseEntity<ApiResponse<BalancePaymentResponse>> recordBalancePayment(
            @PathVariable String code,
            @Valid @RequestBody BalancePaymentRequest request,
            HttpServletRequest httpRequest
    ) {
        String clientIp = PaymentController.extractClientIp(httpRequest);
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.recordBookingBalancePayment(code, request, clientIp)
        ));
    }
}
