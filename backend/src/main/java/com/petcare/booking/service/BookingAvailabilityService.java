package com.petcare.booking.service;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.dto.AvailabilityResponse;
import com.petcare.booking.dto.AvailabilitySlotResponse;
import com.petcare.booking.dto.GroomerOptionResponse;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.service.PetAccessPolicy;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Computes bookable 30-minute spa/grooming/hotel slots and available groomers in Asia/Ho_Chi_Minh time.
 */
@Service
public class BookingAvailabilityService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter SLOT_LABEL_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final int SLOT_STEP_MINUTES = 30;
    private static final int MIN_LEAD_MINUTES = 15;

    private final ServicePriceRuleRepository servicePriceRuleRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final PetAccessPolicy petAccessPolicy;
    private final ServiceCatalogService serviceCatalogService;
    private final Clock clock;

    @Autowired
    public BookingAvailabilityService(
            ServicePriceRuleRepository servicePriceRuleRepository,
            StaffShiftRepository staffShiftRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy,
            ServiceCatalogService serviceCatalogService
    ) {
        this(
                servicePriceRuleRepository,
                staffShiftRepository,
                bookingRepository,
                userRepository,
                petAccessPolicy,
                serviceCatalogService,
                Clock.systemUTC()
        );
    }

    public BookingAvailabilityService(
            ServicePriceRuleRepository servicePriceRuleRepository,
            StaffShiftRepository staffShiftRepository,
            BookingRepository bookingRepository,
            UserRepository userRepository,
            PetAccessPolicy petAccessPolicy,
            ServiceCatalogService serviceCatalogService,
            Clock clock
    ) {
        this.servicePriceRuleRepository = servicePriceRuleRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.petAccessPolicy = petAccessPolicy;
        this.serviceCatalogService = serviceCatalogService;
        this.clock = clock;
    }

    /**
     * Computes available 30-minute start slots on the given Vietnam date for a service and optional pet/groomer.
     */
    @Transactional(readOnly = true)
    public AvailabilityResponse getAvailability(
            Long serviceId,
            LocalDate date,
            Long petId,
            Long groomerId,
            AuthPrincipal principal
    ) {
        ServiceItem service = serviceCatalogService.requireActiveService(serviceId);
        int durationMinutes = resolveDurationMinutes(service, petId, principal);
        List<GroomerOptionResponse> activeGroomers = userRepository
                .findByRoleAndStatus(UserRole.GROOMER, UserStatus.ACTIVE)
                .stream()
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(User::getId))
                .map(GroomerOptionResponse::from)
                .toList();

        List<StaffShift> shifts = findActiveGroomerShiftsForDate(date, groomerId);
        if (shifts.isEmpty()) {
            return new AvailabilityResponse(date, service.getId(), durationMinutes, List.of(), activeGroomers);
        }

        List<Long> groomerIds = shifts.stream()
                .map(shift -> shift.getStaff().getId())
                .distinct()
                .toList();

        Instant dayStart = date.atStartOfDay(VN_ZONE).toInstant();
        Instant dayEnd = date.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
        Map<Long, List<Booking>> activeBookingsByGroomer = bookingRepository
                .findActiveOverlappingForGroomersInWindow(
                        groomerIds,
                        dayStart,
                        dayEnd.plus(durationMinutes, ChronoUnit.MINUTES)
                )
                .stream()
                .collect(Collectors.groupingBy(booking -> booking.getGroomer().getId()));

        Instant minSlotStart = Instant.now(clock).plus(MIN_LEAD_MINUTES, ChronoUnit.MINUTES);
        Map<Instant, List<GroomerOptionResponse>> slotGroomers = new TreeMap<>();

        for (StaffShift shift : shifts) {
            User groomer = shift.getStaff();
            List<Booking> groomerBookings = activeBookingsByGroomer.getOrDefault(groomer.getId(), List.of());
            LocalDateTime shiftStartDt = date.atTime(shift.getStartTime());
            LocalDateTime shiftEndDt = date.atTime(shift.getEndTime());

            for (LocalDateTime cursor = shiftStartDt; cursor.isBefore(shiftEndDt); cursor = cursor.plusMinutes(SLOT_STEP_MINUTES)) {
                Instant slotStart = cursor.atZone(VN_ZONE).toInstant();
                Instant slotEnd = slotStart.plus(durationMinutes, ChronoUnit.MINUTES);
                if (!fitsShiftBoundary(service, date, shift, slotStart, slotEnd)) {
                    break;
                }
                if (slotStart.isBefore(minSlotStart)) {
                    continue;
                }
                if (!hasOverlappingBooking(groomerBookings, slotStart, slotEnd)) {
                    slotGroomers.computeIfAbsent(slotStart, ignored -> new ArrayList<>())
                            .add(GroomerOptionResponse.from(groomer));
                }
            }
        }

        List<AvailabilitySlotResponse> slots = slotGroomers.entrySet().stream()
                .map(entry -> {
                    Instant start = entry.getKey();
                    Instant end = start.plus(durationMinutes, ChronoUnit.MINUTES);
                    String label = SLOT_LABEL_FORMATTER.format(start.atZone(VN_ZONE).toLocalTime());
                    return new AvailabilitySlotResponse(start, end, label, List.copyOf(entry.getValue()));
                })
                .toList();

        return new AvailabilityResponse(date, service.getId(), durationMinutes, slots, activeGroomers);
    }

    /**
     * Finds active groomers whose shift covers the requested window and who have no overlapping active bookings.
     */
    @Transactional(readOnly = true)
    public List<User> findAvailableGroomersForWindow(
            ServiceItem service,
            Instant startTime,
            Instant endTime,
            Long requestedGroomerId
    ) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Khoảng thời gian đặt lịch không hợp lệ");
        }

        LocalDate localDate = startTime.atZone(VN_ZONE).toLocalDate();
        List<StaffShift> candidateShifts = findActiveGroomerShiftsForDate(localDate, requestedGroomerId)
                .stream()
                .filter(shift -> fitsShiftBoundary(service, localDate, shift, startTime, endTime))
                .toList();
        if (candidateShifts.isEmpty()) {
            return List.of();
        }

        List<Long> candidateIds = candidateShifts.stream()
                .map(shift -> shift.getStaff().getId())
                .distinct()
                .toList();

        Set<Long> busyGroomerIds = bookingRepository
                .findActiveOverlappingForGroomersInWindow(candidateIds, startTime, endTime)
                .stream()
                .map(booking -> booking.getGroomer().getId())
                .collect(Collectors.toSet());

        return candidateShifts.stream()
                .map(StaffShift::getStaff)
                .filter(groomer -> !busyGroomerIds.contains(groomer.getId()))
                .toList();
    }

    /**
     * Checks whether the specified active groomer has a shift covering the requested window in Asia/Ho_Chi_Minh time.
     */
    @Transactional(readOnly = true)
    public boolean isGroomerOnShiftForWindow(
            ServiceItem service,
            Instant startTime,
            Instant endTime,
            Long groomerId
    ) {
        if (groomerId == null || startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            return false;
        }
        LocalDate localDate = startTime.atZone(VN_ZONE).toLocalDate();
        return findActiveGroomerShiftsForDate(localDate, groomerId).stream()
                .anyMatch(shift -> fitsShiftBoundary(service, localDate, shift, startTime, endTime));
    }

    private int resolveDurationMinutes(ServiceItem service, Long petId, AuthPrincipal principal) {
        if (petId != null) {
            Pet pet = petAccessPolicy.requireOwnedPet(petId, principal);
            ServicePriceRule matchedRule = serviceCatalogService.resolveMatchingRule(service, pet);
            return matchedRule.getDurationMinutes();
        }

        List<ServicePriceRule> rules = servicePriceRuleRepository
                .findByServiceIdOrderBySpeciesAscMinWeightKgAsc(service.getId());
        if (rules.isEmpty()) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Dịch vụ chưa được cấu hình bảng giá");
        }
        return rules.stream()
                .mapToInt(ServicePriceRule::getDurationMinutes)
                .min()
                .orElseThrow();
    }

    private List<StaffShift> findActiveGroomerShiftsForDate(LocalDate date, Long groomerId) {
        if (groomerId != null && !userRepository.existsById(groomerId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên chăm sóc");
        }

        short dayOfWeek = (short) date.getDayOfWeek().getValue();
        return staffShiftRepository
                .findByDayOfWeekAndStaffStatusOrderByStaffIdAsc(dayOfWeek, UserStatus.ACTIVE)
                .stream()
                .filter(shift -> shift.getStaff().getRole() == UserRole.GROOMER)
                .filter(shift -> groomerId == null || shift.getStaff().getId().equals(groomerId))
                .toList();
    }

    private boolean fitsShiftBoundary(
            ServiceItem service,
            LocalDate shiftDate,
            StaffShift shift,
            Instant slotStart,
            Instant slotEnd
    ) {
        Instant shiftStart = shiftDate.atTime(shift.getStartTime()).atZone(VN_ZONE).toInstant();
        Instant shiftEnd = shiftDate.atTime(shift.getEndTime()).atZone(VN_ZONE).toInstant();

        if (service.getType() == ServiceType.HOTEL) {
            // Hotel stays only require check-in within the groomer's shift; overlap checks still use full duration.
            return !slotStart.isBefore(shiftStart) && slotStart.isBefore(shiftEnd);
        }
        return !slotStart.isBefore(shiftStart) && !slotEnd.isAfter(shiftEnd);
    }

    private boolean hasOverlappingBooking(List<Booking> bookings, Instant slotStart, Instant slotEnd) {
        return bookings.stream()
                .anyMatch(booking -> booking.getStartTime().isBefore(slotEnd)
                        && booking.getEndTime().isAfter(slotStart));
    }
}
