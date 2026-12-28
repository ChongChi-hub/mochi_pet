package com.petcare.support.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.support.dto.CreateSupportTicketRequest;
import com.petcare.support.dto.SupportMessageRequest;
import com.petcare.support.dto.SupportTicketDetailResponse;
import com.petcare.support.dto.SupportTicketResponse;
import com.petcare.support.service.SupportService;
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
 * Customer-only REST endpoints for creating, viewing, and replying to CSKH support tickets.
 */
@RestController
@RequestMapping("/api/v1/support/tickets")
@PreAuthorize("hasRole('CUSTOMER')")
public class CustomerSupportController {

    private final SupportService supportService;

    public CustomerSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SupportTicketResponse>>> listTickets(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<SupportTicketResponse> result = supportService.listCustomerTickets(principal.userId(), page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> createTicket(
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody CreateSupportTicketRequest request
    ) {
        SupportTicketDetailResponse created = supportService.createTicket(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> getTicket(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(supportService.getCustomerTicket(principal.userId(), id)));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> addMessage(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SupportMessageRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(supportService.addCustomerMessage(principal.userId(), id, request)));
    }
}
