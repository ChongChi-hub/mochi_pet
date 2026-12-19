package com.petcare.booking.repository;

import com.petcare.booking.domain.StaffShift;
import com.petcare.user.domain.UserStatus;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link StaffShift}.
 */
public interface StaffShiftRepository extends JpaRepository<StaffShift, Long> {

    List<StaffShift> findByStaffIdOrderByDayOfWeekAsc(Long staffId);

    @EntityGraph(attributePaths = "staff")
    List<StaffShift> findByDayOfWeekAndStaffStatusOrderByStaffIdAsc(Short dayOfWeek, UserStatus status);

    void deleteByStaffId(Long staffId);
}
