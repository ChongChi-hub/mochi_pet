package com.petcare.catalog.repository;

import com.petcare.catalog.dto.InventoryItemResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Dynamic JPQL repository for admin/sales inventory listing with low-stock and text filtering.
 */
@Repository
public class InventorySearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Page<InventoryItemResponse> searchInventory(
            Integer lowStockThreshold,
            String query,
            Pageable pageable
    ) {
        StringBuilder whereClause = new StringBuilder("WHERE p.deletedAt IS NULL");
        Map<String, Object> params = new LinkedHashMap<>();

        if (lowStockThreshold != null) {
            whereClause.append(" AND v.stockQty <= :lowStockThreshold");
            params.put("lowStockThreshold", lowStockThreshold);
        }

        if (query != null) {
            String escaped = escapeLike(query.toLowerCase(Locale.ROOT));
            whereClause.append(
                    " AND ("
                            + "LOWER(v.sku) LIKE :likePattern ESCAPE '!'"
                            + " OR LOWER(v.name) LIKE :likePattern ESCAPE '!'"
                            + " OR LOWER(p.name) LIKE :likePattern ESCAPE '!'"
                            + ")"
            );
            params.put("likePattern", "%" + escaped + "%");
        }

        String countJpql = "SELECT COUNT(v.id) FROM ProductVariant v JOIN v.product p " + whereClause;
        TypedQuery<Long> countQuery = entityManager.createQuery(countJpql, Long.class);
        bindParams(countQuery, params);
        long total = countQuery.getSingleResult();
        if (total == 0L) {
            return Page.empty(pageable);
        }

        String selectJpql = "SELECT new com.petcare.catalog.dto.InventoryItemResponse("
                + "v.id, v.sku, v.name, p.id, p.name, p.status, v.price, v.stockQty) "
                + "FROM ProductVariant v JOIN v.product p "
                + whereClause
                + " ORDER BY v.stockQty ASC, v.id ASC";
        TypedQuery<InventoryItemResponse> dataQuery = entityManager.createQuery(selectJpql, InventoryItemResponse.class);
        bindParams(dataQuery, params);
        dataQuery.setFirstResult((int) pageable.getOffset());
        dataQuery.setMaxResults(pageable.getPageSize());

        return new PageImpl<>(dataQuery.getResultList(), pageable, total);
    }

    private void bindParams(Query query, Map<String, Object> params) {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }
    }

    private String escapeLike(String value) {
        return value
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
