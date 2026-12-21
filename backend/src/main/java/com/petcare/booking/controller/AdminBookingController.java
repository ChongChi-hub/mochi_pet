package com.petcare.booking.controller;

import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.dto.AssignGroomerRequest;
import com.petcare.booking.dto.BookingDetailResponse;
import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.booking.dto.BookingSummaryResponse;
import com.petcare.booking.dto.UpdateBookingStatusRequest;
import com.petcare.booking.service.BookingService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin and sales desk REST endpoints for booking oversight, check-in/no-show transitions, and groomer assignment.
 */
@RestController
@RequestMapping("/api/v1/admin/bookings")
@PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
public class AdminBookingController {

    private final BookingService bookingService;

    public AdminBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookingSummaryResponse>>> listBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long groomerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<BookingSummaryResponse> result = bookingService.listAdminBookings(status, groomerId, date, q, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> getBooking(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getAdminBooking(code)));
    }

    @GetMapping("/{code}/progress")
    public ResponseEntity<ApiResponse<List<BookingProgressResponse>>> getBookingProgress(@PathVariable String code) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getAdminBookingProgress(code)));
    }

    @PutMapping("/{code}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> assignGroomer(
            @PathVariable String code,
            @Valid @RequestBody AssignGroomerRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.assignGroomer(code, request)));
    }

    @PutMapping("/{code}/status")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> updateStatus(
            @PathVariable String code,
            @Valid @RequestBody UpdateBookingStatusRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.updateAdminBookingStatus(code, request, principal)));
    }
}
