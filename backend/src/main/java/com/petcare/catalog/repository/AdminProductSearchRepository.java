package com.petcare.catalog.repository;

import com.petcare.catalog.domain.ProductStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Custom PostgreSQL native query repository for admin/sales catalog listing across ACTIVE and HIDDEN products.
 */
@Repository
public class AdminProductSearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Page<Long> searchAdminProductIds(ProductStatus status, String query, Pageable pageable) {
        StringBuilder whereClause = new StringBuilder("WHERE p.deleted_at IS NULL");
        Map<String, Object> params = new LinkedHashMap<>();

        if (status != null) {
            whereClause.append(" AND p.status = :status");
            params.put("status", status.name());
        }

        if (query != null) {
            String escaped = escapeLike(query.toLowerCase(Locale.ROOT));
            whereClause.append(
                    " AND ("
                            + "to_tsvector('simple', coalesce(p.name, '') || ' ' || coalesce(p.description, ''))"
                            + " @@ plainto_tsquery('simple', :searchQuery)"
                            + " OR LOWER(p.name) LIKE :likePattern ESCAPE '\\'"
                            + " OR LOWER(p.slug) LIKE :likePattern ESCAPE '\\'"
                            + " OR EXISTS ("
                            + "     SELECT 1 FROM product_variants pv"
                            + "     WHERE pv.product_id = p.id AND LOWER(pv.sku) LIKE :likePattern ESCAPE '\\'"
                            + " )"
                            + ")"
            );
            params.put("searchQuery", query);
            params.put("likePattern", "%" + escaped + "%");
        }

        String countSql = "SELECT COUNT(*) FROM products p " + whereClause;
        Query countQuery = entityManager.createNativeQuery(countSql);
        bindParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        if (total == 0L) {
            return Page.empty(pageable);
        }

        String idSql = "SELECT p.id FROM products p " + whereClause
                + " ORDER BY p.created_at DESC, p.id DESC LIMIT :limit OFFSET :offset";
        Query idQuery = entityManager.createNativeQuery(idSql);
        bindParams(idQuery, params);
        idQuery.setParameter("limit", pageable.getPageSize());
        idQuery.setParameter("offset", pageable.getOffset());

        @SuppressWarnings("unchecked")
        List<Object> rawIds = idQuery.getResultList();
        List<Long> ids = rawIds.stream()
                .map(row -> ((Number) row).longValue())
                .toList();

        return new PageImpl<>(ids, pageable, total);
    }

    private void bindParams(Query query, Map<String, Object> params) {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }
    }

    private String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
