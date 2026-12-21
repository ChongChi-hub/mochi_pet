package com.petcare.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.petcare.common.security.JwtService;
import com.petcare.notification.domain.Notification;
import com.petcare.notification.domain.NotificationType;
import com.petcare.notification.event.ReminderNotificationEvent;
import com.petcare.notification.repository.NotificationRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetSpecies;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import com.petcare.pet.domain.VaccinationSource;
import com.petcare.pet.domain.VaccinationType;
import com.petcare.pet.repository.PetRepository;
import com.petcare.pet.repository.PetVaccinationRepository;
import com.petcare.pet.repository.ReminderRepository;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceUnitUtil;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@AutoConfigureMockMvc
class ReminderSchemaMigrationTest extends AbstractIntegrationTest {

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
    private PetVaccinationRepository petVaccinationRepository;

    @Autowired
    private ReminderRepository reminderRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void v11MigrationCreatesRemindersTableCheckConstraintsAndIndexes() {
        List<String> versions = jdbcTemplate.queryForList(
                "SELECT version FROM flyway_schema_history WHERE success = true ORDER BY installed_rank",
                String.class
        );
        assertThat(versions).contains("11");

        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'reminders'
                """,
                String.class
        );
        assertThat(tables).containsExactly("reminders");

        List<String> indexes = jdbcTemplate.queryForList(
                """
                SELECT indexname FROM pg_indexes
                WHERE schemaname = 'public'
                  AND indexname IN (
                      'uq_reminders_active_schedule',
                      'idx_reminders_status_remind_at',
                      'idx_reminders_vaccination_id',
                      'idx_reminders_pet_id',
                      'idx_payments_paid_status_type'
                  )
                """,
                String.class
        );
        assertThat(indexes).containsExactlyInAnyOrder(
                "uq_reminders_active_schedule",
                "idx_reminders_status_remind_at",
                "idx_reminders_vaccination_id",
                "idx_reminders_pet_id",
                "idx_payments_paid_status_type"
        );
    }

    @Test
    void checkConstraintsAndPartialUniqueIndexEnforceReminderRules() {
        User owner = persistUser("v11.check.owner@petcare.local", UserRole.CUSTOMER, "Chu Thu Cung");
        Pet pet = persistPet(owner, "Mochi V11");
        PetVaccination vaccination = persistVaccination(pet, "Rabies V11");
        Instant remindAt = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MILLIS);

        try {
            assertThatThrownBy(() -> jdbcTemplate.update(
                    """
                    INSERT INTO reminders (user_id, pet_id, vaccination_id, remind_at, channel, status)
                    VALUES (?, ?, ?, ?, 'SMS', 'PENDING')
                    """,
                    owner.getId(), pet.getId(), vaccination.getId(), Timestamp.from(remindAt)
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23514"));

            assertThatThrownBy(() -> jdbcTemplate.update(
                    """
                    INSERT INTO reminders (user_id, pet_id, vaccination_id, remind_at, channel, status)
                    VALUES (?, ?, ?, ?, 'EMAIL', 'UNKNOWN')
                    """,
                    owner.getId(), pet.getId(), vaccination.getId(), Timestamp.from(remindAt)
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23514"));

            jdbcTemplate.update(
                    """
                    INSERT INTO reminders (user_id, pet_id, vaccination_id, remind_at, channel, status)
                    VALUES (?, ?, ?, ?, 'EMAIL', 'PENDING')
                    """,
                    owner.getId(), pet.getId(), vaccination.getId(), Timestamp.from(remindAt)
            );

            assertThatThrownBy(() -> jdbcTemplate.update(
                    """
                    INSERT INTO reminders (user_id, pet_id, vaccination_id, remind_at, channel, status)
                    VALUES (?, ?, ?, ?, 'EMAIL', 'PENDING')
                    """,
                    owner.getId(), pet.getId(), vaccination.getId(), Timestamp.from(remindAt)
            ))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .satisfies(ex -> assertThat(extractSqlState(ex)).isEqualTo("23505"));

            jdbcTemplate.update(
                    """
                    UPDATE reminders SET status = 'CANCELLED'
                    WHERE vaccination_id = ? AND channel = 'EMAIL'
                    """,
                    vaccination.getId()
            );

            int insertedAfterCancel = jdbcTemplate.update(
                    """
                    INSERT INTO reminders (user_id, pet_id, vaccination_id, remind_at, channel, status)
                    VALUES (?, ?, ?, ?, 'EMAIL', 'PENDING')
                    """,
                    owner.getId(), pet.getId(), vaccination.getId(), Timestamp.from(remindAt)
            );
            assertThat(insertedAfterCancel).isEqualTo(1);
        } finally {
            jdbcTemplate.update("DELETE FROM reminders WHERE vaccination_id = ?", vaccination.getId());
            jdbcTemplate.update("DELETE FROM pet_vaccinations WHERE id = ?", vaccination.getId());
            jdbcTemplate.update("DELETE FROM pets WHERE id = ?", pet.getId());
            jdbcTemplate.update("DELETE FROM users WHERE id = ?", owner.getId());
        }
    }

    @Test
    @Transactional
    void reminderRepositoryCrudFetchAndCancelQueriesWorkCleanly() {
        User owner = persistUser("v11.repo.owner@petcare.local", UserRole.CUSTOMER, "Nguyen Van A");
        Pet pet1 = persistPet(owner, "Bong");
        Pet pet2 = persistPet(owner, "Xoi");
        PetVaccination vac1 = persistVaccination(pet1, "5-in-1");
        PetVaccination vac2 = persistVaccination(pet1, "Rabies");
        PetVaccination vac3 = persistVaccination(pet2, "Deworm");

        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        Reminder dueEmail = new Reminder();
        dueEmail.setUser(owner);
        dueEmail.setPet(pet1);
        dueEmail.setVaccination(vac1);
        dueEmail.setRemindAt(now.minus(30, ChronoUnit.MINUTES));
        dueEmail.setChannel(ReminderChannel.EMAIL);
        dueEmail.setStatus(ReminderStatus.PENDING);
        dueEmail = reminderRepository.saveAndFlush(dueEmail);

        Reminder dueInApp = new Reminder();
        dueInApp.setUser(owner);
        dueInApp.setPet(pet1);
        dueInApp.setVaccination(vac1);
        dueInApp.setRemindAt(now.minus(10, ChronoUnit.MINUTES));
        dueInApp.setChannel(ReminderChannel.IN_APP);
        dueInApp.setStatus(ReminderStatus.PENDING);
        dueInApp = reminderRepository.saveAndFlush(dueInApp);

        Reminder alreadySent = new Reminder();
        alreadySent.setUser(owner);
        alreadySent.setPet(pet1);
        alreadySent.setVaccination(vac1);
        alreadySent.setRemindAt(now.minus(2, ChronoUnit.DAYS));
        alreadySent.setChannel(ReminderChannel.EMAIL);
        alreadySent.setStatus(ReminderStatus.SENT);
        alreadySent.setSentAt(now.minus(2, ChronoUnit.DAYS));
        alreadySent = reminderRepository.saveAndFlush(alreadySent);

        Reminder futureVac2 = new Reminder();
        futureVac2.setUser(owner);
        futureVac2.setPet(pet1);
        futureVac2.setVaccination(vac2);
        futureVac2.setRemindAt(now.plus(2, ChronoUnit.DAYS));
        futureVac2.setChannel(ReminderChannel.EMAIL);
        futureVac2.setStatus(ReminderStatus.PENDING);
        futureVac2 = reminderRepository.saveAndFlush(futureVac2);

        Reminder pet2Pending = new Reminder();
        pet2Pending.setUser(owner);
        pet2Pending.setPet(pet2);
        pet2Pending.setVaccination(vac3);
        pet2Pending.setRemindAt(now.plus(1, ChronoUnit.DAYS));
        pet2Pending.setChannel(ReminderChannel.IN_APP);
        pet2Pending.setStatus(ReminderStatus.PENDING);
        pet2Pending = reminderRepository.saveAndFlush(pet2Pending);

        entityManager.clear();

        List<Reminder> dueReminders = reminderRepository.findByStatusAndRemindAtLessThanEqualOrderByIdAsc(
                ReminderStatus.PENDING, now
        );
        assertThat(dueReminders)
                .extracting(Reminder::getId)
                .containsExactly(dueEmail.getId(), dueInApp.getId());

        PersistenceUnitUtil unitUtil = entityManager.getEntityManagerFactory().getPersistenceUnitUtil();
        Reminder firstDue = dueReminders.getFirst();
        assertThat(unitUtil.isLoaded(firstDue.getUser())).isTrue();
        assertThat(unitUtil.isLoaded(firstDue.getPet())).isTrue();
        assertThat(unitUtil.isLoaded(firstDue.getVaccination())).isTrue();
        assertThat(firstDue.getUser().getEmail()).isEqualTo("v11.repo.owner@petcare.local");
        assertThat(firstDue.getPet().getName()).isEqualTo("Bong");
        assertThat(firstDue.getVaccination().getVaccineName()).isEqualTo("5-in-1");

        entityManager.clear();

        Reminder locked = reminderRepository.findByIdForUpdateWithDetails(dueInApp.getId()).orElseThrow();
        assertThat(unitUtil.isLoaded(locked.getUser())).isTrue();
        assertThat(unitUtil.isLoaded(locked.getPet())).isTrue();
        assertThat(unitUtil.isLoaded(locked.getVaccination())).isTrue();

        assertThat(reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vac1.getId()))
                .extracting(Reminder::getId)
                .containsExactly(alreadySent.getId(), dueEmail.getId(), dueInApp.getId());
        assertThat(reminderRepository.findByPetIdOrderByRemindAtAscIdAsc(pet1.getId())).hasSize(4);
        assertThat(reminderRepository.findByPetIdInOrderByRemindAtAscIdAsc(List.of(pet1.getId(), pet2.getId())))
                .hasSize(5);

        int cancelledVac1 = reminderRepository.cancelPendingByVaccinationId(vac1.getId());
        assertThat(cancelledVac1).isEqualTo(2);
        assertThat(reminderRepository.findById(alreadySent.getId()).orElseThrow().getStatus())
                .isEqualTo(ReminderStatus.SENT);
        assertThat(reminderRepository.findById(futureVac2.getId()).orElseThrow().getStatus())
                .isEqualTo(ReminderStatus.PENDING);

        int cancelledPet1 = reminderRepository.cancelPendingByPetId(pet1.getId());
        assertThat(cancelledPet1).isEqualTo(1);
        assertThat(reminderRepository.findById(futureVac2.getId()).orElseThrow().getStatus())
                .isEqualTo(ReminderStatus.CANCELLED);
        assertThat(reminderRepository.findById(pet2Pending.getId()).orElseThrow().getStatus())
                .isEqualTo(ReminderStatus.PENDING);
    }

    @Test
    @Transactional
    void notificationServicePersistsReminderNotificationEventInTransaction() {
        User owner = persistUser("v11.notif.owner@petcare.local", UserRole.CUSTOMER, "Nguoi Nhan Thong Bao");

        eventPublisher.publishEvent(new ReminderNotificationEvent(
                owner.getId(),
                "Nhac lich tiem phong cho Mochi",
                "Be Mochi sap den han tiem mui Rabies vao ngay mai.",
                "/pets/42"
        ));

        entityManager.flush();
        entityManager.clear();

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(owner.getId(), PageRequest.of(0, 10))
                .getContent();

        assertThat(notifications).hasSize(1);
        Notification saved = notifications.getFirst();
        assertThat(saved.getType()).isEqualTo(NotificationType.REMINDER);
        assertThat(saved.getTitle()).isEqualTo("Nhac lich tiem phong cho Mochi");
        assertThat(saved.getContent()).isEqualTo("Be Mochi sap den han tiem mui Rabies vao ngay mai.");
        assertThat(saved.getLink()).isEqualTo("/pets/42");
        assertThat(saved.isRead()).isFalse();
    }

    @Test
    void lowStockSecurityRuleAllowsAdminAndSalesBeforeGeneralAdminMatcher() throws Exception {
        User admin = persistUser("v11.sec.admin@petcare.local", UserRole.ADMIN, "Admin");
        User sales = persistUser("v11.sec.sales@petcare.local", UserRole.SALES, "Sales");
        User groomer = persistUser("v11.sec.groomer@petcare.local", UserRole.GROOMER, "Groomer");
        User customer = persistUser("v11.sec.customer@petcare.local", UserRole.CUSTOMER, "Customer");

        try {
            mockMvc.perform(get("/api/v1/admin/reports/low-stock"))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateAccessToken(customer)))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateAccessToken(groomer)))
                    .andExpect(status().isForbidden());

            // Authorized past SecurityConfig; controller is implemented in Task 3 so current status is 404 NOT_FOUND.
            mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateAccessToken(sales)))
                    .andExpect(status().isNotFound());

            mockMvc.perform(get("/api/v1/admin/reports/low-stock")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateAccessToken(admin)))
                    .andExpect(status().isNotFound());

            // Other /api/v1/admin/** endpoints remain ADMIN-only.
            mockMvc.perform(get("/api/v1/admin/dashboard/summary")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.generateAccessToken(sales)))
                    .andExpect(status().isForbidden());
        } finally {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE id IN (?, ?, ?, ?)",
                    admin.getId(), sales.getId(), groomer.getId(), customer.getId()
            );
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

    private Pet persistPet(User owner, String name) {
        Pet pet = new Pet();
        pet.setOwner(owner);
        pet.setName(name);
        pet.setSpecies(PetSpecies.DOG);
        pet.setWeightKg(new BigDecimal("4.50"));
        return petRepository.saveAndFlush(pet);
    }

    private PetVaccination persistVaccination(Pet pet, String vaccineName) {
        PetVaccination vaccination = new PetVaccination();
        vaccination.setPet(pet);
        vaccination.setVaccineName(vaccineName);
        vaccination.setType(VaccinationType.VACCINE);
        vaccination.setVaccinatedAt(LocalDate.now().minusMonths(6));
        vaccination.setNextDueAt(LocalDate.now().plusDays(14));
        vaccination.setSource(VaccinationSource.MANUAL);
        return petVaccinationRepository.saveAndFlush(vaccination);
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
