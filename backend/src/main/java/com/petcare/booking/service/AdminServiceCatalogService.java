package com.petcare.booking.service;

import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.dto.AdminPriceRuleRequest;
import com.petcare.booking.dto.AdminServiceRequest;
import com.petcare.booking.dto.GroomerOptionResponse;
import com.petcare.booking.dto.ServiceDetailResponse;
import com.petcare.booking.dto.ServicePriceRuleResponse;
import com.petcare.booking.dto.StaffShiftItemRequest;
import com.petcare.booking.dto.StaffShiftResponse;
import com.petcare.booking.dto.UpdateStaffShiftsRequest;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin operations for managing spa/grooming/hotel services, pricing tiers, and groomer shifts.
 */
@Service
public class AdminServiceCatalogService {

    private static final int MAX_GROOMER_LIST_SIZE = 500;

    private final ServiceItemRepository serviceItemRepository;
    private final ServicePriceRuleRepository servicePriceRuleRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public AdminServiceCatalogService(
            ServiceItemRepository serviceItemRepository,
            ServicePriceRuleRepository servicePriceRuleRepository,
            StaffShiftRepository staffShiftRepository,
            UserRepository userRepository,
            BookingRepository bookingRepository
    ) {
        this.serviceItemRepository = serviceItemRepository;
        this.servicePriceRuleRepository = servicePriceRuleRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Lists all services (active and inactive) with their pricing rules batch-loaded.
     */
    @Transactional(readOnly = true)
    public List<ServiceDetailResponse> listAllServices() {
        List<ServiceItem> services = serviceItemRepository.findAllByOrderByIdAsc();
        if (services.isEmpty()) {
            return List.of();
        }

        List<Long> serviceIds = services.stream().map(ServiceItem::getId).toList();
        Map<Long, List<ServicePriceRule>> rulesByServiceId = servicePriceRuleRepository
                .findByServiceIdInOrderByIdAsc(serviceIds)
                .stream()
                .collect(Collectors.groupingBy(rule -> rule.getService().getId()));

        return services.stream()
                .map(service -> ServiceDetailResponse.from(
                        service,
                        rulesByServiceId.getOrDefault(service.getId(), List.of())
                ))
                .toList();
    }

    /**
     * Creates a new bookable service.
     */
    @Transactional
    public ServiceDetailResponse createService(AdminServiceRequest request) {
        ServiceItem service = new ServiceItem();
        applyServiceFields(service, request);
        ServiceItem saved = serviceItemRepository.save(service);
        return ServiceDetailResponse.from(saved, List.of());
    }

    /**
     * Updates an existing service's metadata or active flag.
     */
    @Transactional
    public ServiceDetailResponse updateService(Long id, AdminServiceRequest request) {
        ServiceItem service = findServiceOrThrow(id);
        applyServiceFields(service, request);
        ServiceItem saved = serviceItemRepository.save(service);
        List<ServicePriceRule> rules = servicePriceRuleRepository
                .findByServiceIdOrderBySpeciesAscMinWeightKgAsc(saved.getId());
        return ServiceDetailResponse.from(saved, rules);
    }

    /**
     * Deletes an unused service and its pricing rules; rejects deletion when historical bookings exist.
     */
    @Transactional
    public void deleteService(Long id) {
        ServiceItem service = findServiceOrThrow(id);
        if (bookingRepository.existsByServiceId(id)) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Dịch vụ đã phát sinh lịch đặt, không thể xóa vĩnh viễn. Vui lòng chuyển trạng thái sang Tạm ẩn."
            );
        }
        serviceItemRepository.delete(service);
    }

    /**
     * Adds a weight/species pricing rule to an existing service.
     */
    @Transactional
    public ServicePriceRuleResponse createPriceRule(AdminPriceRuleRequest request) {
        ServiceItem service = findServiceOrThrow(request.serviceId());
        validateWeightRange(request);

        ServicePriceRule rule = new ServicePriceRule();
        applyPriceRuleFields(rule, service, request);
        ServicePriceRule saved = servicePriceRuleRepository.save(rule);
        return ServicePriceRuleResponse.from(saved);
    }

    /**
     * Updates an existing pricing rule after verifying service existence and weight bounds.
     */
    @Transactional
    public ServicePriceRuleResponse updatePriceRule(Long id, AdminPriceRuleRequest request) {
        ServicePriceRule rule = servicePriceRuleRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy quy tắc giá dịch vụ"));
        ServiceItem service = findServiceOrThrow(request.serviceId());
        validateWeightRange(request);

        applyPriceRuleFields(rule, service, request);
        ServicePriceRule saved = servicePriceRuleRepository.save(rule);
        return ServicePriceRuleResponse.from(saved);
    }

    /**
     * Deletes a pricing rule by ID.
     */
    @Transactional
    public void deletePriceRule(Long id) {
        ServicePriceRule rule = servicePriceRuleRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy quy tắc giá dịch vụ"));
        servicePriceRuleRepository.delete(rule);
    }

    /**
     * Lists all active groomer accounts available for shift scheduling.
     */
    @Transactional(readOnly = true)
    public List<GroomerOptionResponse> listGroomers() {
        return userRepository.findByFilters(
                        UserRole.GROOMER,
                        UserStatus.ACTIVE,
                        PageRequest.of(0, MAX_GROOMER_LIST_SIZE, Sort.by(Sort.Direction.ASC, "id"))
                )
                .getContent()
                .stream()
                .map(GroomerOptionResponse::from)
                .toList();
    }

    /**
     * Returns weekly recurring shifts for a groomer ordered by ISO day of week.
     */
    @Transactional(readOnly = true)
    public List<StaffShiftResponse> getStaffShifts(Long staffId) {
        requireGroomerUser(staffId);
        return staffShiftRepository.findByStaffIdOrderByDayOfWeekAsc(staffId)
                .stream()
                .map(StaffShiftResponse::from)
                .toList();
    }

    /**
     * Replaces a groomer's weekly shift schedule after checking day uniqueness and time ordering.
     */
    @Transactional
    public List<StaffShiftResponse> replaceStaffShifts(Long staffId, UpdateStaffShiftsRequest request) {
        User groomer = requireGroomerUser(staffId);

        Set<Integer> seenDays = new HashSet<>();
        for (StaffShiftItemRequest item : request.shifts()) {
            if (!seenDays.add(item.dayOfWeek())) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Ngày làm việc trong tuần bị trùng lặp");
            }
            if (!item.endTime().isAfter(item.startTime())) {
                throw new AppException(ErrorCode.VALIDATION_ERROR, "Giờ kết thúc ca làm việc phải sau giờ bắt đầu");
            }
        }

        staffShiftRepository.deleteByStaffId(staffId);
        // Flush deletes before re-inserting so the UNIQUE(staff_id, day_of_week) constraint never collides.
        staffShiftRepository.flush();

        List<StaffShift> toSave = new ArrayList<>();
        for (StaffShiftItemRequest item : request.shifts()) {
            StaffShift shift = new StaffShift();
            shift.setStaff(groomer);
            shift.setDayOfWeek(item.dayOfWeek().shortValue());
            shift.setStartTime(item.startTime());
            shift.setEndTime(item.endTime());
            toSave.add(shift);
        }

        return staffShiftRepository.saveAll(toSave).stream()
                .sorted(Comparator.comparing(StaffShift::getDayOfWeek))
                .map(StaffShiftResponse::from)
                .toList();
    }

    private ServiceItem findServiceOrThrow(Long id) {
        return serviceItemRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy dịch vụ"));
    }

    private User requireGroomerUser(Long staffId) {
        User user = userRepository.findById(staffId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên"));
        if (user.getRole() != UserRole.GROOMER) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Nhân viên được chọn phải có vai trò nhân viên chăm sóc (GROOMER)");
        }
        return user;
    }

    private void applyServiceFields(ServiceItem service, AdminServiceRequest request) {
        service.setName(request.name().trim());
        service.setType(request.type());
        service.setDescription(normalizeOptionalText(request.description()));
        service.setActive(Boolean.TRUE.equals(request.active()));
    }

    private void validateWeightRange(AdminPriceRuleRequest request) {
        if (request.maxWeightKg().compareTo(request.minWeightKg()) < 0) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Cân nặng tối đa phải lớn hơn hoặc bằng cân nặng tối thiểu"
            );
        }
    }

    private void applyPriceRuleFields(ServicePriceRule rule, ServiceItem service, AdminPriceRuleRequest request) {
        rule.setService(service);
        rule.setSpecies(request.species());
        rule.setMinWeightKg(request.minWeightKg());
        rule.setMaxWeightKg(request.maxWeightKg());
        rule.setPrice(request.price());
        rule.setDurationMinutes(request.durationMinutes());
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
