package com.petcare.order.repository;

import com.petcare.order.domain.Order;
import com.petcare.order.domain.OrderStatus;
import com.petcare.order.domain.PaymentMethod;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Spring Data JPA repository for {@link Order} with customer, expiration, and admin query support.
 */
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByCode(String code);

    Optional<Order> findByCodeAndUserId(String code, Long userId);

    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, OrderStatus status, Pageable pageable);

    List<Order> findByStatusAndPaymentMethodAndCreatedAtBefore(
            OrderStatus status,
            PaymentMethod paymentMethod,
            Instant cutoff
    );
}
