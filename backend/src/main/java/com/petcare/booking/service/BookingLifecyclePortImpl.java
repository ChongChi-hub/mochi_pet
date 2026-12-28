package com.petcare.booking.service;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.domain.BookingStatus;
import com.petcare.common.port.BookingLifecyclePort;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Local in-process implementation of {@link BookingLifecyclePort} owned by the booking bounded context.
 */
@Service
public class BookingLifecyclePortImpl implements BookingLifecyclePort {

    private final BookingRepository bookingRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final ServiceCatalogService serviceCatalogService;

    public BookingLifecyclePortImpl(
            BookingRepository bookingRepository,
            StaffShiftRepository staffShiftRepository,
            ServiceCatalogService serviceCatalogService
    ) {
        this.bookingRepository = bookingRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.serviceCatalogService = serviceCatalogService;
    }

    @Override
    @Transactional
    public Optional<BookingContext> lockBookingByCode(String bookingCode) {
        return bookingRepository.findByCodeForUpdate(bookingCode).map(BookingLifecyclePortImpl::toContext);
    }

    @Override
    @Transactional
    public Optional<BookingContext> lockBookingById(Long bookingId) {
        return bookingRepository.findByIdForUpdate(bookingId).map(BookingLifecyclePortImpl::toContext);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBookingOwnedByCustomer(String bookingCode, Long customerId) {
        return bookingCode != null
                && customerId != null
                && bookingRepository.existsByCodeAndCustomerId(bookingCode, customerId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBookingForPet(Long petId) {
        return petId != null && bookingRepository.existsByPetId(petId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBookingForPetAndGroomer(Long petId, Long groomerId) {
        return petId != null
                && groomerId != null
                && bookingRepository.existsByPetIdAndGroomerId(petId, groomerId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countBookingsByStatuses(Collection<BookingStatus> statuses) {
        return bookingRepository.countByStatusIn(statuses);
    }

    @Override
    @Transactional(readOnly = true)
    public long countBookingsByGroomerAndStatuses(Long groomerId, Collection<BookingStatus> statuses) {
        return bookingRepository.countByGroomerIdAndStatusIn(groomerId, statuses);
    }

    @Override
    @Transactional
    public BookingContext markBookingDepositPaid(Long bookingId) {
        Booking booking = bookingRepository.findByIdForUpdate(bookingId).orElseThrow();
        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookingRepository.saveAndFlush(booking);
        return toContext(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerBookingSummary> listRecentCustomerBookings(Long customerId, int limit) {
        if (customerId == null) {
            return List.of();
        }
        return bookingRepository.findByCustomerIdOrderByStartTimeDescIdDesc(customerId, PageRequest.of(0, limit))
                .getContent()
                .stream()
                .map(b -> new CustomerBookingSummary(
                        b.getCode(),
                        b.getService().getName(),
                        b.getPetName(),
                        b.getStatus().name(),
                        b.getStartTime()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ServiceSummaryInfo> listPublicServices() {
        return serviceCatalogService.listPublicServices(null).stream()
                .map(s -> new ServiceSummaryInfo(
                        s.id(),
                        s.name(),
                        s.type() != null ? s.type().name() : null,
                        s.minPrice(),
                        s.maxPrice(),
                        s.minDurationMinutes()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroomerShiftWindow> listShiftsByDayOfWeek(short dayOfWeek) {
        return staffShiftRepository.findByDayOfWeekOrderByStaffIdAsc(dayOfWeek).stream()
                .map(shift -> new GroomerShiftWindow(
                        shift.getStaffId(),
                        shift.getStartTime(),
                        shift.getEndTime()
                ))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroomerBusyWindow> listActiveOverlappingBookings(
            Collection<Long> groomerIds,
            Instant windowStart,
            Instant windowEnd
    ) {
        if (groomerIds == null || groomerIds.isEmpty()) {
            return List.of();
        }
        return bookingRepository.findActiveOverlappingForGroomersInWindow(groomerIds, windowStart, windowEnd)
                .stream()
                .map(b -> new GroomerBusyWindow(b.getGroomerId(), b.getStartTime(), b.getEndTime()))
                .toList();
    }

    private static BookingContext toContext(Booking booking) {
        return new BookingContext(
                booking.getId(),
                booking.getCode(),
                booking.getCustomerId(),
                booking.getGroomerId(),
                booking.getStatus(),
                booking.getTotalAmount(),
                booking.getDepositAmount(),
                booking.getHoldExpiresAt()
        );
    }
}
