package com.petcare.booking.service;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.BookingProgress;
import com.petcare.booking.domain.BookingProgressStep;
import com.petcare.booking.domain.BookingStatus;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.dto.AssignGroomerRequest;
import com.petcare.booking.dto.BookingDetailResponse;
import com.petcare.booking.dto.BookingPaymentSummaryResponse;
import com.petcare.booking.dto.BookingProgressResponse;
import com.petcare.booking.dto.BookingSummaryResponse;
import com.petcare.booking.dto.CreateBookingRequest;
import com.petcare.booking.dto.RescheduleBookingRequest;
import com.petcare.booking.dto.UpdateBookingProgressRequest;
import com.petcare.booking.dto.UpdateBookingStatusRequest;
import com.petcare.booking.repository.BookingProgressRepository;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.security.AuthPrincipal;
import com.petcare.common.validation.InputValidationSupport;
import com.petcare.notification.event.BookingNotificationEvent;
import com.petcare.notification.event.BookingProgressEvent;
import com.petcare.notification.event.StaffScheduleEvent;
import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentStatus;
import com.petcare.payment.domain.PaymentType;
import com.petcare.payment.dto.RefundBankInfoRequest;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.payment.service.PaymentRefundSupport;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.service.PetAccessPolicy;
import com.petcare.user.domain.MembershipSourceType;
import com.petcare.user.domain.MembershipTier;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import com.petcare.user.service.MembershipService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.security.SecureRandom;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Core booking lifecycle service: creation with PostgreSQL GiST exclusion handling,
 * cancellation/refund rules, rescheduling, admin/sales desk ops, groomer execution, and hold expiry.
 */
@Service
public class BookingService {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter CODE_DATE_FORMATTER =
            DateTimeFormatter.BASIC_ISO_DATE.withZone(VN_ZONE);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final double DEPOSIT_RATE = 0.30d;
    private static final long MIN_LEAD_MINUTES = 15L;
    private static final long HOLD_DURATION_MINUTES = 15L;
    private static final long FREE_CANCEL_REFUND_HOURS = 24L;
    private static final int MAX_PAGE_SIZE = 100;
    private static final long GROOMER_LOCK_NAMESPACE = 0x424B470000000000L;

    private static final Set<BookingStatus> CUSTOMER_MUTABLE_STATUSES = EnumSet.of(
            BookingStatus.PENDING_DEPOSIT,
            BookingStatus.CONFIRMED
    );

    private static final Set<BookingStatus> ASSIGNABLE_STATUSES = EnumSet.of(
            BookingStatus.PENDING_DEPOSIT,
            BookingStatus.CONFIRMED,
            BookingStatus.CHECKED_IN
    );

    private final BookingRepository bookingRepository;
    private final ServiceCatalogService serviceCatalogService;
    private final BookingAvailabilityService bookingAvailabilityService;
    private final PetAccessPolicy petAccessPolicy;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final BookingProgressRepository bookingProgressRepository;
    private final TransactionTemplate readOnlyTxTemplate;
    private final TransactionTemplate requiredTxTemplate;
    private final TransactionTemplate requiresNewTxTemplate;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired(required = false)
    private MembershipService membershipService;

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager
    ) {
        this(
                bookingRepository,
                serviceCatalogService,
                bookingAvailabilityService,
                petAccessPolicy,
                paymentRepository,
                userRepository,
                transactionManager,
                Clock.systemUTC(),
                event -> {},
                null
        );
    }

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager,
            Clock clock
    ) {
        this(
                bookingRepository,
                serviceCatalogService,
                bookingAvailabilityService,
                petAccessPolicy,
                paymentRepository,
                userRepository,
                transactionManager,
                clock,
                event -> {},
                null
        );
    }

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager,
            ApplicationEventPublisher eventPublisher
    ) {
        this(
                bookingRepository,
                serviceCatalogService,
                bookingAvailabilityService,
                petAccessPolicy,
                paymentRepository,
                userRepository,
                transactionManager,
                Clock.systemUTC(),
                eventPublisher,
                null
        );
    }

    @Autowired
    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager,
            ApplicationEventPublisher eventPublisher,
            BookingProgressRepository bookingProgressRepository
    ) {
        this(
                bookingRepository,
                serviceCatalogService,
                bookingAvailabilityService,
                petAccessPolicy,
                paymentRepository,
                userRepository,
                transactionManager,
                Clock.systemUTC(),
                eventPublisher,
                bookingProgressRepository
        );
    }

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager,
            Clock clock,
            ApplicationEventPublisher eventPublisher
    ) {
        this(
                bookingRepository,
                serviceCatalogService,
                bookingAvailabilityService,
                petAccessPolicy,
                paymentRepository,
                userRepository,
                transactionManager,
                clock,
                eventPublisher,
                null
        );
    }

    public BookingService(
            BookingRepository bookingRepository,
            ServiceCatalogService serviceCatalogService,
            BookingAvailabilityService bookingAvailabilityService,
            PetAccessPolicy petAccessPolicy,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager,
            Clock clock,
            ApplicationEventPublisher eventPublisher,
            BookingProgressRepository bookingProgressRepository
    ) {
        this.bookingRepository = bookingRepository;
        this.serviceCatalogService = serviceCatalogService;
        this.bookingAvailabilityService = bookingAvailabilityService;
        this.petAccessPolicy = petAccessPolicy;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.bookingProgressRepository = bookingProgressRepository;
        this.readOnlyTxTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTxTemplate.setReadOnly(true);
        this.readOnlyTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.requiredTxTemplate = new TransactionTemplate(transactionManager);
        this.requiredTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Creates a new PENDING_DEPOSIT booking, assigning either the requested groomer or the first collision-free candidate.
     */
    public BookingDetailResponse createBooking(CreateBookingRequest request, AuthPrincipal principal) {
        requirePrincipal(principal);
        Instant now = Instant.now(clock);
        if (request.startTime().isBefore(now.plus(MIN_LEAD_MINUTES, ChronoUnit.MINUTES))) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian bắt đầu lịch hẹn phải cách hiện tại ít nhất 15 phút"
            );
        }

        String note = InputValidationSupport.normalizeOptionalText(request.note());
        PreparedBookingCreation prepared = readOnlyTxTemplate.execute(status -> {
            User customer = userRepository.findById(principal.userId())
                    .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));
            Pet pet = petAccessPolicy.requireOwnedPet(request.petId(), principal);
            ServiceItem service = serviceCatalogService.requireActiveService(request.serviceId());
            ServicePriceRule rule = serviceCatalogService.resolveMatchingRule(service, pet);

            Instant endTime = request.startTime().plus(rule.getDurationMinutes(), ChronoUnit.MINUTES);
            long originalAmount = rule.getPrice();
            MembershipTier memberTier = customer.getMembershipTier();
            long memberDiscount = MembershipTier.computeDiscountAmount(memberTier, originalAmount);
            long totalAmount = Math.max(0L, originalAmount - memberDiscount);
            long depositAmount = Math.round(totalAmount * DEPOSIT_RATE);
            Instant holdExpiresAt = now.plus(HOLD_DURATION_MINUTES, ChronoUnit.MINUTES);

            if (request.groomerId() != null) {
                User explicitGroomer = requireValidExplicitGroomer(
                        request.groomerId(),
                        service,
                        request.startTime(),
                        endTime
                );
                return new PreparedBookingCreation(
                        customer,
                        pet,
                        service,
                        endTime,
                        originalAmount,
                        memberDiscount,
                        memberTier,
                        totalAmount,
                        depositAmount,
                        holdExpiresAt,
                        explicitGroomer,
                        List.of()
                );
            }

            List<User> candidates = bookingAvailabilityService.findAvailableGroomersForWindow(
                    service,
                    request.startTime(),
                    endTime,
                    null
            );
            return new PreparedBookingCreation(
                    customer,
                    pet,
                    service,
                    endTime,
                    originalAmount,
                    memberDiscount,
                    memberTier,
                    totalAmount,
                    depositAmount,
                    holdExpiresAt,
                    null,
                    candidates
            );
        });

        if (prepared.explicitGroomer() != null) {
            try {
                return requiredTxTemplate.execute(status -> persistNewBooking(
                        prepared.customer(),
                        prepared.pet(),
                        prepared.service(),
                        prepared.explicitGroomer(),
                        request.startTime(),
                        prepared.endTime(),
                        prepared.originalAmount(),
                        prepared.memberDiscount(),
                        prepared.memberTier(),
                        prepared.totalAmount(),
                        prepared.depositAmount(),
                        prepared.holdExpiresAt(),
                        note
                ));
            } catch (DataAccessException ex) {
                if (isSlotExclusionViolation(ex)) {
                    throw new AppException(ErrorCode.SLOT_TAKEN, "Khung giờ đã chọn không còn trống");
                }
                throw ex;
            }
        }

        if (prepared.candidates().isEmpty()) {
            throw new AppException(ErrorCode.SLOT_TAKEN, "Không có nhân viên chăm sóc trống lịch vào khung giờ đã chọn");
        }

        TransactionTemplate attemptTemplate = TransactionSynchronizationManager.isActualTransactionActive()
                ? requiredTxTemplate
                : requiresNewTxTemplate;

        for (User candidate : prepared.candidates()) {
            try {
                return attemptTemplate.execute(status -> persistNewBooking(
                        prepared.customer(),
                        prepared.pet(),
                        prepared.service(),
                        candidate,
                        request.startTime(),
                        prepared.endTime(),
                        prepared.originalAmount(),
                        prepared.memberDiscount(),
                        prepared.memberTier(),
                        prepared.totalAmount(),
                        prepared.depositAmount(),
                        prepared.holdExpiresAt(),
                        note
                ));
            } catch (DataAccessException ex) {
                if (!isSlotExclusionViolation(ex) || attemptTemplate == requiredTxTemplate) {
                    if (isSlotExclusionViolation(ex)) {
                        throw new AppException(ErrorCode.SLOT_TAKEN, "Không có nhân viên chăm sóc trống lịch vào khung giờ đã chọn");
                    }
                    throw ex;
                }
                // Inner REQUIRES_NEW transaction rolled back cleanly; try next candidate groomer.
            }
        }

        throw new AppException(ErrorCode.SLOT_TAKEN, "Không có nhân viên chăm sóc trống lịch vào khung giờ đã chọn");
    }

    /**
     * Lists paginated bookings owned by the authenticated customer, optionally filtered by status.
     */
    @Transactional(readOnly = true)
    public Page<BookingSummaryResponse> listCustomerBookings(
            AuthPrincipal principal,
            BookingStatus status,
            int page,
            int size
    ) {
        requirePrincipal(principal);
        Pageable pageable = buildPageable(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startTime").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Specification<Booking> spec = (root, cq, cb) -> {
            fetchAssociationsIfDataQuery(root, cq);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("customer").get("id"), principal.userId()));
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return toSummaryPage(bookingRepository.findAll(spec, pageable));
    }

    /**
     * Retrieves details for a single booking owned by the authenticated customer.
     */
    @Transactional(readOnly = true)
    public BookingDetailResponse getCustomerBooking(String code, AuthPrincipal principal) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeAndCustomerId(normalizeCode(code), principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        return buildBookingDetailResponse(booking);
    }

    /**
     * Cancels a customer's PENDING_DEPOSIT or CONFIRMED booking, applying the 24-hour deposit refund policy.
     */
    @Transactional
    public BookingDetailResponse cancelCustomerBooking(String code, AuthPrincipal principal) {
        return cancelCustomerBooking(code, principal, null);
    }

    /**
     * Cancels a customer's PENDING_DEPOSIT or CONFIRMED booking, applying the 24-hour deposit refund policy
     * and optionally recording customer refund bank details when a deposit becomes REFUND_PENDING.
     */
    @Transactional
    public BookingDetailResponse cancelCustomerBooking(
            String code,
            AuthPrincipal principal,
            RefundBankInfoRequest refundBankInfo
    ) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeAndCustomerIdForUpdate(normalizeCode(code), principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        if (!CUSTOMER_MUTABLE_STATUSES.contains(booking.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể hủy lịch hẹn ở trạng thái: " + booking.getStatus()
            );
        }

        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId());
        Instant now = Instant.now(clock);
        long refundedAmount = 0L;

        if (booking.getStatus() == BookingStatus.PENDING_DEPOSIT) {
            markPendingDepositsFailed(payments);
        } else if (booking.getStatus() == BookingStatus.CONFIRMED
                && booking.getStartTime().isAfter(now.plus(FREE_CANCEL_REFUND_HOURS, ChronoUnit.HOURS))) {
            refundedAmount = markSuccessfulDepositsRefundPending(payments, refundBankInfo, now);
        }

        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookingRepository.saveAndFlush(booking);
        publishBookingNotification(
                saved,
                "Lịch hẹn đã được hủy",
                "Lịch hẹn " + saved.getCode() + " đã được hủy theo yêu cầu của bạn."
        );
        if (refundedAmount > 0L) {
            eventPublisher.publishEvent(
                    PaymentRefundSupport.buildBookingRefundAlert(saved, refundedAmount, refundBankInfo != null)
            );
        }
        publishStaffScheduleEvent(saved, "CANCELLED");
        return buildBookingDetailResponse(saved, payments);
    }

    /**
     * Reschedules a customer's PENDING_DEPOSIT or CONFIRMED booking, keeping duration and enforcing shift + GiST checks.
     */
    @Transactional
    public BookingDetailResponse rescheduleCustomerBooking(
            String code,
            RescheduleBookingRequest request,
            AuthPrincipal principal
    ) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeAndCustomerIdForUpdate(normalizeCode(code), principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        if (!CUSTOMER_MUTABLE_STATUSES.contains(booking.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể đổi lịch hẹn ở trạng thái: " + booking.getStatus()
            );
        }

        Instant now = Instant.now(clock);
        if (request.startTime().isBefore(now.plus(MIN_LEAD_MINUTES, ChronoUnit.MINUTES))) {
            throw new AppException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian bắt đầu lịch hẹn phải cách hiện tại ít nhất 15 phút"
            );
        }

        Duration serviceDuration = Duration.between(booking.getStartTime(), booking.getEndTime());
        Instant newEndTime = request.startTime().plus(serviceDuration);

        Long targetGroomerId = request.groomerId() != null
                ? request.groomerId()
                : booking.getGroomer().getId();
        User targetGroomer = requireValidExplicitGroomer(
                targetGroomerId,
                booking.getService(),
                request.startTime(),
                newEndTime
        );

        acquireGroomerBookingLock(targetGroomer.getId());
        booking.setGroomer(targetGroomer);
        booking.setStartTime(request.startTime());
        booking.setEndTime(newEndTime);

        try {
            Booking saved = bookingRepository.saveAndFlush(booking);
            publishBookingNotification(
                    saved,
                    "Đổi lịch hẹn thành công",
                    "Lịch hẹn " + saved.getCode() + " đã được cập nhật thời gian mới."
            );
            publishStaffScheduleEvent(saved, "RESCHEDULED");
            return buildBookingDetailResponse(saved);
        } catch (DataAccessException | PersistenceException ex) {
            if (isSlotExclusionViolation(ex)) {
                throw new AppException(ErrorCode.SLOT_TAKEN, "Khung giờ đã chọn không còn trống");
            }
            throw ex;
        }
    }

    /**
     * Lists paginated bookings for admin and sales desks with optional status, groomer, date, and text filters.
     */
    @Transactional(readOnly = true)
    public Page<BookingSummaryResponse> listAdminBookings(
            BookingStatus status,
            Long groomerId,
            LocalDate date,
            String query,
            int page,
            int size
    ) {
        Pageable pageable = buildPageable(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startTime").and(Sort.by(Sort.Direction.DESC, "id"))
        );
        String normalizedQuery = InputValidationSupport.normalizeOptionalText(query);

        Specification<Booking> spec = (root, cq, cb) -> {
            fetchAssociationsIfDataQuery(root, cq);
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (groomerId != null) {
                predicates.add(cb.equal(root.get("groomer").get("id"), groomerId));
            }
            if (date != null) {
                Instant dayStart = date.atStartOfDay(VN_ZONE).toInstant();
                Instant dayEnd = date.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), dayStart));
                predicates.add(cb.lessThan(root.get("startTime"), dayEnd));
            }
            if (normalizedQuery != null) {
                String pattern = "%" + escapeLike(normalizedQuery.toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), pattern, '!'),
                        cb.like(cb.lower(root.get("customer").get("fullName")), pattern, '!'),
                        cb.like(cb.lower(root.get("customer").get("email")), pattern, '!'),
                        cb.like(cb.lower(root.get("pet").get("name")), pattern, '!')
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return toSummaryPage(bookingRepository.findAll(spec, pageable));
    }

    /**
     * Retrieves full details of any booking for admin or sales staff.
     */
    @Transactional(readOnly = true)
    public BookingDetailResponse getAdminBooking(String code) {
        Booking booking = bookingRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        return buildBookingDetailResponse(booking);
    }

    /**
     * Reassigns a booking to an active groomer, translating any GiST overlap violation into 409 SLOT_TAKEN.
     */
    @Transactional
    public BookingDetailResponse assignGroomer(String code, AssignGroomerRequest request) {
        Booking booking = bookingRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        if (!ASSIGNABLE_STATUSES.contains(booking.getStatus())) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể phân công nhân viên cho lịch hẹn ở trạng thái: " + booking.getStatus()
            );
        }

        User groomer = userRepository.findById(request.groomerId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên chăm sóc"));
        if (groomer.getRole() != UserRole.GROOMER) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Người dùng được chọn không phải là nhân viên chăm sóc");
        }
        if (groomer.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.SLOT_TAKEN, "Nhân viên chăm sóc được chọn hiện không hoạt động");
        }

        acquireGroomerBookingLock(groomer.getId());
        booking.setGroomer(groomer);
        try {
            Booking saved = bookingRepository.saveAndFlush(booking);
            publishBookingNotification(
                    saved,
                    "Cập nhật nhân viên chăm sóc",
                    "Lịch hẹn " + saved.getCode() + " đã được phân công cho nhân viên " + groomer.getFullName() + "."
            );
            publishStaffScheduleEvent(saved, "GROOMER_ASSIGNED");
            return buildBookingDetailResponse(saved);
        } catch (DataAccessException | PersistenceException ex) {
            if (isSlotExclusionViolation(ex)) {
                throw new AppException(ErrorCode.SLOT_TAKEN, "Nhân viên chăm sóc được chọn đã có lịch hẹn trùng khung giờ");
            }
            throw ex;
        }
    }

    /**
     * Transitions a CONFIRMED booking to CHECKED_IN or NO_SHOW (retaining deposit on NO_SHOW).
     */
    @Transactional
    public BookingDetailResponse updateAdminBookingStatus(String code, UpdateBookingStatusRequest request) {
        return updateAdminBookingStatus(code, request, null);
    }

    /**
     * Transitions a CONFIRMED booking to CHECKED_IN or NO_SHOW, recording initial CHECKED_IN progress with actor attribution.
     */
    @Transactional
    public BookingDetailResponse updateAdminBookingStatus(
            String code,
            UpdateBookingStatusRequest request,
            AuthPrincipal principal
    ) {
        Booking booking = bookingRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        BookingStatus target = request.status();
        if (booking.getStatus() != BookingStatus.CONFIRMED
                || (target != BookingStatus.CHECKED_IN && target != BookingStatus.NO_SHOW)) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Không thể chuyển trạng thái lịch hẹn từ " + booking.getStatus() + " sang " + target
            );
        }

        booking.setStatus(target);
        Booking saved = bookingRepository.saveAndFlush(booking);
        if (target == BookingStatus.CHECKED_IN) {
            User actor = resolveOptionalActor(principal);
            if (bookingProgressRepository != null) {
                BookingProgress progress = new BookingProgress();
                progress.setBooking(saved);
                progress.setStep(BookingProgressStep.CHECKED_IN);
                progress.setUpdatedBy(actor);
                BookingProgress savedProgress = bookingProgressRepository.saveAndFlush(progress);
                publishBookingProgressEvent(saved, savedProgress, actor);
            }
            publishBookingNotification(
                    saved,
                    "Đã check-in lịch hẹn",
                    "Bé đã check-in cho lịch hẹn " + saved.getCode() + " và sẵn sàng làm đẹp tại Mochi Pet."
            );
            publishStaffScheduleEvent(saved, "CHECKED_IN");
        } else {
            publishBookingNotification(
                    saved,
                    "Lịch hẹn đánh dấu vắng mặt",
                    "Lịch hẹn " + saved.getCode() + " đã được đánh dấu không đến (NO_SHOW)."
            );
            publishStaffScheduleEvent(saved, "NO_SHOW");
        }
        return buildBookingDetailResponse(saved);
    }

    /**
     * Lists today's bookings in Asia/Ho_Chi_Minh time for the groomer (own) or admin (all or filtered).
     */
    @Transactional(readOnly = true)
    public List<BookingSummaryResponse> listStaffTodayBookings(Long groomerIdFilter, AuthPrincipal principal) {
        requirePrincipal(principal);
        LocalDate todayVn = LocalDate.now(clock.withZone(VN_ZONE));
        Instant dayStart = todayVn.atStartOfDay(VN_ZONE).toInstant();
        Instant dayEnd = todayVn.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
        Long effectiveGroomerId = principal.role() == UserRole.GROOMER ? principal.userId() : groomerIdFilter;

        Specification<Booking> spec = (root, cq, cb) -> {
            fetchAssociationsIfDataQuery(root, cq);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), dayStart));
            predicates.add(cb.lessThan(root.get("startTime"), dayEnd));
            if (effectiveGroomerId != null) {
                predicates.add(cb.equal(root.get("groomer").get("id"), effectiveGroomerId));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        List<Booking> bookings = bookingRepository.findAll(
                spec,
                Sort.by(Sort.Direction.ASC, "startTime").and(Sort.by(Sort.Direction.ASC, "id"))
        );
        return toSummaryList(bookings);
    }

    /**
     * Lists paginated staff bookings filtered by role (GROOMER restricted to self), status, and optional VN date.
     */
    @Transactional(readOnly = true)
    public Page<BookingSummaryResponse> listStaffBookings(
            BookingStatus status,
            LocalDate date,
            Long groomerIdFilter,
            int page,
            int size,
            AuthPrincipal principal
    ) {
        requirePrincipal(principal);
        Long effectiveGroomerId = principal.role() == UserRole.GROOMER ? principal.userId() : groomerIdFilter;
        Pageable pageable = buildPageable(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "startTime").and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Specification<Booking> spec = (root, cq, cb) -> {
            fetchAssociationsIfDataQuery(root, cq);
            List<Predicate> predicates = new ArrayList<>();
            if (effectiveGroomerId != null) {
                predicates.add(cb.equal(root.get("groomer").get("id"), effectiveGroomerId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (date != null) {
                Instant dayStart = date.atStartOfDay(VN_ZONE).toInstant();
                Instant dayEnd = date.plusDays(1).atStartOfDay(VN_ZONE).toInstant();
                predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), dayStart));
                predicates.add(cb.lessThan(root.get("startTime"), dayEnd));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return toSummaryPage(bookingRepository.findAll(spec, pageable));
    }

    /**
     * Starts a CHECKED_IN booking, enforcing groomer assignment ownership when called by GROOMER.
     */
    @Transactional
    public BookingDetailResponse startStaffBooking(String code, AuthPrincipal principal) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        enforceStaffBookingAccess(booking, principal);
        if (booking.getStatus() != BookingStatus.CHECKED_IN) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể bắt đầu thực hiện lịch hẹn từ trạng thái CHECKED_IN, trạng thái hiện tại: " + booking.getStatus()
            );
        }

        booking.setStatus(BookingStatus.IN_PROGRESS);
        Booking saved = bookingRepository.saveAndFlush(booking);
        publishBookingNotification(
                saved,
                "Bắt đầu chăm sóc thú cưng",
                "Nhân viên đã bắt đầu thực hiện dịch vụ cho lịch hẹn " + saved.getCode() + "."
        );
        publishStaffScheduleEvent(saved, "STARTED");
        return buildBookingDetailResponse(saved);
    }

    /**
     * Completes an IN_PROGRESS booking only if 100% of totalAmount has been collected as SUCCESS payments.
     */
    @Transactional
    public BookingDetailResponse completeStaffBooking(String code, AuthPrincipal principal) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        enforceStaffBookingAccess(booking, principal);
        if (booking.getStatus() != BookingStatus.IN_PROGRESS) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể hoàn thành lịch hẹn từ trạng thái IN_PROGRESS, trạng thái hiện tại: " + booking.getStatus()
            );
        }

        long paidAmount = paymentRepository.sumSuccessfulAmountByBookingId(booking.getId());
        if (paidAmount < booking.getTotalAmount()) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Chỉ có thể hoàn thành lịch hẹn khi đã thanh toán đủ 100% tổng chi phí"
            );
        }

        booking.setStatus(BookingStatus.COMPLETED);
        Booking saved = bookingRepository.saveAndFlush(booking);
        if (membershipService != null && saved.getTotalAmount() != null && saved.getTotalAmount() > 0) {
            membershipService.recordSpend(
                    saved.getCustomer().getId(),
                    MembershipSourceType.SPA_BOOKING,
                    saved.getId(),
                    saved.getCode(),
                    saved.getTotalAmount()
            );
        }
        publishBookingNotification(
                saved,
                "Hoàn thành dịch vụ spa",
                "Lịch hẹn " + saved.getCode() + " đã hoàn thành! Bé đã sẵn sàng để bạn đón về."
        );
        publishStaffScheduleEvent(saved, "COMPLETED");
        return buildBookingDetailResponse(saved);
    }

    /**
     * Records a spa/grooming progress step, emitting transactional progress and schedule events for AFTER_COMMIT broadcast.
     */
    @Transactional
    public BookingProgressResponse addStaffBookingProgress(
            String code,
            UpdateBookingProgressRequest request,
            AuthPrincipal principal
    ) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeForUpdate(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));

        enforceStaffBookingAccess(booking, principal);
        validateProgressStepAllowed(booking.getStatus(), request.step());

        String note = InputValidationSupport.normalizeOptionalText(request.note());
        String mediaUrl = InputValidationSupport.normalizeOptionalText(request.mediaUrl());
        if (!UpdateBookingProgressRequest.isValidMediaUrl(mediaUrl)) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Đường dẫn hình ảnh/video phải bắt đầu bằng http://, https:// hoặc /");
        }

        User actor = userRepository.findById(principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục"));

        BookingProgress progress = new BookingProgress();
        progress.setBooking(booking);
        progress.setStep(request.step());
        progress.setNote(note);
        progress.setMediaUrl(mediaUrl);
        progress.setUpdatedBy(actor);

        BookingProgress saved = bookingProgressRepository.saveAndFlush(progress);
        publishBookingProgressEvent(booking, saved, actor);
        publishStaffScheduleEvent(booking, "PROGRESS_UPDATED");
        return BookingProgressResponse.from(saved);
    }

    /**
     * Lists chronological spa/grooming progress entries for a customer-owned booking.
     */
    @Transactional(readOnly = true)
    public List<BookingProgressResponse> getCustomerBookingProgress(String code, AuthPrincipal principal) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCodeAndCustomerId(normalizeCode(code), principal.userId())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        return loadProgressResponses(booking.getId());
    }

    /**
     * Lists chronological spa/grooming progress entries of any booking for admin and sales desks.
     */
    @Transactional(readOnly = true)
    public List<BookingProgressResponse> getAdminBookingProgress(String code) {
        Booking booking = bookingRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        return loadProgressResponses(booking.getId());
    }

    /**
     * Lists chronological spa/grooming progress entries for an assigned groomer or admin.
     */
    @Transactional(readOnly = true)
    public List<BookingProgressResponse> getStaffBookingProgress(String code, AuthPrincipal principal) {
        requirePrincipal(principal);
        Booking booking = bookingRepository.findByCode(normalizeCode(code))
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn"));
        enforceStaffBookingAccess(booking, principal);
        return loadProgressResponses(booking.getId());
    }

    /**
     * Expires PENDING_DEPOSIT bookings whose holdExpiresAt is before {@code now}, freeing groomer slots.
     */
    @Transactional
    public int expireOverduePendingDeposits(Instant now) {
        List<Booking> overdueCandidates = bookingRepository
                .findByStatusAndHoldExpiresAtBeforeOrderByIdAsc(BookingStatus.PENDING_DEPOSIT, now);
        int expiredCount = 0;

        for (Booking candidate : overdueCandidates) {
            Booking locked = bookingRepository.findByIdForUpdate(candidate.getId()).orElse(null);
            if (locked == null
                    || locked.getStatus() != BookingStatus.PENDING_DEPOSIT
                    || !locked.getHoldExpiresAt().isBefore(now)) {
                continue;
            }

            List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(locked.getId());
            markPendingDepositsFailed(payments);
            locked.setStatus(BookingStatus.EXPIRED);
            Booking saved = bookingRepository.saveAndFlush(locked);
            publishBookingNotification(
                    saved,
                    "Lịch hẹn hết hạn giữ chỗ",
                    "Lịch hẹn " + saved.getCode() + " đã hết hạn do quá thời gian thanh toán tiền cọc."
            );
            publishStaffScheduleEvent(saved, "EXPIRED");
            expiredCount++;
        }

        return expiredCount;
    }

    private BookingDetailResponse persistNewBooking(
            User customer,
            Pet pet,
            ServiceItem service,
            User groomer,
            Instant startTime,
            Instant endTime,
            long originalAmount,
            long memberDiscount,
            MembershipTier memberTier,
            long totalAmount,
            long depositAmount,
            Instant holdExpiresAt,
            String note
    ) {
        acquireGroomerBookingLock(groomer.getId());

        Booking booking = new Booking();
        booking.setCode(generateBookingCode());
        booking.setCustomer(userRepository.getReferenceById(customer.getId()));
        booking.setPet(pet);
        booking.setService(service);
        booking.setGroomer(userRepository.getReferenceById(groomer.getId()));
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setStatus(BookingStatus.PENDING_DEPOSIT);
        booking.setOriginalAmount(originalAmount);
        booking.setMemberDiscount(memberDiscount);
        booking.setMemberTier(memberTier);
        booking.setTotalAmount(totalAmount);
        booking.setDepositAmount(depositAmount);
        booking.setHoldExpiresAt(holdExpiresAt);
        booking.setNote(note);

        Booking saved = bookingRepository.saveAndFlush(booking);
        publishBookingNotification(
                customer.getId(),
                saved.getCode(),
                "Đặt lịch spa thành công",
                "Lịch hẹn " + saved.getCode() + " cho bé " + pet.getName() + " đang chờ thanh toán cọc trong 15 phút."
        );
        publishStaffScheduleEvent(saved.getCode(), groomer.getId(), saved.getStatus(), "CREATED");
        return new BookingDetailResponse(
                saved.getId(),
                saved.getCode(),
                saved.getStatus(),
                customer.getId(),
                customer.getFullName(),
                service.getId(),
                service.getName(),
                service.getType(),
                pet.getId(),
                pet.getName(),
                groomer.getId(),
                groomer.getFullName(),
                saved.getStartTime(),
                saved.getEndTime(),
                saved.getOriginalAmount(),
                saved.getMemberDiscount(),
                saved.getMemberTier(),
                saved.getTotalAmount(),
                saved.getDepositAmount(),
                0L,
                saved.getTotalAmount(),
                saved.getHoldExpiresAt(),
                saved.getNote(),
                true,
                true,
                List.of(),
                List.of(),
                saved.getCreatedAt(),
                saved.getUpdatedAt()
        );
    }

    private User requireValidExplicitGroomer(
            Long groomerId,
            ServiceItem service,
            Instant startTime,
            Instant endTime
    ) {
        User groomer = userRepository.findById(groomerId)
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy nhân viên chăm sóc"));
        if (groomer.getRole() != UserRole.GROOMER) {
            throw new AppException(ErrorCode.VALIDATION_ERROR, "Nhân viên được chọn không phải là nhân viên chăm sóc");
        }
        if (groomer.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(ErrorCode.SLOT_TAKEN, "Nhân viên chăm sóc được chọn hiện không hoạt động");
        }
        if (!bookingAvailabilityService.isGroomerOnShiftForWindow(service, startTime, endTime, groomerId)) {
            throw new AppException(ErrorCode.SLOT_TAKEN, "Nhân viên chăm sóc được chọn không có ca làm việc trong khung giờ yêu cầu");
        }
        return groomer;
    }

    private void enforceStaffBookingAccess(Booking booking, AuthPrincipal principal) {
        if (principal.role() == UserRole.GROOMER
                && !booking.getGroomer().getId().equals(principal.userId())) {
            throw new AppException(ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập");
        }
    }

    private void markPendingDepositsFailed(List<Payment> payments) {
        List<Payment> modified = new ArrayList<>();
        for (Payment payment : payments) {
            if (payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT
                    && payment.getStatus() == PaymentStatus.PENDING) {
                payment.setStatus(PaymentStatus.FAILED);
                modified.add(payment);
            }
        }
        if (!modified.isEmpty()) {
            paymentRepository.saveAllAndFlush(modified);
        }
    }

    private long markSuccessfulDepositsRefundPending(
            List<Payment> payments,
            RefundBankInfoRequest refundBankInfo,
            Instant submittedAt
    ) {
        List<Payment> modified = new ArrayList<>();
        long totalRefundAmount = 0L;
        for (Payment payment : payments) {
            if ((payment.getPaymentType() == PaymentType.BOOKING_DEPOSIT
                    || payment.getPaymentType() == PaymentType.BOOKING_BALANCE)
                    && payment.getStatus() == PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.REFUND_PENDING);
                PaymentRefundSupport.applyRefundBankInfo(payment, refundBankInfo, submittedAt);
                modified.add(payment);
                totalRefundAmount += payment.getAmount();
            }
        }
        if (!modified.isEmpty()) {
            paymentRepository.saveAllAndFlush(modified);
        }
        return totalRefundAmount;
    }

    private Page<BookingSummaryResponse> toSummaryPage(Page<Booking> bookingPage) {
        if (bookingPage.isEmpty()) {
            return bookingPage.map(booking -> BookingSummaryResponse.from(booking, 0L, false));
        }
        BookingPaymentBatchSummary paymentSummary = computePaymentBatchSummary(bookingPage.getContent());
        return bookingPage.map(booking -> BookingSummaryResponse.from(
                booking,
                paymentSummary.paidByBookingId().getOrDefault(booking.getId(), 0L),
                paymentSummary.refundPendingBookingIds().contains(booking.getId())
        ));
    }

    private List<BookingSummaryResponse> toSummaryList(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        BookingPaymentBatchSummary paymentSummary = computePaymentBatchSummary(bookings);
        return bookings.stream()
                .map(booking -> BookingSummaryResponse.from(
                        booking,
                        paymentSummary.paidByBookingId().getOrDefault(booking.getId(), 0L),
                        paymentSummary.refundPendingBookingIds().contains(booking.getId())
                ))
                .toList();
    }

    private BookingPaymentBatchSummary computePaymentBatchSummary(List<Booking> bookings) {
        List<Long> bookingIds = bookings.stream().map(Booking::getId).toList();
        Map<Long, Long> paidByBookingId = new HashMap<>();
        Set<Long> refundPendingBookingIds = new java.util.HashSet<>();
        for (Payment payment : paymentRepository.findByBookingIdInOrderByCreatedAtDesc(bookingIds)) {
            if (payment.getBooking() == null) {
                continue;
            }
            Long bookingId = payment.getBooking().getId();
            if (payment.getStatus() == PaymentStatus.SUCCESS) {
                paidByBookingId.merge(bookingId, payment.getAmount(), Long::sum);
            } else if (payment.getStatus() == PaymentStatus.REFUND_PENDING) {
                refundPendingBookingIds.add(bookingId);
            }
        }
        return new BookingPaymentBatchSummary(paidByBookingId, refundPendingBookingIds);
    }

    private record BookingPaymentBatchSummary(
            Map<Long, Long> paidByBookingId,
            Set<Long> refundPendingBookingIds
    ) {
    }

    private BookingDetailResponse buildBookingDetailResponse(Booking booking) {
        List<Payment> payments = paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId());
        return buildBookingDetailResponse(booking, payments);
    }

    private BookingDetailResponse buildBookingDetailResponse(Booking booking, List<Payment> payments) {
        long paidAmount = payments.stream()
                .filter(payment -> payment.getStatus() == PaymentStatus.SUCCESS)
                .mapToLong(Payment::getAmount)
                .sum();
        boolean mutableByCustomer = CUSTOMER_MUTABLE_STATUSES.contains(booking.getStatus());
        List<BookingPaymentSummaryResponse> paymentSummaries = payments.stream()
                .map(BookingPaymentSummaryResponse::from)
                .toList();
        List<BookingProgressResponse> progressSteps = loadProgressResponses(booking.getId());
        return BookingDetailResponse.from(
                booking,
                paidAmount,
                mutableByCustomer,
                mutableByCustomer,
                paymentSummaries,
                progressSteps
        );
    }

    private void fetchAssociationsIfDataQuery(
            jakarta.persistence.criteria.Root<Booking> root,
            jakarta.persistence.criteria.CriteriaQuery<?> cq
    ) {
        if (cq != null && cq.getResultType() != Long.class && cq.getResultType() != long.class) {
            root.fetch("service", JoinType.INNER);
            root.fetch("pet", JoinType.INNER);
            root.fetch("groomer", JoinType.INNER);
        }
    }

    private boolean isSlotExclusionViolation(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof SQLException sqlEx && "23P01".equals(sqlEx.getSQLState())) {
                return true;
            }
            if (current instanceof ConstraintViolationException cve
                    && cve.getConstraintName() != null
                    && cve.getConstraintName().toLowerCase(Locale.ROOT).contains("no_overlap_per_groomer")) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase(Locale.ROOT).contains("no_overlap_per_groomer")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private String generateBookingCode() {
        String datePart = CODE_DATE_FORMATTER.format(Instant.now(clock));
        String hex8 = String.format("%08X", SECURE_RANDOM.nextInt());
        return "BKG-" + datePart + "-" + hex8;
    }

    private static void requirePrincipal(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng đăng nhập để tiếp tục");
        }
    }

    private static String normalizeCode(String code) {
        String normalized = InputValidationSupport.normalizeOptionalText(code);
        if (normalized == null) {
            throw new AppException(ErrorCode.NOT_FOUND, "Không tìm thấy lịch hẹn");
        }
        return normalized;
    }

    private static Pageable buildPageable(int page, int size, Sort sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        return PageRequest.of(safePage, safeSize, sort);
    }

    private void acquireGroomerBookingLock(Long groomerId) {
        if (entityManager != null && groomerId != null) {
            // Serialize concurrent GiST exclusion-constraint writes per groomer to prevent PostgreSQL 40P01 ShareLock deadlocks.
            entityManager.createNativeQuery("SELECT pg_advisory_xact_lock(:lockKey)")
                    .setParameter("lockKey", GROOMER_LOCK_NAMESPACE ^ groomerId)
                    .setFlushMode(FlushModeType.COMMIT)
                    .getSingleResult();
        }
    }

    private static String escapeLike(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }

    private void publishBookingNotification(Booking booking, String title, String content) {
        publishBookingNotification(booking.getCustomer().getId(), booking.getCode(), title, content);
    }

    private void publishBookingNotification(Long customerId, String bookingCode, String title, String content) {
        eventPublisher.publishEvent(new BookingNotificationEvent(
                customerId,
                title,
                content,
                "/bookings/" + bookingCode
        ));
    }

    private void publishStaffScheduleEvent(Booking booking, String action) {
        Long groomerId = booking.getGroomer() != null ? booking.getGroomer().getId() : null;
        publishStaffScheduleEvent(booking.getCode(), groomerId, booking.getStatus(), action);
    }

    private void publishStaffScheduleEvent(String bookingCode, Long groomerId, BookingStatus status, String action) {
        eventPublisher.publishEvent(new StaffScheduleEvent(
                bookingCode,
                groomerId,
                status,
                action,
                Instant.now(clock)
        ));
    }

    private void publishBookingProgressEvent(Booking booking, BookingProgress progress, User actor) {
        eventPublisher.publishEvent(new BookingProgressEvent(
                booking.getCustomer().getId(),
                booking.getCode(),
                progress.getId(),
                progress.getStep(),
                progress.getNote(),
                progress.getMediaUrl(),
                actor != null ? actor.getId() : null,
                actor != null ? actor.getFullName() : null,
                progress.getCreatedAt()
        ));
    }

    private User resolveOptionalActor(AuthPrincipal principal) {
        if (principal == null || principal.userId() == null) {
            return null;
        }
        return userRepository.findById(principal.userId()).orElse(null);
    }

    private List<BookingProgressResponse> loadProgressResponses(Long bookingId) {
        if (bookingProgressRepository == null || bookingId == null) {
            return List.of();
        }
        return bookingProgressRepository.findByBookingIdOrderByCreatedAtAscIdAsc(bookingId).stream()
                .map(BookingProgressResponse::from)
                .toList();
    }

    private static void validateProgressStepAllowed(BookingStatus status, BookingProgressStep step) {
        if (step == BookingProgressStep.CHECKED_IN) {
            if (status != BookingStatus.CHECKED_IN && status != BookingStatus.IN_PROGRESS) {
                throw new AppException(
                        ErrorCode.CONFLICT,
                        "Bước tiến trình CHECKED_IN yêu cầu lịch hẹn ở trạng thái CHECKED_IN hoặc IN_PROGRESS, trạng thái hiện tại: " + status
                );
            }
            return;
        }
        if (status != BookingStatus.IN_PROGRESS) {
            throw new AppException(
                    ErrorCode.CONFLICT,
                    "Bước tiến trình " + step + " yêu cầu lịch hẹn ở trạng thái IN_PROGRESS, trạng thái hiện tại: " + status
            );
        }
    }

    private record PreparedBookingCreation(
            User customer,
            Pet pet,
            ServiceItem service,
            Instant endTime,
            long originalAmount,
            long memberDiscount,
            MembershipTier memberTier,
            long totalAmount,
            long depositAmount,
            Instant holdExpiresAt,
            User explicitGroomer,
            List<User> candidates
    ) {
    }
}
