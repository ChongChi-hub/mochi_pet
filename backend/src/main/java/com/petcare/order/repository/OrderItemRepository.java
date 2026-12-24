package com.petcare.order.repository;

import com.petcare.order.domain.OrderItem;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link OrderItem}.
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    List<OrderItem> findByOrderIdOrderByIdAsc(Long orderId);

    List<OrderItem> findByOrderIdInOrderByIdAsc(Collection<Long> orderIds);

    @Query("""
            SELECT COUNT(oi.id) > 0
            FROM OrderItem oi
            WHERE oi.variant.product.id = :productId
              AND oi.order.user.id = :customerId
              AND oi.order.status = com.petcare.order.domain.OrderStatus.COMPLETED
            """)
    boolean existsCompletedPurchase(@Param("productId") Long productId, @Param("customerId") Long customerId);
}
