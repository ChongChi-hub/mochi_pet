package com.petcare.booking.controller;

import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.dto.BookingDetailResponse;
import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.booking.dto.BookingSummaryResponse;
import com.petcare.booking.dto.CreateBookingRequest;
import com.petcare.booking.dto.RescheduleBookingRequest;
import com.petcare.booking.service.BookingService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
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
 * Customer-only REST endpoints for booking creation, history, detail, cancellation, and rescheduling.
 */
@RestController
@RequestMapping("/api/v1/bookings")
@PreAuthorize("hasRole('CUSTOMER')")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingDetailResponse>> createBooking(
            @Valid @RequestBody CreateBookingRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        BookingDetailResponse created = bookingService.createBooking(request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookingSummaryResponse>>> listBookings(
            @AuthenticationPrincipal AuthPrincipal principal,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size
    ) {
        Page<BookingSummaryResponse> result = bookingService.listCustomerBookings(principal, status, page, size);
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @GetMapping("/{code}")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> getBooking(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getCustomerBooking(code, principal)));
    }

    @GetMapping("/{code}/progress")
    public ResponseEntity<ApiResponse<List<BookingProgressResponse>>> getBookingProgress(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getCustomerBookingProgress(code, principal)));
    }

    @PostMapping("/{code}/cancel")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> cancelBooking(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal,
            @Valid @RequestBody(required = false) RefundBankInfoRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.cancelCustomerBooking(code, principal, request)));
    }

    @PostMapping("/{code}/reschedule")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> rescheduleBooking(
            @PathVariable String code,
            @Valid @RequestBody RescheduleBookingRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.rescheduleCustomerBooking(code, request, principal)));
    }
}
