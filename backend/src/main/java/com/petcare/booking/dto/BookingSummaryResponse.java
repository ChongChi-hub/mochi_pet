package com.petcare.booking.dto;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.domain.ServiceType;
import java.time.Instant;

/**
 * Summary representation of a booking for customer, admin, and groomer listing endpoints.
 */
public record BookingSummaryResponse(
        Long id,
        String code,
        BookingStatus status,
        Long serviceId,
        String serviceName,
        ServiceType serviceType,
        Long petId,
        String petName,
        Long groomerId,
        String groomerName,
        Instant startTime,
        Instant endTime,
        long totalAmount,
        long depositAmount,
        long paidAmount,
        Instant holdExpiresAt,
        Instant createdAt,
        boolean refundPending
) {
    public BookingSummaryResponse(
            Long id,
            String code,
            BookingStatus status,
            Long serviceId,
            String serviceName,
            ServiceType serviceType,
            Long petId,
            String petName,
            Long groomerId,
            String groomerName,
            Instant startTime,
            Instant endTime,
            long totalAmount,
            long depositAmount,
            long paidAmount,
            Instant holdExpiresAt,
            Instant createdAt
    ) {
        this(
                id,
                code,
                status,
                serviceId,
                serviceName,
                serviceType,
                petId,
                petName,
                groomerId,
                groomerName,
                startTime,
                endTime,
                totalAmount,
                depositAmount,
                paidAmount,
                holdExpiresAt,
                createdAt,
                false
        );
    }

    public static BookingSummaryResponse from(Booking booking, long paidAmount) {
        return from(booking, paidAmount, false);
    }

    public static BookingSummaryResponse from(Booking booking, long paidAmount, boolean refundPending) {
        return new BookingSummaryResponse(
                booking.getId(),
                booking.getCode(),
                booking.getStatus(),
                booking.getService().getId(),
                booking.getService().getName(),
                booking.getService().getType(),
                booking.getPet().getId(),
                booking.getPet().getName(),
                booking.getGroomer().getId(),
                booking.getGroomer().getFullName(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getTotalAmount(),
                booking.getDepositAmount(),
                paidAmount,
                booking.getHoldExpiresAt(),
                booking.getCreatedAt(),
                refundPending
        );
    }
}
