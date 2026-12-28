package com.petcare.booking.repository;

import com.petcare.booking.domain.Booking;
import com.petcare.common.domain.BookingStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Booking} with locking, overlap, and staff/customer queries.
 */
public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    Optional<Booking> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.code = :code")
    Optional<Booking> findByCodeForUpdate(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") Long id);

    Optional<Booking> findByCodeAndCustomerId(String code, Long customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Booking b WHERE b.code = :code AND b.customerId = :customerId")
    Optional<Booking> findByCodeAndCustomerIdForUpdate(@Param("code") String code, @Param("customerId") Long customerId);

    boolean existsByCodeAndCustomerId(String code, Long customerId);

    Page<Booking> findByCustomerIdOrderByStartTimeDescIdDesc(Long customerId, Pageable pageable);

    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, Instant cutoff);

    List<Booking> findByStatusAndHoldExpiresAtBeforeOrderByIdAsc(BookingStatus status, Instant cutoff);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.groomerId = :groomerId
              AND b.status IN (
                  com.petcare.common.domain.BookingStatus.PENDING_DEPOSIT,
                  com.petcare.common.domain.BookingStatus.CONFIRMED,
                  com.petcare.common.domain.BookingStatus.CHECKED_IN,
                  com.petcare.common.domain.BookingStatus.IN_PROGRESS
              )
              AND b.startTime < :windowEnd
              AND b.endTime > :windowStart
            ORDER BY b.startTime ASC
            """)
    List<Booking> findActiveOverlappingByGroomerAndWindow(
            @Param("groomerId") Long groomerId,
            @Param("windowStart") Instant windowStart,
            @Param("windowEnd") Instant windowEnd
    );

    @Query("""
            SELECT b FROM Booking b
            WHERE b.groomerId IN :groomerIds
              AND b.status IN (
                  com.petcare.common.domain.BookingStatus.PENDING_DEPOSIT,
                  com.petcare.common.domain.BookingStatus.CONFIRMED,
                  com.petcare.common.domain.BookingStatus.CHECKED_IN,
                  com.petcare.common.domain.BookingStatus.IN_PROGRESS
              )
              AND b.startTime < :windowEnd
              AND b.endTime > :windowStart
            ORDER BY b.startTime ASC
            """)
    List<Booking> findActiveOverlappingForGroomersInWindow(
            @Param("groomerIds") Collection<Long> groomerIds,
            @Param("windowStart") Instant windowStart,
            @Param("windowEnd") Instant windowEnd
    );

    boolean existsByPetIdAndGroomerId(Long petId, Long groomerId);

    boolean existsByPetId(Long petId);

    boolean existsByServiceId(Long serviceId);

    List<Booking> findByGroomerIdAndStartTimeBetweenOrderByStartTimeAsc(Long groomerId, Instant start, Instant end);

    long countByStatusIn(Collection<BookingStatus> statuses);

    long countByGroomerIdAndStatusIn(Long groomerId, Collection<BookingStatus> statuses);
}
