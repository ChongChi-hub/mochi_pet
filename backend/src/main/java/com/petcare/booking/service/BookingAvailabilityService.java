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
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.PetSnapshot;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import com.petcare.common.security.AuthPrincipal;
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
import java.util.function.Function;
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
    private final IdentityPort identityPort;
    private final ServiceCatalogService serviceCatalogService;
    private final Clock clock;

    @Autowired
    public BookingAvailabilityService(
            ServicePriceRuleRepository servicePriceRuleRepository,
            StaffShiftRepository staffShiftRepository,
            BookingRepository bookingRepository,
            IdentityPort identityPort,
            ServiceCatalogService serviceCatalogService
    ) {
        this(
                servicePriceRuleRepository,
                staffShiftRepository,
                bookingRepository,
                identityPort,
                serviceCatalogService,
                Clock.systemUTC()
        );
    }

    public BookingAvailabilityService(
            ServicePriceRuleRepository servicePriceRuleRepository,
            StaffShiftRepository staffShiftRepository,
            BookingRepository bookingRepository,
            IdentityPort identityPort,
            ServiceCatalogService serviceCatalogService,
            Clock clock
    ) {
        this.servicePriceRuleRepository = servicePriceRuleRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.bookingRepository = bookingRepository;
        this.identityPort = identityPort;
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
        List<UserSnapshot> activeGroomerUsers = identityPort
                .findUsersByRoleAndStatus(UserRole.GROOMER, UserStatus.ACTIVE)
                .stream()
                .sorted(Comparator.comparing(UserSnapshot::fullName, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(UserSnapshot::id))
                .toList();
        List<GroomerOptionResponse> activeGroomers = activeGroomerUsers.stream()
                .map(GroomerOptionResponse::from)
                .toList();

        if (groomerId != null && !identityPort.existsUserById(groomerId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên chăm sóc");
        }

        Map<Long, UserSnapshot> groomersById = activeGroomerUsers.stream()
                .collect(Collectors.toMap(UserSnapshot::id, Function.identity()));
        List<StaffShift> shifts = findActiveGroomerShiftsForDate(date, groomerId, groomersById);
        if (shifts.isEmpty()) {
            return new AvailabilityResponse(date, service.getId(), durationMinutes, List.of(), activeGroomers);
        }

        List<Long> groomerIds = shifts.stream()
                .map(StaffShift::getStaffId)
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
                .collect(Collectors.groupingBy(Booking::getGroomerId));

        Instant minSlotStart = Instant.now(clock).plus(MIN_LEAD_MINUTES, ChronoUnit.MINUTES);
        Map<Instant, List<GroomerOptionResponse>> slotGroomers = new TreeMap<>();

        for (StaffShift shift : shifts) {
            UserSnapshot groomer = groomersById.get(shift.getStaffId());
            if (groomer == null) {
                continue;
            }
            List<Booking> groomerBookings = activeBookingsByGroomer.getOrDefault(groomer.id(), List.of());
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
    public List<UserSnapshot> findAvailableGroomersForWindow(
            ServiceItem service,
            Instant startTime,
            Instant endTime,
            Long requestedGroomerId
    ) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Khoảng thời gian đặt lịch không hợp lệ");
        }
        if (requestedGroomerId != null && !identityPort.existsUserById(requestedGroomerId)) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên chăm sóc");
        }

        Map<Long, UserSnapshot> groomersById = identityPort
                .findUsersByRoleAndStatus(UserRole.GROOMER, UserStatus.ACTIVE)
                .stream()
                .collect(Collectors.toMap(UserSnapshot::id, Function.identity()));

        LocalDate localDate = startTime.atZone(VN_ZONE).toLocalDate();
        List<StaffShift> candidateShifts = findActiveGroomerShiftsForDate(localDate, requestedGroomerId, groomersById)
                .stream()
                .filter(shift -> fitsShiftBoundary(service, localDate, shift, startTime, endTime))
                .toList();
        if (candidateShifts.isEmpty()) {
            return List.of();
        }

        List<Long> candidateIds = candidateShifts.stream()
                .map(StaffShift::getStaffId)
                .distinct()
                .toList();

        Set<Long> busyGroomerIds = bookingRepository
                .findActiveOverlappingForGroomersInWindow(candidateIds, startTime, endTime)
                .stream()
                .map(Booking::getGroomerId)
                .collect(Collectors.toSet());

        return candidateShifts.stream()
                .map(shift -> groomersById.get(shift.getStaffId()))
                .filter(groomer -> groomer != null && !busyGroomerIds.contains(groomer.id()))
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
        UserSnapshot groomer = identityPort.findUserById(groomerId).orElse(null);
        if (groomer == null || groomer.status() != UserStatus.ACTIVE || groomer.role() != UserRole.GROOMER) {
            return false;
        }
        LocalDate localDate = startTime.atZone(VN_ZONE).toLocalDate();
        return findActiveGroomerShiftsForDate(localDate, groomerId, Map.of(groomer.id(), groomer))
                .stream()
                .anyMatch(shift -> fitsShiftBoundary(service, localDate, shift, startTime, endTime));
    }

    private int resolveDurationMinutes(ServiceItem service, Long petId, AuthPrincipal principal) {
        if (petId != null) {
            Long userId = principal != null ? principal.userId() : null;
            PetSnapshot pet = identityPort.requireOwnedActivePet(petId, userId);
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

    private List<StaffShift> findActiveGroomerShiftsForDate(
            LocalDate date,
            Long groomerId,
            Map<Long, UserSnapshot> activeGroomersById
    ) {
        if (activeGroomersById.isEmpty()) {
            return List.of();
        }
        if (groomerId != null && !activeGroomersById.containsKey(groomerId)) {
            return List.of();
        }
        short dayOfWeek = (short) date.getDayOfWeek().getValue();
        List<Long> targetIds = groomerId != null ? List.of(groomerId) : List.copyOf(activeGroomersById.keySet());
        return staffShiftRepository.findByDayOfWeekAndStaffIdInOrderByStaffIdAsc(dayOfWeek, targetIds);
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
