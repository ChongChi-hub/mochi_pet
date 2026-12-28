package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.booking.domain.Booking;
import com.petcare.common.domain.BookingStatus;
import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.exception.ErrorCode;
import com.petcare.payment.domain.Payment;
import com.petcare.common.domain.PaymentProvider;
import com.petcare.common.domain.PaymentStatus;
import com.petcare.common.domain.PaymentType;
import com.petcare.payment.dto.PaymentResponse;
import com.petcare.payment.repository.PaymentRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

class BookingSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private ServicePriceRuleRepository servicePriceRuleRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void v8AndV9MigrationsCreateBookingTablesConstraintsIndexesAndSeedServices() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("1", "2", "3", "4", "5", "6", "7", "8", "9");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('services', 'service_price_rules', 'staff_shifts', 'bookings')
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder(
                "services",
                "service_price_rules",
                "staff_shifts",
                "bookings"
        );

        String exclusionDef = jdbcTemplate.queryForObject(
                """
                SELECT pg_get_constraintdef(oid)
                FROM pg_constraint
                WHERE conname = 'no_overlap_per_groomer'
                """,
                String.class
        );
        assertThat(exclusionDef).containsIgnoringCase("EXCLUDE USING gist");
        assertThat(exclusionDef).containsIgnoringCase("groomer_id");
        assertThat(exclusionDef).containsIgnoringCase("tstzrange");

        Integer fkPaymentsBookingCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM pg_constraint
                WHERE conname = 'fk_payments_booking'
                  AND conrelid = 'payments'::regclass
                """,
                Integer.class
        );
        assertThat(fkPaymentsBookingCount).isEqualTo(1);

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_service_price_rules_service',
                      'idx_staff_shifts_day_staff',
                      'idx_bookings_groomer_start',
                      'idx_bookings_customer_start',
                      'idx_bookings_status_hold',
                      'idx_payments_booking_id'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_service_price_rules_service",
                "idx_staff_shifts_day_staff",
                "idx_bookings_groomer_start",
                "idx_bookings_customer_start",
                "idx_bookings_status_hold",
                "idx_payments_booking_id"
        );

        List<ServiceItem> seededServices = serviceItemRepository.findByIsActiveTrueOrderByIdAsc();
        assertThat(seededServices).hasSize(4);
        assertThat(seededServices)
                .extracting(ServiceItem::getName)
                .containsExactlyInAnyOrder(
                        "Tắm Vệ Sinh Giáng Sinh",
                        "Cắt Tỉa Tạo Kiểu Mochi",
                        "Gói Spa Thư Giãn Toàn Diện",
                        "Khách Sạn Thú Cưng 1 Ngày"
                );
        assertThat(servicePriceRuleRepository.findByServiceIdInOrderByIdAsc(
                seededServices.stream().map(ServiceItem::getId).toList()
        )).hasSizeGreaterThanOrEqualTo(12);

        // V9 must never seed user rows into users table (no hardcoded credentials in Flyway SQL)
        Long groomerUsersCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE role = 'GROOMER'",
                Long.class
        );
        assertThat(groomerUsersCount).isZero();

        assertThat(ErrorCode.SLOT_TAKEN.getHttpStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(ErrorCode.SLOT_TAKEN.getCode()).isEqualTo("SLOT_TAKEN");
    }

    @Test
    @Transactional
    void bookingEntitiesAndPaymentBookingAssociationWorkCleanly() {
        User customer = persistUser("booking.schema.customer@petcare.local", UserRole.CUSTOMER, "Khach Hang Spa");
        User groomer = persistUser("booking.schema.groomer@petcare.local", UserRole.GROOMER, "Groomer Mochi");

        Pet pet = new Pet();
        pet.setOwner(customer);
        pet.setName("Mochi");
        pet.setSpecies(PetSpecies.DOG);
        pet.setWeightKg(new BigDecimal("4.50"));
        pet = petRepository.saveAndFlush(pet);

        ServiceItem customService = new ServiceItem();
        customService.setName("Dịch vụ kiểm thử");
        customService.setType(ServiceType.GROOMING);
        customService.setDescription("Mo ta");
        customService.setActive(true);
        customService = serviceItemRepository.saveAndFlush(customService);

        ServicePriceRule customRule = new ServicePriceRule();
        customRule.setService(customService);
        customRule.setSpecies(PriceRuleSpecies.ALL);
        customRule.setMinWeightKg(new BigDecimal("0.00"));
        customRule.setMaxWeightKg(new BigDecimal("10.00"));
        customRule.setPrice(250_000L);
        customRule.setDurationMinutes(60);
        servicePriceRuleRepository.saveAndFlush(customRule);

        ServiceItem service = serviceItemRepository.findByIsActiveTrueOrderByIdAsc().getFirst();

        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek((short) 1);
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(LocalTime.of(18, 0));
        shift = staffShiftRepository.saveAndFlush(shift);

        Instant start = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);
        Instant end = start.plus(60, ChronoUnit.MINUTES);

        Booking booking = new Booking();
        booking.setCode("BK-TEST-001");
        booking.setCustomerId(customer.getId());
        booking.setCustomerName(customer.getFullName());
        booking.setCustomerPhone(customer.getPhone());
        booking.setPetId(pet.getId());
        booking.setPetName(pet.getName());
        booking.setPetSpecies(pet.getSpecies());
        booking.setPetWeightKg(pet.getWeightKg());
        booking.setService(service);
        booking.setGroomerId(groomer.getId());
        booking.setGroomerName(groomer.getFullName());
        booking.setGroomerEmail(groomer.getEmail());
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setTotalAmount(250_000L);
        booking.setDepositAmount(75_000L);
        booking.setHoldExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        booking.setNote("Be so nuoc");
        booking = bookingRepository.saveAndFlush(booking);

        Payment deposit = new Payment();
        deposit.setBookingId(booking.getId());
        deposit.setBookingCode(booking.getCode());
        deposit.setUserId(customer.getId());
        deposit.setPaymentType(PaymentType.BOOKING_DEPOSIT);
        deposit.setProvider(PaymentProvider.PAYOS);
        deposit.setTxnRef("BK-DEP-001");
        deposit.setAmount(75_000L);
        deposit.setStatus(PaymentStatus.SUCCESS);
        deposit.setPaidAt(Instant.now());
        deposit = paymentRepository.saveAndFlush(deposit);

        Payment pendingBalance = new Payment();
        pendingBalance.setBookingId(booking.getId());
        pendingBalance.setBookingCode(booking.getCode());
        pendingBalance.setUserId(customer.getId());
        pendingBalance.setPaymentType(PaymentType.BOOKING_BALANCE);
        pendingBalance.setProvider(PaymentProvider.PAYOS);
        pendingBalance.setTxnRef("BK-BAL-PENDING");
        pendingBalance.setAmount(175_000L);
        pendingBalance.setStatus(PaymentStatus.PENDING);
        pendingBalance = paymentRepository.saveAndFlush(pendingBalance);

        entityManager.clear();

        assertThat(staffShiftRepository.findByDayOfWeekAndStaffIdInOrderByStaffIdAsc((short) 1, List.of(groomer.getId())))
                .extracting(StaffShift::getId)
                .contains(shift.getId());

        Booking reloaded = bookingRepository.findByCodeForUpdate("BK-TEST-001").orElseThrow();
        assertThat(reloaded.getVersion()).isZero();
        assertThat(bookingRepository.existsByPetId(pet.getId())).isTrue();
        assertThat(bookingRepository.existsByPetIdAndGroomerId(pet.getId(), groomer.getId())).isTrue();
        assertThat(bookingRepository.findByCodeAndCustomerId("BK-TEST-001", customer.getId())).isPresent();
        assertThat(bookingRepository.findByCodeAndCustomerIdForUpdate("BK-TEST-001", customer.getId())).isPresent();
        assertThat(bookingRepository.findByCustomerIdOrderByStartTimeDescIdDesc(customer.getId(), PageRequest.of(0, 10)))
                .hasSize(1);
        assertThat(bookingRepository.findActiveOverlappingByGroomerAndWindow(
                groomer.getId(), start.plus(15, ChronoUnit.MINUTES), end.plus(15, ChronoUnit.MINUTES)))
                .hasSize(1);
        assertThat(bookingRepository.findActiveOverlappingForGroomersInWindow(
                List.of(groomer.getId()), start.plus(15, ChronoUnit.MINUTES), end.plus(15, ChronoUnit.MINUTES)))
                .hasSize(1);
        assertThat(bookingRepository.findByGroomerIdAndStartTimeBetweenOrderByStartTimeAsc(
                groomer.getId(), start.minus(1, ChronoUnit.HOURS), end.plus(1, ChronoUnit.HOURS)))
                .hasSize(1);
        assertThat(bookingRepository.findByStatusAndHoldExpiresAtBefore(
                BookingStatus.PENDING_DEPOSIT, Instant.now().plus(1, ChronoUnit.HOURS)))
                .isEmpty();

        assertThat(paymentRepository.findBookingIdByTxnRef("BK-DEP-001")).contains(booking.getId());
        assertThat(paymentRepository.findBookingIdById(deposit.getId())).contains(booking.getId());
        assertThat(paymentRepository.findByBookingIdOrderByCreatedAtDesc(booking.getId())).hasSize(2);
        assertThat(paymentRepository.findByBookingIdInOrderByCreatedAtDesc(List.of(booking.getId()))).hasSize(2);
        assertThat(paymentRepository.sumSuccessfulAmountByBookingId(booking.getId())).isEqualTo(75_000L);

        Payment reloadedDeposit = paymentRepository.findByTxnRef("BK-DEP-001").orElseThrow();
        PaymentResponse response = PaymentResponse.from(reloadedDeposit);
        assertThat(response.bookingId()).isEqualTo(booking.getId());
        assertThat(response.bookingCode()).isEqualTo("BK-TEST-001");
        assertThat(response.orderId()).isNull();
        assertThat(response.orderCode()).isNull();
    }

    @Test
    void gistExclusionConstraintRejectsOverlappingActiveBookingsWith23P01AndAllowsRebookingWhenInactive() {
        User customer = persistUser("gist.customer@petcare.local", UserRole.CUSTOMER, "Gist Customer");
        User groomerA = persistUser("gist.groomer.a@petcare.local", UserRole.GROOMER, "Groomer A");
        User groomerB = persistUser("gist.groomer.b@petcare.local", UserRole.GROOMER, "Groomer B");

        Pet newPet = new Pet();
        newPet.setOwner(customer);
        newPet.setName("Bong");
        newPet.setSpecies(PetSpecies.CAT);
        newPet.setWeightKg(new BigDecimal("3.20"));
        Long petId = petRepository.saveAndFlush(newPet).getId();

        Long serviceId = serviceItemRepository.findByIsActiveTrueOrderByIdAsc().getFirst().getId();

        Instant slotStart = Instant.parse("2027-01-10T03:00:00Z");
        Instant slotEnd = Instant.parse("2027-01-10T04:00:00Z");
        Instant overlapStart = Instant.parse("2027-01-10T03:30:00Z");
        Instant overlapEnd = Instant.parse("2027-01-10T04:30:00Z");
        Instant holdExpiry = Instant.parse("2027-01-10T02:15:00Z");

        try {
            insertBookingRow("BK-GIST-1", customer.getId(), petId, serviceId, groomerA.getId(),
                    slotStart, slotEnd, "PENDING_DEPOSIT", holdExpiry);

            assertThatThrownBy(() -> insertBookingRow(
                    "BK-GIST-2", customer.getId(), petId, serviceId, groomerA.getId(),
                    overlapStart, overlapEnd, "CONFIRMED", holdExpiry
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23P01"));

            // Different groomer at overlapping time is allowed
            insertBookingRow("BK-GIST-OTHER-GROOMER", customer.getId(), petId, serviceId, groomerB.getId(),
                    overlapStart, overlapEnd, "CONFIRMED", holdExpiry);

            // Moving the first booking to CANCELLED releases the slot for groomerA
            jdbcTemplate.update("UPDATE bookings SET status = 'CANCELLED' WHERE code = 'BK-GIST-1'");
            insertBookingRow("BK-GIST-REBOOK-1", customer.getId(), petId, serviceId, groomerA.getId(),
                    slotStart, slotEnd, "CONFIRMED", holdExpiry);

            // Moving to EXPIRED also releases the slot
            jdbcTemplate.update("UPDATE bookings SET status = 'EXPIRED' WHERE code = 'BK-GIST-REBOOK-1'");
            insertBookingRow("BK-GIST-REBOOK-2", customer.getId(), petId, serviceId, groomerA.getId(),
                    slotStart, slotEnd, "PENDING_DEPOSIT", holdExpiry);

            // Moving to COMPLETED also releases the slot
            jdbcTemplate.update("UPDATE bookings SET status = 'COMPLETED' WHERE code = 'BK-GIST-REBOOK-2'");
            insertBookingRow("BK-GIST-REBOOK-3", customer.getId(), petId, serviceId, groomerA.getId(),
                    slotStart, slotEnd, "IN_PROGRESS", holdExpiry);
        } finally {
            jdbcTemplate.update("DELETE FROM bookings WHERE code LIKE 'BK-GIST-%'");
            jdbcTemplate.update("DELETE FROM pets WHERE id = ?", petId);
            jdbcTemplate.update("DELETE FROM users WHERE id IN (?, ?, ?)",
                    customer.getId(), groomerA.getId(), groomerB.getId());
        }
    }

    private User persistUser(String email, UserRole role, String fullName) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName(fullName);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        return userRepository.saveAndFlush(user);
    }

    private void insertBookingRow(
            String code,
            Long customerId,
            Long petId,
            Long serviceId,
            Long groomerId,
            Instant startTime,
            Instant endTime,
            String status,
            Instant holdExpiresAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO bookings (
                    code, customer_id, pet_id, service_id, groomer_id,
                    start_time, end_time, status, total_amount, deposit_amount, hold_expires_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 200000, 60000, ?)
                """,
                code,
                customerId,
                petId,
                serviceId,
                groomerId,
                Timestamp.from(startTime),
                Timestamp.from(endTime),
                status,
                Timestamp.from(holdExpiresAt)
        );
    }

    private String extractSqlState(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException sqlEx && sqlEx.getSQLState() != null) {
                return sqlEx.getSQLState();
            }
            current = current.getCause();
        }
        return null;
    }
}
