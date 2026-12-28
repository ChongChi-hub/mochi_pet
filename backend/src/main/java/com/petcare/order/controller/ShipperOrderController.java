package com.petcare.order.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.domain.OrderStatus;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.dto.OrderSummaryResponse;
import com.petcare.order.dto.ShipperDeliveryFailureRequest;
import com.petcare.order.dto.ShipperLocationRequest;
import com.petcare.order.service.OrderService;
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
 * Shipper and admin REST endpoints for claiming available orders and completing deliveries.
 */
@RestController
@RequestMapping("/api/v1/shipper/orders")
@PreAuthorize("hasAnyRole('SHIPPER', 'ADMIN')")
public class ShipperOrderController {

    private final OrderService orderService;

    public ShipperOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderSummaryResponse>>> listOrders(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false, defaultValue = "AVAILABLE") String scope,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<OrderSummaryResponse> result = orderService.listShipperOrders(principal, scope, status, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrder(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getShipperOrder(code, principal)));
    }

    @PostMapping("/{code}/accept")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> acceptOrder(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.acceptOrderForShipping(code, principal)));
    }

    @PostMapping("/{code}/complete")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> completeOrder(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.completeShippedOrder(code, principal)));
    }

    @PostMapping("/{code}/fail")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> failOrder(
            @PathVariable String code,
            @Valid @RequestBody ShipperDeliveryFailureRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.failShippedOrder(code, request, principal)));
    }

    @PostMapping("/{code}/redeliver")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> redeliverOrder(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.redeliverOrder(code, principal)));
    }

    @PostMapping("/{code}/location")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> updateLocation(
            @PathVariable String code,
            @Valid @RequestBody ShipperLocationRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.updateShipperLocation(code, request, principal)));
    }
}
