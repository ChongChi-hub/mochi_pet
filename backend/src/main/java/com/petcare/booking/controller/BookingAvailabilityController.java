package com.petcare.booking.controller;

import com.petcare.booking.dto.AvailabilityResponse;
import com.petcare.booking.service.BookingAvailabilityService;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.security.AuthPrincipal;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Customer REST endpoint for querying available booking time slots and groomers.
 */
@RestController
@RequestMapping("/api/v1/bookings")
public class BookingAvailabilityController {

    private final BookingAvailabilityService bookingAvailabilityService;

    public BookingAvailabilityController(BookingAvailabilityService bookingAvailabilityService) {
        this.bookingAvailabilityService = bookingAvailabilityService;
    }

    @GetMapping("/availability")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<AvailabilityResponse>> getAvailability(
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long petId,
            @RequestParam(required = false) Long groomerId,
            @AuthenticationPrincipal AuthPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                bookingAvailabilityService.getAvailability(serviceId, date, petId, groomerId, principal)
        ));
    }
}
