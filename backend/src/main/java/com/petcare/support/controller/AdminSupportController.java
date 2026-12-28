package com.petcare.support.controller;

import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.support.domain.SupportTicketStatus;
import com.petcare.support.dto.SupportMessageRequest;
import com.petcare.support.dto.SupportTicketDetailResponse;
import com.petcare.support.dto.SupportTicketResponse;
import com.petcare.support.dto.UpdateSupportStatusRequest;
import com.petcare.support.service.SupportService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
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
 * Admin-only REST endpoints for managing the CSKH support ticket queue, replies, and status changes.
 */
@RestController
@RequestMapping("/api/v1/admin/support/tickets")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSupportController {

    private final SupportService supportService;

    public AdminSupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SupportTicketResponse>>> listTickets(
            @RequestParam(required = false) SupportTicketStatus status,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<SupportTicketResponse> result = supportService.listAdminTickets(status, unreadOnly, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> getTicket(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(supportService.getAdminTicket(id)));
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> replyTicket(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SupportMessageRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(supportService.replyAdminTicket(principal.userId(), id, request)));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse<SupportTicketDetailResponse>> updateTicketStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateSupportStatusRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(supportService.updateAdminTicketStatus(id, request)));
    }
}
