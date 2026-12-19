package com.petcare.booking.dto;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.domain.ServiceType;
import java.time.Instant;
import java.util.List;

/**
 * Detailed booking representation including payment ledger and action capability flags.
 */
public record BookingDetailResponse(
        Long id,
        String code,
        BookingStatus status,
        Long customerId,
        String customerName,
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
        long remainingAmount,
        Instant holdExpiresAt,
        String note,
        boolean canCancel,
        boolean canReschedule,
        List<BookingPaymentSummaryResponse> payments,
        Instant createdAt,
        Instant updatedAt
) {
    public static BookingDetailResponse from(
            Booking booking,
            long paidAmount,
            boolean canCancel,
            boolean canReschedule,
            List<BookingPaymentSummaryResponse> payments
    ) {
        long remainingAmount = Math.max(0L, booking.getTotalAmount() - paidAmount);
        return new BookingDetailResponse(
                booking.getId(),
                booking.getCode(),
                booking.getStatus(),
                booking.getCustomer().getId(),
                booking.getCustomer().getFullName(),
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
                remainingAmount,
                booking.getHoldExpiresAt(),
                booking.getNote(),
                canCancel,
                canReschedule,
                payments,
                booking.getCreatedAt(),
                booking.getUpdatedAt()
        );
    }
}
