package com.petcare.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.booking.domain.PriceRuleSpecies;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.domain.ServicePriceRule;
import com.petcare.booking.domain.ServiceType;
import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.booking.repository.ServicePriceRuleRepository;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.security.JwtService;
import com.petcare.pet.domain.Pet;
import com.petcare.common.domain.PetSpecies;
import com.petcare.pet.repository.PetRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class BookingConcurrencyIntegrationTest extends AbstractIntegrationTest {

    private static final int THREAD_COUNT = 50;
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private ServicePriceRuleRepository servicePriceRuleRepository;

    @Autowired
    private StaffShiftRepository staffShiftRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdServiceIds = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            Object[] args = createdUserIds.toArray();
            jdbcTemplate.update(
                    "DELETE FROM payments WHERE booking_id IN (SELECT id FROM bookings WHERE customer_id IN ("
                            + placeholders + ") OR groomer_id IN (" + placeholders + "))",
                    concat(args, args)
            );
            jdbcTemplate.update(
                    "DELETE FROM bookings WHERE customer_id IN (" + placeholders + ") OR groomer_id IN (" + placeholders + ")",
                    concat(args, args)
            );
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM staff_shifts WHERE staff_id IN (" + placeholders + ")", args);
        }
        if (!createdServiceIds.isEmpty()) {
            String placeholders = placeholders(createdServiceIds.size());
            Object[] args = createdServiceIds.toArray();
            jdbcTemplate.update("DELETE FROM service_price_rules WHERE service_id IN (" + placeholders + ")", args);
            jdbcTemplate.update("DELETE FROM services WHERE id IN (" + placeholders + ")", args);
            createdServiceIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            String placeholders = placeholders(createdUserIds.size());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", createdUserIds.toArray());
            createdUserIds.clear();
        }
    }

    @Test
    void concurrentBooking_fiftyThreadsForSameGroomerAndSlot_allowsOneAndRejectsFortyNineWithSlotTaken()
            throws Exception {
        User groomer = createUser("conc.groomer@petcare.local", "Concurrent Groomer", UserRole.GROOMER);
        ServiceItem service = createSpaService();

        LocalDate targetDate = LocalDate.now(VN_ZONE).plusDays(3);
        StaffShift shift = new StaffShift();
        shift.setStaffId(groomer.getId());
        shift.setDayOfWeek((short) targetDate.getDayOfWeek().getValue());
        shift.setStartTime(LocalTime.of(8, 0));
        shift.setEndTime(LocalTime.of(20, 0));
        staffShiftRepository.save(shift);

        Instant slotStart = targetDate.atTime(10, 0).atZone(VN_ZONE).toInstant();

        List<CustomerFixture> fixtures = new ArrayList<>(THREAD_COUNT);
        for (int i = 0; i < THREAD_COUNT; i++) {
            User customer = createUser("conc.cust." + i + "@petcare.local", "Cust " + i, UserRole.CUSTOMER);
            Pet pet = new Pet();
            pet.setOwner(customer);
            pet.setName("Mochi " + i);
            pet.setSpecies(PetSpecies.DOG);
            pet.setWeightKg(new BigDecimal("5.00"));
            pet = petRepository.save(pet);
            String token = jwtService.generateAccessToken(customer);
            String payload = objectMapper.writeValueAsString(Map.of(
                    "petId", pet.getId(),
                    "serviceId", service.getId(),
                    "startTime", slotStart.toString(),
                    "groomerId", groomer.getId(),
                    "note", "Concurrency check #" + i
            ));
            fixtures.add(new CustomerFixture(token, payload));
        }

        CountDownLatch readyLatch = new CountDownLatch(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

        long startNanos = System.nanoTime();
        List<BookingAttempt> attempts = new ArrayList<>(THREAD_COUNT);
        try {
            List<Future<BookingAttempt>> futures = new ArrayList<>(THREAD_COUNT);
            for (CustomerFixture fixture : fixtures) {
                Callable<BookingAttempt> task = () -> {
                    readyLatch.countDown();
                    assertThat(startLatch.await(15, TimeUnit.SECONDS)).isTrue();
                    MvcResult result = mockMvc.perform(post("/api/v1/bookings")
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.token())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(fixture.payload()))
                            .andReturn();
                    JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
                    return new BookingAttempt(
                            result.getResponse().getStatus(),
                            root.path("error").path("code").asText("")
                    );
                };
                futures.add(executor.submit(task));
            }

            assertThat(readyLatch.await(15, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();

            for (Future<BookingAttempt> future : futures) {
                attempts.add(future.get(30, TimeUnit.SECONDS));
            }
        } finally {
            executor.shutdownNow();
        }
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        long createdCount = attempts.stream().filter(a -> a.status() == 201).count();
        long slotTakenCount = attempts.stream()
                .filter(a -> a.status() == 409 && "SLOT_TAKEN".equals(a.errorCode()))
                .count();
        long serverErrorCount = attempts.stream().filter(a -> a.status() >= 500).count();

        Integer activeDbRows = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bookings WHERE groomer_id = ? "
                        + "AND status IN ('PENDING_DEPOSIT', 'CONFIRMED', 'CHECKED_IN', 'IN_PROGRESS')",
                Integer.class,
                groomer.getId()
        );

        System.out.printf(
                "CONCURRENCY_PROOF_RESULT threads=%d created_201=%d slot_taken_409=%d server_errors=%d active_db_rows=%d elapsed_ms=%d%n",
                THREAD_COUNT, createdCount, slotTakenCount, serverErrorCount, activeDbRows, elapsedMs
        );

        assertThat(createdCount).isEqualTo(1L);
        assertThat(slotTakenCount).isEqualTo(49L);
        assertThat(serverErrorCount).isZero();
        assertThat(attempts).hasSize(THREAD_COUNT);
        assertThat(activeDbRows).isEqualTo(1);
    }

    private ServiceItem createSpaService() {
        ServiceItem service = new ServiceItem();
        service.setName("Concurrency Spa Service");
        service.setType(ServiceType.SPA);
        service.setDescription("50-thread exclusion constraint proof");
        service.setActive(true);
        service = serviceItemRepository.save(service);
        createdServiceIds.add(service.getId());

        ServicePriceRule rule = new ServicePriceRule();
        rule.setService(service);
        rule.setSpecies(PriceRuleSpecies.DOG);
        rule.setMinWeightKg(new BigDecimal("0.00"));
        rule.setMaxWeightKg(new BigDecimal("20.00"));
        rule.setPrice(200_000L);
        rule.setDurationMinutes(60);
        servicePriceRuleRepository.save(rule);
        return service;
    }

    private User createUser(String email, String fullName, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("Password123!"));
        user.setFullName(fullName);
        user.setPhone("0901234567");
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user = userRepository.save(user);
        createdUserIds.add(user.getId());
        return user;
    }

    private String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    private Object[] concat(Object[] first, Object[] second) {
        Object[] result = new Object[first.length + second.length];
        System.arraycopy(first, 0, result, 0, first.length);
        System.arraycopy(second, 0, result, first.length, second.length);
        return result;
    }

    private record CustomerFixture(String token, String payload) {
    }

    private record BookingAttempt(int status, String errorCode) {
    }
}
