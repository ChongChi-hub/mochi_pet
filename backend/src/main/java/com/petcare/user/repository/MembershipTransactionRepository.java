package com.petcare.user.repository;

import com.petcare.common.domain.MembershipSourceType;
import com.petcare.user.domain.MembershipTransaction;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link MembershipTransaction}.
 */
public interface MembershipTransactionRepository extends JpaRepository<MembershipTransaction, Long> {

    boolean existsBySourceTypeAndSourceId(MembershipSourceType sourceType, Long sourceId);

    List<MembershipTransaction> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);
}
