package com.petcare.pet.repository;

import com.petcare.pet.domain.Reminder;
import com.petcare.pet.domain.ReminderChannel;
import com.petcare.pet.domain.ReminderStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for scheduled {@link Reminder} records.
 */
public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    @EntityGraph(attributePaths = {"user", "pet", "vaccination"})
    List<Reminder> findByStatusAndRemindAtLessThanEqualOrderByIdAsc(ReminderStatus status, Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reminder r JOIN FETCH r.user JOIN FETCH r.pet JOIN FETCH r.vaccination WHERE r.id = :id")
    Optional<Reminder> findByIdForUpdateWithDetails(@Param("id") Long id);

    List<Reminder> findByVaccinationIdOrderByRemindAtAscIdAsc(Long vaccinationId);

    List<Reminder> findByPetIdOrderByRemindAtAscIdAsc(Long petId);

    List<Reminder> findByPetIdInOrderByRemindAtAscIdAsc(Collection<Long> petIds);

    boolean existsByVaccinationIdAndRemindAtAndChannelAndStatusIn(
            Long vaccinationId,
            Instant remindAt,
            ReminderChannel channel,
            Collection<ReminderStatus> statuses
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reminder r
            SET r.status = com.petcare.pet.domain.ReminderStatus.CANCELLED
            WHERE r.vaccination.id = :vaccinationId
              AND r.status = com.petcare.pet.domain.ReminderStatus.PENDING
            """)
    int cancelPendingByVaccinationId(@Param("vaccinationId") Long vaccinationId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Reminder r
            SET r.status = com.petcare.pet.domain.ReminderStatus.CANCELLED
            WHERE r.pet.id = :petId
              AND r.status = com.petcare.pet.domain.ReminderStatus.PENDING
            """)
    int cancelPendingByPetId(@Param("petId") Long petId);
}
