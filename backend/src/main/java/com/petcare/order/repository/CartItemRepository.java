package com.petcare.order.repository;

import com.petcare.order.domain.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data JPA repository for {@link CartItem}.
 */
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByCartIdOrderByIdAsc(Long cartId);

    @Query("""
            SELECT ci FROM CartItem ci
            JOIN FETCH ci.variant v
            JOIN FETCH v.product p
            WHERE ci.cart.id = :cartId
            ORDER BY ci.id ASC
            """)
    List<CartItem> findWithVariantAndProductByCartIdOrderByIdAsc(@Param("cartId") Long cartId);

    Optional<CartItem> findByCartIdAndVariantId(Long cartId, Long variantId);

    Optional<CartItem> findByIdAndCartUserId(Long id, Long userId);

    void deleteByCartId(Long cartId);
}
