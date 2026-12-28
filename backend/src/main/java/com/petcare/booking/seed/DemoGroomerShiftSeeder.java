package com.petcare.booking.seed;

import com.petcare.booking.domain.StaffShift;
import com.petcare.booking.repository.StaffShiftRepository;
import com.petcare.common.domain.UserRole;
import com.petcare.common.port.IdentityPort;
import com.petcare.common.port.IdentityPort.UserSnapshot;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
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

    private final IdentityPort identityPort;
    private final StaffShiftRepository staffShiftRepository;
    private final String defaultPassword;

    public DemoGroomerShiftSeeder(
            IdentityPort identityPort,
            StaffShiftRepository staffShiftRepository,
            @Value("${app.admin.password:}") String defaultPassword
    ) {
        this.identityPort = identityPort;
        this.staffShiftRepository = staffShiftRepository;
        this.defaultPassword = defaultPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (SeedGroomer spec : DEMO_GROOMERS) {
            UserSnapshot groomer = identityPort.ensureGroomerAccount(
                    spec.email(),
                    spec.fullName(),
                    spec.phone(),
                    defaultPassword
            );
            ensureWeeklyShiftsExist(groomer.id());
        }
    }

    private void ensureWeeklyShiftsExist(Long groomerId) {
        if (!staffShiftRepository.findByStaffIdOrderByDayOfWeekAsc(groomerId).isEmpty()) {
            return;
        }
        for (short day = 1; day <= 7; day++) {
            StaffShift shift = new StaffShift();
            shift.setStaffId(groomerId);
            shift.setDayOfWeek(day);
            shift.setStartTime(SHIFT_START);
            shift.setEndTime(SHIFT_END);
            staffShiftRepository.save(shift);
        }
        log.info("Seeded Mon-Sun shifts (09:00-18:00) for groomerId={}", groomerId);
    }

    private record SeedGroomer(String email, String fullName, String phone) {
    }
}
