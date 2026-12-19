package com.petcare.booking.seed;

import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.user.domain.User;
import com.petcare.user.domain.UserRole;
import com.petcare.user.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent dev-only startup seeder creating 2 demo {@link UserRole#GROOMER} accounts and Mon-Sun shifts.
 */
@Component
@Profile("dev")
public class DemoGroomerShiftSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoGroomerShiftSeeder.class);

    private static final LocalTime SHIFT_START = LocalTime.of(9, 0);
    private static final LocalTime SHIFT_END = LocalTime.of(18, 0);

    private static final List<SeedGroomer> DEMO_GROOMERS = List.of(
            new SeedGroomer("groomer1@mochipet.local", "Linh Mochi (Groomer)", "0908111222"),
            new SeedGroomer("groomer2@mochipet.local", "Minh Tuyết (Groomer)", "0908333444")
    );

    private final UserRepository userRepository;
    private final StaffShiftRepository staffShiftRepository;
    private final PasswordEncoder passwordEncoder;
    private final String defaultPassword;

    public DemoGroomerShiftSeeder(
            UserRepository userRepository,
            StaffShiftRepository staffShiftRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.password:}") String defaultPassword
    ) {
        this.userRepository = userRepository;
        this.staffShiftRepository = staffShiftRepository;
        this.passwordEncoder = passwordEncoder;
        this.defaultPassword = defaultPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (SeedGroomer spec : DEMO_GROOMERS) {
            User groomer = ensureGroomerExists(spec);
            ensureWeeklyShiftsExist(groomer);
        }
    }

    private User ensureGroomerExists(SeedGroomer spec) {
        String normalizedEmail = spec.email().trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> {
                    if (defaultPassword == null || defaultPassword.isBlank()) {
                        throw new IllegalStateException(
                                "app.admin.password must be configured to seed demo groomer accounts"
                        );
                    }
                    User groomer = new User();
                    groomer.setEmail(normalizedEmail);
                    groomer.setPasswordHash(passwordEncoder.encode(defaultPassword));
                    groomer.setFullName(spec.fullName());
                    groomer.setPhone(spec.phone());
                    groomer.setRole(UserRole.GROOMER);
                    groomer.setStatus(UserStatus.ACTIVE);
                    User saved = userRepository.save(groomer);
                    log.info("Seeded dev groomer account email={}", normalizedEmail);
                    return saved;
                });
    }

    private void ensureWeeklyShiftsExist(User groomer) {
        if (!staffShiftRepository.findByStaffIdOrderByDayOfWeekAsc(groomer.getId()).isEmpty()) {
            return;
        }
        for (short day = 1; day <= 7; day++) {
            StaffShift shift = new StaffShift();
            shift.setStaff(groomer);
            shift.setDayOfWeek(day);
            shift.setStartTime(SHIFT_START);
            shift.setEndTime(SHIFT_END);
            staffShiftRepository.save(shift);
        }
        log.info("Seeded Mon-Sun shifts (09:00-18:00) for groomerId={}", groomer.getId());
    }

    private record SeedGroomer(String email, String fullName, String phone) {
    }
}
