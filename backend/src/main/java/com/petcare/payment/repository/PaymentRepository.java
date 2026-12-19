package com.petcare.payment.repository;

import com.petcare.payment.domain.Payment;
import com.petcare.payment.domain.PaymentStatus;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link Payment} with pessimistic locking for idempotent callbacks.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByTxnRef(String txnRef);

    @Query("SELECT p.order.id FROM Payment p WHERE p.txnRef = :txnRef")
    Optional<Long> findOrderIdByTxnRef(@Param("txnRef") String txnRef);

    @Query("SELECT p.order.id FROM Payment p WHERE p.id = :id")
    Optional<Long> findOrderIdById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.txnRef = :txnRef")
    Optional<Payment> findByTxnRefForUpdate(@Param("txnRef") String txnRef);

    List<Payment> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<Payment> findByOrderIdInOrderByCreatedAtDesc(Collection<Long> orderIds);

    Optional<Payment> findByOrderIdAndStatus(Long orderId, PaymentStatus status);
}
