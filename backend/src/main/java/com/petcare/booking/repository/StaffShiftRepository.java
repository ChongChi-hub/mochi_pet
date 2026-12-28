package com.petcare.booking.repository;

import com.petcare.booking.domain.StaffShift;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link StaffShift}.
 */
public interface StaffShiftRepository extends JpaRepository<StaffShift, Long> {

    List<StaffShift> findByStaffIdOrderByDayOfWeekAsc(Long staffId);

    List<StaffShift> findByDayOfWeekOrderByStaffIdAsc(Short dayOfWeek);

    List<StaffShift> findByDayOfWeekAndStaffIdInOrderByStaffIdAsc(Short dayOfWeek, Collection<Long> staffIds);

    void deleteByStaffId(Long staffId);
}
