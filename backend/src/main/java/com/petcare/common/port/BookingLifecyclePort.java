package com.petcare.common.port;

import com.petcare.common.domain.BookingStatus;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Booking lifecycle and availability query port enabling identity, payment, and engagement
 * services to read or transition bookings without cross-cluster JPA coupling.
 */
public interface BookingLifecyclePort {

    Optional<BookingContext> lockBookingByCode(String bookingCode);

    Optional<BookingContext> lockBookingById(Long bookingId);

    boolean existsBookingOwnedByCustomer(String bookingCode, Long customerId);

    boolean existsBookingForPet(Long petId);

    boolean existsBookingForPetAndGroomer(Long petId, Long groomerId);

    long countBookingsByStatuses(Collection<BookingStatus> statuses);

    long countBookingsByGroomerAndStatuses(Long groomerId, Collection<BookingStatus> statuses);

    BookingContext markBookingDepositPaid(Long bookingId);

    List<CustomerBookingSummary> listRecentCustomerBookings(Long customerId, int limit);

    List<ServiceSummaryInfo> listPublicServices();

    List<GroomerShiftWindow> listShiftsByDayOfWeek(short dayOfWeek);

    List<GroomerBusyWindow> listActiveOverlappingBookings(
            Collection<Long> groomerIds,
            Instant windowStart,
            Instant windowEnd
    );

    record BookingContext(
            Long id,
            String code,
            Long customerId,
            Long groomerId,
            BookingStatus status,
            Long totalAmount,
            Long depositAmount,
            Instant holdExpiresAt
    ) {
    }

    record CustomerBookingSummary(
            String code,
            String serviceName,
            String petName,
            String status,
            Instant startTime
    ) {
    }

    record ServiceSummaryInfo(
            Long id,
            String name,
            String type,
            Long minPrice,
            Long maxPrice,
            Integer minDurationMinutes
    ) {
    }

    record GroomerShiftWindow(
            Long staffId,
            LocalTime startTime,
            LocalTime endTime
    ) {
    }

    record GroomerBusyWindow(
            Long groomerId,
            Instant startTime,
            Instant endTime
    ) {
    }
}
