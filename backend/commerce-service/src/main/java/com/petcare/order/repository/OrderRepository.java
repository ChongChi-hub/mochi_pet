package com.petcare.order.repository;

import com.petcare.order.domain.Order;
import com.petcare.common.domain.OrderStatus;
import com.petcare.common.domain.PaymentMethod;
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
 * Spring Data JPA repository for {@link Order} with customer, expiration, and admin query support.
 */
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByCode(String code);

    Optional<Order> findByCodeAndUserId(String code, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.code = :code")
    Optional<Order> findByCodeForUpdate(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.code = :code AND o.userId = :userId")
    Optional<Order> findByCodeAndUserIdForUpdate(@Param("code") String code, @Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status, Pageable pageable);

    Page<Order> findByUserIdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatusOrderByCreatedAtDescIdDesc(Long userId, OrderStatus status, Pageable pageable);

    List<Order> findByStatusAndPaymentMethodAndCreatedAtBefore(
            OrderStatus status,
            PaymentMethod paymentMethod,
            Instant cutoff
    );

    long countByStatusIn(Collection<OrderStatus> statuses);

    long countByStatusAndShipperIdIsNull(OrderStatus status);

    long countByStatusAndShipperId(OrderStatus status, Long shipperId);

    boolean existsByCodeAndUserId(String code, Long userId);
}
