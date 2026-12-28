package com.petcare.voucher.repository;

import com.petcare.voucher.domain.Voucher;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Voucher} with pessimistic locking for concurrent redemption.
 */
public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    List<Voucher> findAllByOrderByCreatedAtDescIdDesc();

    @Query("SELECT v FROM Voucher v WHERE UPPER(v.code) = UPPER(:code)")
    Optional<Voucher> findByCodeIgnoreCase(@Param("code") String code);

    @Query("SELECT COUNT(v) > 0 FROM Voucher v WHERE UPPER(v.code) = UPPER(:code)")
    boolean existsByCodeIgnoreCase(@Param("code") String code);

    @Query("SELECT COUNT(v) > 0 FROM Voucher v WHERE UPPER(v.code) = UPPER(:code) AND v.id <> :id")
    boolean existsByCodeIgnoreCaseAndIdNot(@Param("code") String code, @Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Voucher v WHERE UPPER(v.code) = UPPER(:code)")
    Optional<Voucher> findByCodeIgnoreCaseForUpdate(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT v FROM Voucher v WHERE v.id = :id")
    Optional<Voucher> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            SELECT v FROM Voucher v
            WHERE v.isActive = true
              AND v.usedCount < v.usageLimit
              AND v.startsAt <= :now
              AND v.endsAt >= :now
            ORDER BY v.endsAt ASC, v.id ASC
            """)
    List<Voucher> findAvailableVouchers(@Param("now") Instant now);
}
