package com.petcare.user.repository;

import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link User}.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleAndStatus(UserRole role, UserStatus status);

    List<User> findByRoleInAndStatus(Collection<UserRole> roles, UserStatus status);

    @Query("""
            SELECT u FROM User u
            WHERE (:role IS NULL OR u.role = :role)
              AND (:status IS NULL OR u.status = :status)
            """)
    Page<User> findByFilters(
            @Param("role") UserRole role,
            @Param("status") UserStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND u.status = :status
              AND (
                  (u.phone IS NOT NULL AND LOWER(u.phone) LIKE :pattern ESCAPE '!')
                  OR LOWER(u.fullName) LIKE :pattern ESCAPE '!'
                  OR LOWER(u.email) LIKE :pattern ESCAPE '!'
              )
            ORDER BY CASE WHEN u.phone IS NOT NULL AND LOWER(u.phone) LIKE :pattern ESCAPE '!' THEN 0 ELSE 1 END,
                     u.fullName ASC,
                     u.id ASC
            """)
    List<User> searchActiveCustomersForPos(
            @Param("role") UserRole role,
            @Param("status") UserStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );
}
