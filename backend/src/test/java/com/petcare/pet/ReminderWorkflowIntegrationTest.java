package com.petcare.pet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.notification.domain.Notification;
import com.petcare.notification.domain.NotificationType;
import com.petcare.notification.repository.NotificationRepository;
import com.petcare.pet.domain.Pet;
import com.petcare.pet.domain.PetVaccination;
import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import com.petcare.pet.repository.PetRepository;
import com.petcare.pet.repository.PetVaccinationRepository;
import com.petcare.pet.repository.ReminderRepository;
import com.petcare.pet.service.ReminderDispatchService;
import com.petcare.pet.service.ReminderScheduler;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class ReminderWorkflowIntegrationTest extends AbstractIntegrationTest {

    private static final String PETS_ENDPOINT = "/api/v1/pets";
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VN_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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
    private ReminderDispatchService reminderDispatchService;

    @Autowired
    private ReminderScheduler reminderScheduler;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private JavaMailSenderImpl javaMailSender;

    private final List<Long> createdUserIds = new ArrayList<>();

    @BeforeEach
    void resetMailMock() {
        reset(javaMailSender);
    }

    @AfterEach
    void cleanUpTestData() {
        if (createdUserIds.isEmpty()) {
            return;
        }
        String placeholders = String.join(",", createdUserIds.stream().map(id -> "?").toList());
        Object[] args = createdUserIds.toArray();
        jdbcTemplate.update("DELETE FROM notifications WHERE user_id IN (" + placeholders + ")", args);
        jdbcTemplate.update("DELETE FROM reminders WHERE user_id IN (" + placeholders + ")", args);
        jdbcTemplate.update("DELETE FROM pets WHERE owner_id IN (" + placeholders + ")", args);
        jdbcTemplate.update("DELETE FROM users WHERE id IN (" + placeholders + ")", args);
        createdUserIds.clear();
    }

    @Test
    void createVaccination_schedulesRemindersAtMinus3AndMinus1DaysAt0900VnTime_andExposesInListReminders()
            throws Exception {
        TestUser customer = createTestUser("reminder.create@petcare.local", "Minh Anh", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Mochi", "DOG");

        LocalDate todayVn = LocalDate.now(VN_ZONE);
        LocalDate dueIn5Days = todayVn.plusDays(5);
        LocalDate dueIn2Days = todayVn.plusDays(2);
        LocalDate overdueDate = todayVn.minusDays(1);

        Long vacc5Id = createVaccination(
                customer.accessToken(), petId, "5-in-1", "VACCINE",
                todayVn.minusMonths(6), dueIn5Days
        );
        Long vacc2Id = createVaccination(
                customer.accessToken(), petId, "Drontal", "DEWORMING",
                todayVn.minusMonths(3), dueIn2Days
        );
        Long vaccOverdueId = createVaccination(
                customer.accessToken(), petId, "Rabies Old", "VACCINE",
                todayVn.minusMonths(12), overdueDate
        );

        List<Reminder> vacc5Reminders = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vacc5Id);
        assertThat(vacc5Reminders).hasSize(4);
        assertThat(vacc5Reminders)
                .extracting(Reminder::getStatus)
                .containsOnly(ReminderStatus.PENDING);
        assertThat(vacc5Reminders)
                .extracting(Reminder::getRemindAt)
                .containsExactlyInAnyOrder(
                        dueIn5Days.minusDays(3).atTime(9, 0).atZone(VN_ZONE).toInstant(),
                        dueIn5Days.minusDays(3).atTime(9, 0).atZone(VN_ZONE).toInstant(),
                        dueIn5Days.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant(),
                        dueIn5Days.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant()
                );
        assertThat(vacc5Reminders)
                .extracting(Reminder::getChannel)
                .containsExactlyInAnyOrder(
                        ReminderChannel.EMAIL,
                        ReminderChannel.IN_APP,
                        ReminderChannel.EMAIL,
                        ReminderChannel.IN_APP
                );

        // -3 days is in the past (< todayVn), so only -1 day reminders (EMAIL & IN_APP) are created
        List<Reminder> vacc2Reminders = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vacc2Id);
        assertThat(vacc2Reminders).hasSize(2);
        assertThat(vacc2Reminders)
                .extracting(Reminder::getRemindAt)
                .containsOnly(dueIn2Days.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant());
        assertThat(vacc2Reminders)
                .extracting(Reminder::getChannel)
                .containsExactlyInAnyOrder(ReminderChannel.EMAIL, ReminderChannel.IN_APP);

        // Overdue vaccination schedules 0 reminders
        assertThat(reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccOverdueId)).isEmpty();

        // GET /api/v1/pets/{petId}/reminders includes scheduledReminders ordered by remindAt
        mockMvc.perform(get(PETS_ENDPOINT + "/" + petId + "/reminders")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].vaccinationId").value(vaccOverdueId))
                .andExpect(jsonPath("$.data[0].scheduledReminders.length()").value(0))
                .andExpect(jsonPath("$.data[1].vaccinationId").value(vacc2Id))
                .andExpect(jsonPath("$.data[1].scheduledReminders.length()").value(2))
                .andExpect(jsonPath("$.data[1].scheduledReminders[0].status").value("PENDING"))
                .andExpect(jsonPath("$.data[2].vaccinationId").value(vacc5Id))
                .andExpect(jsonPath("$.data[2].scheduledReminders.length()").value(4));
    }

    @Test
    void updateVaccination_cancelsPendingRemindersAndPreservesAlreadySentScheduleWithoutDuplicateConflict()
            throws Exception {
        TestUser customer = createTestUser("reminder.update@petcare.local", "Lan Chi", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Bông", "CAT");

        LocalDate todayVn = LocalDate.now(VN_ZONE);
        LocalDate initialDue = todayVn.plusDays(6);
        Long vaccId = createVaccination(
                customer.accessToken(), petId, "3-in-1", "VACCINE",
                todayVn.minusMonths(6), initialDue
        );

        Instant minus3At = initialDue.minusDays(3).atTime(9, 0).atZone(VN_ZONE).toInstant();
        Instant minus1At = initialDue.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant();

        // Mark -3 days reminders as SENT to simulate partial dispatch before an edit with unchanged nextDueAt
        List<Reminder> initialReminders = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccId);
        for (Reminder reminder : initialReminders) {
            if (reminder.getRemindAt().equals(minus3At)) {
                reminder.setStatus(ReminderStatus.SENT);
                reminder.setSentAt(Instant.now());
                reminderRepository.saveAndFlush(reminder);
            }
        }

        // Update note/name with the SAME nextDueAt -> must NOT fail on uq_reminders_active_schedule
        Map<String, Object> sameDueUpdate = new LinkedHashMap<>();
        sameDueUpdate.put("vaccineName", "3-in-1 Updated");
        sameDueUpdate.put("type", "VACCINE");
        sameDueUpdate.put("vaccinatedAt", todayVn.minusMonths(6).toString());
        sameDueUpdate.put("nextDueAt", initialDue.toString());
        sameDueUpdate.put("note", "Updated note");

        mockMvc.perform(put(PETS_ENDPOINT + "/" + petId + "/vaccinations/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(sameDueUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.vaccineName").value("3-in-1 Updated"));

        List<Reminder> afterSameDueUpdate = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccId);
        assertThat(afterSameDueUpdate.stream()
                .filter(r -> r.getRemindAt().equals(minus3At) && r.getStatus() == ReminderStatus.SENT)
                .count()).isEqualTo(2);
        assertThat(afterSameDueUpdate.stream()
                .filter(r -> r.getRemindAt().equals(minus1At) && r.getStatus() == ReminderStatus.CANCELLED)
                .count()).isEqualTo(2);
        assertThat(afterSameDueUpdate.stream()
                .filter(r -> r.getRemindAt().equals(minus1At) && r.getStatus() == ReminderStatus.PENDING)
                .count()).isEqualTo(2);

        // Now change nextDueAt -> cancels all PENDING reminders and schedules new ones for the new date
        LocalDate newDue = todayVn.plusDays(12);
        Map<String, Object> changedDueUpdate = new LinkedHashMap<>();
        changedDueUpdate.put("vaccineName", "3-in-1 Rescheduled");
        changedDueUpdate.put("type", "VACCINE");
        changedDueUpdate.put("vaccinatedAt", todayVn.minusMonths(6).toString());
        changedDueUpdate.put("nextDueAt", newDue.toString());

        mockMvc.perform(put(PETS_ENDPOINT + "/" + petId + "/vaccinations/" + vaccId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(changedDueUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nextDueAt").value(newDue.toString()));

        List<Reminder> afterNewDueUpdate = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccId);
        Instant newMinus3At = newDue.minusDays(3).atTime(9, 0).atZone(VN_ZONE).toInstant();
        Instant newMinus1At = newDue.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant();

        assertThat(afterNewDueUpdate.stream()
                .filter(r -> r.getStatus() == ReminderStatus.PENDING)
                .map(Reminder::getRemindAt))
                .containsExactlyInAnyOrder(newMinus3At, newMinus3At, newMinus1At, newMinus1At);
        assertThat(afterNewDueUpdate.stream()
                .filter(r -> r.getRemindAt().equals(minus1At) && r.getStatus() == ReminderStatus.PENDING)
                .count()).isZero();
    }

    @Test
    void deletePet_cancelsPendingReminders_andDispatcherCancelsIfPetSoftDeleted() throws Exception {
        TestUser customer = createTestUser("reminder.deletepet@petcare.local", "Thu Hà", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Cacao", "DOG");

        LocalDate todayVn = LocalDate.now(VN_ZONE);
        Long vaccId = createVaccination(
                customer.accessToken(), petId, "Rabies", "VACCINE",
                todayVn.minusMonths(6), todayVn.plusDays(4)
        );
        assertThat(reminderRepository.findByPetIdOrderByRemindAtAscIdAsc(petId))
                .hasSize(4)
                .extracting(Reminder::getStatus)
                .containsOnly(ReminderStatus.PENDING);

        mockMvc.perform(delete(PETS_ENDPOINT + "/" + petId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + customer.accessToken()))
                .andExpect(status().isOk());

        assertThat(reminderRepository.findByPetIdOrderByRemindAtAscIdAsc(petId))
                .hasSize(4)
                .extracting(Reminder::getStatus)
                .containsOnly(ReminderStatus.CANCELLED);

        // Even if a PENDING reminder somehow exists for a soft-deleted pet, dispatcher marks it CANCELLED
        Pet deletedPet = petRepository.findById(petId).orElseThrow();
        PetVaccination vaccination = petVaccinationRepository.findById(vaccId).orElseThrow();
        Reminder orphanedReminder = new Reminder();
        orphanedReminder.setUser(customer.user());
        orphanedReminder.setPet(deletedPet);
        orphanedReminder.setVaccination(vaccination);
        orphanedReminder.setRemindAt(todayVn.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant());
        orphanedReminder.setChannel(ReminderChannel.EMAIL);
        orphanedReminder.setStatus(ReminderStatus.PENDING);
        Reminder savedOrphan = reminderRepository.saveAndFlush(orphanedReminder);

        int sent = reminderDispatchService.processDueReminders(Instant.now());
        assertThat(sent).isZero();
        verifyNoInteractions(javaMailSender);

        Reminder reloadedOrphan = reminderRepository.findById(savedOrphan.getId()).orElseThrow();
        assertThat(reloadedOrphan.getStatus()).isEqualTo(ReminderStatus.CANCELLED);
    }

    @Test
    void processDueReminders_sendsEmailAndInAppNotification_isolatesSmtpFailure_andIsIdempotent()
            throws Exception {
        TestUser customer = createTestUser("reminder.dispatch@petcare.local", "Ngọc Trâm", UserRole.CUSTOMER);
        Long petId = createPetForCustomer(customer.accessToken(), "Mochi", "DOG");

        LocalDate todayVn = LocalDate.now(VN_ZONE);
        LocalDate dueDate = todayVn.plusDays(3);
        Long vaccAId = createVaccination(
                customer.accessToken(), petId, "Rabies Plus", "VACCINE",
                todayVn.minusMonths(12), dueDate
        );
        Long vaccBId = createVaccination(
                customer.accessToken(), petId, "Drontal Chew", "DEWORMING",
                todayVn.minusMonths(3), dueDate
        );

        // Force vaccB's IN_APP reminder to CANCELLED so we isolate vaccA (EMAIL + IN_APP) and vaccB (EMAIL failing)
        List<Reminder> vaccBReminders = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccBId);
        Instant minus3At = dueDate.minusDays(3).atTime(9, 0).atZone(VN_ZONE).toInstant();
        for (Reminder r : vaccBReminders) {
            if (r.getRemindAt().equals(minus3At) && r.getChannel() == ReminderChannel.IN_APP) {
                r.setStatus(ReminderStatus.CANCELLED);
                reminderRepository.saveAndFlush(r);
            }
        }

        // First EMAIL send succeeds, second EMAIL send throws MailSendException
        AtomicInteger emailAttempts = new AtomicInteger(0);
        doAnswer(invocation -> {
            if (emailAttempts.incrementAndGet() == 2) {
                throw new MailSendException("SMTP connection refused by Mailpit");
            }
            return null;
        }).when(javaMailSender).send(any(SimpleMailMessage.class));

        Instant dispatchNow = minus3At.plusSeconds(300);
        int sentCount = reminderDispatchService.processDueReminders(dispatchNow);

        // vaccA EMAIL (SENT) + vaccA IN_APP (SENT) = 2; vaccB EMAIL failed (FAILED); future -1d reminders stay PENDING
        assertThat(sentCount).isEqualTo(2);

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(javaMailSender, times(2)).send(mailCaptor.capture());
        SimpleMailMessage firstMail = mailCaptor.getAllValues().get(0);
        assertThat(firstMail.getTo()).containsExactly("reminder.dispatch@petcare.local");
        assertThat(firstMail.getSubject()).contains("Mochi Pet").contains("Mochi");
        assertThat(firstMail.getText())
                .contains("Mochi")
                .contains("Rabies Plus")
                .contains(dueDate.format(VN_DATE_FORMATTER))
                .contains("/pets/" + petId);

        List<Reminder> vaccAReminders = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccAId);
        assertThat(vaccAReminders.stream()
                .filter(r -> r.getRemindAt().equals(minus3At))
                .toList())
                .hasSize(2)
                .allSatisfy(r -> {
                    assertThat(r.getStatus()).isEqualTo(ReminderStatus.SENT);
                    assertThat(r.getSentAt()).isEqualTo(dispatchNow);
                    assertThat(r.getErrorMessage()).isNull();
                });

        Instant minus1At = dueDate.minusDays(1).atTime(9, 0).atZone(VN_ZONE).toInstant();
        assertThat(vaccAReminders.stream()
                .filter(r -> r.getRemindAt().equals(minus1At))
                .toList())
                .hasSize(2)
                .extracting(Reminder::getStatus)
                .containsOnly(ReminderStatus.PENDING);

        Reminder failedVaccBEmail = reminderRepository.findByVaccinationIdOrderByRemindAtAscIdAsc(vaccBId)
                .stream()
                .filter(r -> r.getRemindAt().equals(minus3At) && r.getChannel() == ReminderChannel.EMAIL)
                .findFirst()
                .orElseThrow();
        assertThat(failedVaccBEmail.getStatus()).isEqualTo(ReminderStatus.FAILED);
        assertThat(failedVaccBEmail.getSentAt()).isNull();
        assertThat(failedVaccBEmail.getErrorMessage()).contains("SMTP connection refused");

        List<Notification> notifications = notificationRepository
                .findByUserIdOrderByCreatedAtDescIdDesc(customer.user().getId(), PageRequest.of(0, 10))
                .getContent();
        assertThat(notifications).hasSize(1);
        Notification inAppNotification = notifications.get(0);
        assertThat(inAppNotification.getType()).isEqualTo(NotificationType.REMINDER);
        assertThat(inAppNotification.getLink()).isEqualTo("/pets/" + petId);
        assertThat(inAppNotification.getTitle()).contains("Mochi");
        assertThat(inAppNotification.getContent()).contains("Rabies Plus");

        // Idempotent re-run at same timestamp dispatches 0 reminders and sends no more emails
        reset(javaMailSender);
        int secondRunCount = reminderDispatchService.processDueReminders(dispatchNow);
        assertThat(secondRunCount).isZero();
        verifyNoInteractions(javaMailSender);

        // Scheduler bean runs cleanly
        reminderScheduler.dispatchDueReminders();
    }

    private Long createVaccination(
            String accessToken,
            Long petId,
            String vaccineName,
            String type,
            LocalDate vaccinatedAt,
            LocalDate nextDueAt
    ) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("vaccineName", vaccineName);
        payload.put("type", type);
        payload.put("vaccinatedAt", vaccinatedAt.toString());
        payload.put("nextDueAt", nextDueAt.toString());

        MvcResult result = mockMvc.perform(post(PETS_ENDPOINT + "/" + petId + "/vaccinations")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(payload)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("data").get("id").asLong();
    }

    private Long createPetForCustomer(String accessToken, String name, String species) throws Exception {
        MvcResult result = mockMvc.perform(post(PETS_ENDPOINT)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", name, "species", species))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("data").get("id").asLong();
    }

    private TestUser createTestUser(String email, String fullName, UserRole role) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("SecurePass123!"));
        user.setFullName(fullName);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return new TestUser(saved, jwtService.generateAccessToken(saved));
    }

    private record TestUser(User user, String accessToken) {
    }
}
