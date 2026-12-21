package com.petcare.booking.controller;

import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.dto.BookingDetailResponse;
import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.booking.dto.BookingSummaryResponse;
import com.petcare.booking.dto.UpdateBookingProgressRequest;
import com.petcare.booking.service.BookingService;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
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
 * Groomer and admin REST endpoints for viewing assigned schedules and advancing service execution.
 */
@RestController
@RequestMapping("/api/v1/staff/bookings")
@PreAuthorize("hasAnyRole('GROOMER', 'ADMIN')")
public class StaffBookingController {

    private final BookingService bookingService;

    public StaffBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/today")
    public ResponseEntity<ApiResponse<List<BookingSummaryResponse>>> listTodayBookings(
            @RequestParam(required = false) Long groomerId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.listStaffTodayBookings(groomerId, principal)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookingSummaryResponse>>> listBookings(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long groomerId,
            @RequestParam(required = false, defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "20") int size,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        Page<BookingSummaryResponse> result = bookingService.listStaffBookings(
                status, date, groomerId, page, size, principal
        );
        return ResponseEntity.ok(ApiResponse.ok(result.getContent(), ApiMeta.from(result)));
    }

    @PostMapping("/{code}/start")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> startBooking(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.startStaffBooking(code, principal)));
    }

    @PostMapping("/{code}/complete")
    public ResponseEntity<ApiResponse<BookingDetailResponse>> completeBooking(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.completeStaffBooking(code, principal)));
    }

    @GetMapping("/{code}/progress")
    public ResponseEntity<ApiResponse<List<BookingProgressResponse>>> getBookingProgress(
            @PathVariable String code,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getStaffBookingProgress(code, principal)));
    }

    @PostMapping("/{code}/progress")
    public ResponseEntity<ApiResponse<BookingProgressResponse>> addProgress(
            @PathVariable String code,
            @Valid @RequestBody UpdateBookingProgressRequest request,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        BookingProgressResponse created = bookingService.addStaffBookingProgress(code, request, principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(created));
    }
}
