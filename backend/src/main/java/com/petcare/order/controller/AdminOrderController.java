package com.petcare.order.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.dto.PosCustomerLookupResponse;
import com.petcare.common.dto.PosPaymentInitResult;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.PaymentPort;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
import com.petcare.order.dto.OrderDetailResponse;
import com.petcare.order.dto.OrderSummaryResponse;
import com.petcare.order.dto.PosCheckoutRequest;
import com.petcare.order.dto.PosCheckoutResponse;
import com.petcare.order.dto.UpdateOrderStatusRequest;
import com.petcare.order.service.OrderService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin and sales REST endpoints for order management, counter POS checkout, and fulfillment transitions.
 */
@RestController
@RequestMapping("/api/v1/admin/orders")
@PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
public class AdminOrderController {

    private final OrderService orderService;
    private final PaymentPort paymentPort;
    private final IdentityPort identityPort;

    public AdminOrderController(
            OrderService orderService,
            PaymentPort paymentPort,
            IdentityPort identityPort
    ) {
        this.orderService = orderService;
        this.paymentPort = paymentPort;
        this.identityPort = identityPort;
    }

    @GetMapping("/pos/customers")
    public ResponseEntity<ApiResponse<List<PosCustomerLookupResponse>>> searchPosCustomers(
            @RequestParam(required = false, defaultValue = "") String q
    ) {
        return ResponseEntity.ok(ApiResponse.ok(identityPort.searchCustomersForPos(q)));
    }

    @PostMapping("/pos")
    public ResponseEntity<ApiResponse<PosCheckoutResponse>> createPosOrder(
            @Valid @RequestBody PosCheckoutRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        OrderDetailResponse created = orderService.createPosOrder(principal.userId(), request);
        if (created.paymentMethod() == PaymentMethod.CASH || created.status() == OrderStatus.COMPLETED) {
            return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                    new PosCheckoutResponse(created, null, null, created.latestPaymentTxnRef(), false)
            ));
        }
        PosPaymentInitResult paymentInit = paymentPort.createPosPayosPayment(created.code());
        OrderDetailResponse updated = orderService.getAdminOrder(created.code());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
                new PosCheckoutResponse(
                        updated,
                        paymentInit.paymentUrl(),
                        paymentInit.qrCode(),
                        paymentInit.txnRef(),
                        paymentInit.payosLinkAvailable()
                )
        ));
    }

    @PostMapping("/{code}/confirm-pos-transfer")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> confirmPosBankTransfer(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.confirmPosBankTransfer(code, principal)));
    }

    @PostMapping("/{code}/cancel-pos")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> cancelPosOrder(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.cancelPosOrder(code, principal)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<OrderSummaryResponse>>> listOrders(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<OrderSummaryResponse> result = orderService.listAdminOrders(status, paymentMethod, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrder(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getAdminOrder(code)));
    }

    @PutMapping("/{code}/status")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> updateOrderStatus(
            @PathVariable String code,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.updateAdminOrderStatus(code, request, principal)));
    }
}
