package com.petcare.auth.repository;

import com.petcare.auth.domain.RegistrationOtp;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link RegistrationOtp}.
 */
public interface RegistrationOtpRepository extends JpaRepository<RegistrationOtp, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RegistrationOtp> findTopByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc(String email);

    Optional<RegistrationOtp> findFirstByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc(String email);

    default Optional<RegistrationOtp> findLatestActiveByEmailForUpdate(String normalizedEmail) {
        return findTopByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDescIdDesc(normalizedEmail);
    }

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE RegistrationOtp r
            SET r.consumedAt = :consumedAt
            WHERE LOWER(r.email) = LOWER(:email) AND r.consumedAt IS NULL
            """)
    int consumeAllActiveByEmail(@Param("email") String email, @Param("consumedAt") Instant consumedAt);
}
