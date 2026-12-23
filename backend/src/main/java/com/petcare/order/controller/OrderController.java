package com.petcare.order.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.dto.CheckoutRequest;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.dto.OrderSummaryResponse;
import com.petcare.order.dto.ShippingQuoteRequest;
import com.petcare.order.dto.ShippingQuoteResponse;
import com.petcare.order.service.OrderService;
import com.petcare.payment.dto.RefundBankInfoRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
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
 * Customer-only REST endpoints for checkout, order history, order detail, and cancellation.
 */
@RestController
@RequestMapping("/api/v1/orders")
@PreAuthorize("hasRole('CUSTOMER')")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/shipping-quote")
    public ResponseEntity<ApiResponse<ShippingQuoteResponse>> quoteShipping(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody ShippingQuoteRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.quoteShipping(principal.userId(), request)));
    }

    @PostMapping("/checkout")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> checkout(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CheckoutRequest request
    ) {
        OrderDetailResponse response = orderService.checkout(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderSummaryResponse>>> listOrders(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<OrderSummaryResponse> result = orderService.listCustomerOrders(principal.userId(), status, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrder(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable String code
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getCustomerOrder(principal.userId(), code)));
    }

    @PostMapping("/{code}/cancel")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> cancelOrder(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable String code,
            @Valid @RequestBody(required = false) RefundBankInfoRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.cancelCustomerOrder(principal.userId(), code, request)));
    }
}
