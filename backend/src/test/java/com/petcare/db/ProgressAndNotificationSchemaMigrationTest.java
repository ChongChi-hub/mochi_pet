package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.petcare.booking.domain.Booking;
import com.petcare.booking.domain.BookingProgress;
import com.petcare.common.domain.BookingProgressStep;
import com.petcare.common.domain.BookingStatus;
import com.petcare.booking.domain.ServiceItem;
import com.petcare.booking.repository.BookingProgressRepository;
import com.petcare.booking.repository.BookingRepository;
import com.petcare.booking.repository.ServiceItemRepository;
import com.petcare.notification.domain.Notification;
import com.petcare.common.domain.NotificationType;
import com.petcare.notification.repository.NotificationRepository;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
class ProgressAndNotificationSchemaMigrationTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PetRepository petRepository;

    @Autowired
    private ServiceItemRepository serviceItemRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private BookingProgressRepository bookingProgressRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void v10MigrationCreatesTablesCheckConstraintsAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("10");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('booking_progress', 'notifications')
                """,
                String.class
        );
        assertThat(tables).containsExactlyInAnyOrder("booking_progress", "notifications");

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'idx_booking_progress_booking_created',
                      'idx_notifications_user_unread_created'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "idx_booking_progress_booking_created",
                "idx_notifications_user_unread_created"
        );
    }

    @Test
    void checkConstraintsRejectInvalidProgressStepAndNotificationType() {
        User customer = persistUser("v10.check.customer@petcare.local", UserRole.CUSTOMER, "Khach Kiem Tra");
        User groomer = persistUser("v10.check.groomer@petcare.local", UserRole.GROOMER, "Groomer Kiem Tra");
        Booking booking = persistBooking("BK-V10-CHECK", customer, groomer, 3);

        try {
            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO booking_progress (booking_id, step) VALUES (?, 'INVALID_STEP')",
                    booking.getId()
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23514"));

            assertThatThrownBy(() -> jdbcTemplate.update(
                    "INSERT INTO notifications (user_id, type, title, content) VALUES (?, 'INVALID_TYPE', 'Title', 'Body')",
                    customer.getId()
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23514"));
        } finally {
            jdbcTemplate.update("DELETE FROM bookings WHERE id = ?", booking.getId());
            jdbcTemplate.update("DELETE FROM pets WHERE owner_id = ?", customer.getId());
            jdbcTemplate.update("DELETE FROM users WHERE id IN (?, ?)", customer.getId(), groomer.getId());
        }
    }

    @Test
    @Transactional
    void bookingProgressAndNotificationRepositoriesWorkCleanly() {
        User customer = persistUser("v10.repo.customer@petcare.local", UserRole.CUSTOMER, "Khach Hang");
        User otherUser = persistUser("v10.repo.other@petcare.local", UserRole.CUSTOMER, "Khach Khac");
        User groomer = persistUser("v10.repo.groomer@petcare.local", UserRole.GROOMER, "Nhan Vien Spa");
        Booking booking1 = persistBooking("BK-V10-REPO-1", customer, groomer, 4);
        Booking booking2 = persistBooking("BK-V10-REPO-2", otherUser, groomer, 5);

        Instant t0 = Instant.now().minus(10, ChronoUnit.MINUTES);

        BookingProgress step1 = new BookingProgress();
        step1.setBooking(booking1);
        step1.setStep(BookingProgressStep.CHECKED_IN);
        step1.setNote("Be da den quay");
        step1.setUpdatedByUserId(groomer.getId());
        step1.setCreatedAt(t0);
        bookingProgressRepository.saveAndFlush(step1);

        BookingProgress step2 = new BookingProgress();
        step2.setBooking(booking1);
        step2.setStep(BookingProgressStep.BATHING);
        step2.setNote("Dang tam sua tam thao moc");
        step2.setMediaUrl("https://res.cloudinary.com/demo/image/upload/v1/mochi-pet/progress/bath.jpg");
        step2.setUpdatedByUserId(null);
        step2.setCreatedAt(t0.plus(2, ChronoUnit.MINUTES));
        bookingProgressRepository.saveAndFlush(step2);

        BookingProgress otherBookingStep = new BookingProgress();
        otherBookingStep.setBooking(booking2);
        otherBookingStep.setStep(BookingProgressStep.DONE);
        otherBookingStep.setUpdatedByUserId(groomer.getId());
        bookingProgressRepository.saveAndFlush(otherBookingStep);

        Notification n1 = new Notification();
        n1.setUserId(customer.getId());
        n1.setType(NotificationType.BOOKING);
        n1.setTitle("Dat lich thanh cong");
        n1.setContent("Lich BK-V10-REPO-1 da duoc xac nhan");
        n1.setLink("/bookings/BK-V10-REPO-1");
        n1.setRead(false);
        n1.setCreatedAt(t0);
        n1 = notificationRepository.saveAndFlush(n1);

        Notification n2 = new Notification();
        n2.setUserId(customer.getId());
        n2.setType(NotificationType.PROGRESS);
        n2.setTitle("Be dang tam");
        n2.setContent("Groomer da cap nhat tien trinh");
        n2.setLink("/bookings/BK-V10-REPO-1");
        n2.setRead(false);
        n2.setCreatedAt(t0.plus(2, ChronoUnit.MINUTES));
        n2 = notificationRepository.saveAndFlush(n2);

        Notification nRead = new Notification();
        nRead.setUserId(customer.getId());
        nRead.setType(NotificationType.ORDER);
        nRead.setTitle("Don hang da giao");
        nRead.setContent("Cam on ban da mua sam");
        nRead.setRead(true);
        nRead.setCreatedAt(t0.minus(5, ChronoUnit.MINUTES));
        notificationRepository.saveAndFlush(nRead);

        Notification otherUnread = new Notification();
        otherUnread.setUserId(otherUser.getId());
        otherUnread.setType(NotificationType.REMINDER);
        otherUnread.setTitle("Nhac lich");
        otherUnread.setContent("Sap den gio hen");
        otherUnread.setRead(false);
        otherUnread = notificationRepository.saveAndFlush(otherUnread);

        entityManager.clear();

        List<BookingProgress> progressForBooking1 =
                bookingProgressRepository.findByBookingIdOrderByCreatedAtAscIdAsc(booking1.getId());
        assertThat(progressForBooking1)
                .extracting(BookingProgress::getStep)
                .containsExactly(BookingProgressStep.CHECKED_IN, BookingProgressStep.BATHING);
        assertThat(progressForBooking1.getFirst().getUpdatedByUserId()).isEqualTo(groomer.getId());
        assertThat(progressForBooking1.get(1).getUpdatedByUserId()).isNull();
        assertThat(progressForBooking1.get(1).getMediaUrl()).contains("mochi-pet/progress/bath.jpg");

        List<BookingProgress> progressForMultiple =
                bookingProgressRepository.findByBookingIdInOrderByCreatedAtAscIdAsc(
                        List.of(booking1.getId(), booking2.getId()));
        assertThat(progressForMultiple).hasSize(3);

        Page<Notification> allForCustomer = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.getId(), PageRequest.of(0, 10));
        assertThat(allForCustomer.getTotalElements()).isEqualTo(3);
        assertThat(allForCustomer.getContent())
                .extracting(Notification::getId)
                .containsExactly(n2.getId(), n1.getId(), nRead.getId());

        Page<Notification> unreadForCustomer = notificationRepository
                .findByUserIdAndIsReadFalseOrderByCreatedAtDescIdDesc(customer.getId(), PageRequest.of(0, 10));
        assertThat(unreadForCustomer.getTotalElements()).isEqualTo(2);

        assertThat(notificationRepository.findByIdAndUserId(n1.getId(), customer.getId())).isPresent();
        assertThat(notificationRepository.findByIdAndUserId(otherUnread.getId(), customer.getId())).isEmpty();
        assertThat(notificationRepository.countByUserIdAndIsReadFalse(customer.getId())).isEqualTo(2L);

        int updated = notificationRepository.markAllReadByUserId(customer.getId());
        assertThat(updated).isEqualTo(2);
        assertThat(notificationRepository.countByUserIdAndIsReadFalse(customer.getId())).isZero();
        assertThat(notificationRepository.countByUserIdAndIsReadFalse(otherUser.getId())).isEqualTo(1L);
    }

    @Test
    void wsHandshakePathsArePermittedBySecurityConfig() throws Exception {
        // /ws is permitted by SecurityConfig and handled by WebSocketStompConfig (400 when missing WebSocket Upgrade headers, never 401/403)
        mockMvc.perform(get("/ws"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/ws/info"))
                .andExpect(status().isNotFound());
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

    private Booking persistBooking(String code, User customer, User groomer, int daysAhead) {
        Pet pet = new Pet();
        pet.setOwner(customer);
        pet.setName("Mochi " + code);
        pet.setSpecies(PetSpecies.DOG);
        pet.setWeightKg(new BigDecimal("4.20"));
        pet = petRepository.saveAndFlush(pet);

        ServiceItem service = serviceItemRepository.findByIsActiveTrueOrderByIdAsc().getFirst();
        Instant start = Instant.now().plus(daysAhead, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES);

        Booking booking = new Booking();
        booking.setCode(code);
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
        booking.setEndTime(start.plus(60, ChronoUnit.MINUTES));
        booking.setStatus(BookingStatus.IN_PROGRESS);
        booking.setTotalAmount(250_000L);
        booking.setDepositAmount(75_000L);
        booking.setHoldExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
        return bookingRepository.saveAndFlush(booking);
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
