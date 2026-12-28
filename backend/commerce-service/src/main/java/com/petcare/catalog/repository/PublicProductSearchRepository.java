package com.petcare.catalog.repository;

import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

/**
 * Custom PostgreSQL native query repository for public catalog product filtering,
 * full-text search, allergen exclusion, and sorting without N+1 queries.
 */
@Repository
public class PublicProductSearchRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public Page<Long> searchActiveProductIds(SearchCriteria criteria, Pageable pageable) {
        if (criteria.categoryIds() != null && criteria.categoryIds().isEmpty()) {
            return Page.empty(pageable);
        }

        StringBuilder whereClause = new StringBuilder("WHERE p.status = 'ACTIVE' AND p.deleted_at IS NULL");
        Map<String, Object> params = new LinkedHashMap<>();

        if (criteria.query() != null) {
            whereClause.append(
                    " AND to_tsvector('simple', coalesce(p.name, '') || ' ' || coalesce(p.description, ''))"
                            + " @@ plainto_tsquery('simple', :searchQuery)"
            );
            params.put("searchQuery", criteria.query());
        }

        if (criteria.categoryIds() != null) {
            whereClause.append(" AND p.category_id IN (:categoryIds)");
            params.put("categoryIds", criteria.categoryIds());
        }

        if (criteria.brandId() != null) {
            whereClause.append(" AND p.brand_id = :brandId");
            params.put("brandId", criteria.brandId());
        }

        if (criteria.species() != null) {
            List<String> speciesValues = criteria.species() == TargetSpecies.ALL
                    ? List.of(TargetSpecies.ALL.name())
                    : List.of(criteria.species().name(), TargetSpecies.ALL.name());
            whereClause.append(" AND p.target_species IN (:speciesValues)");
            params.put("speciesValues", speciesValues);
        }

        if (criteria.ageGroup() != null) {
            List<String> ageGroupValues = criteria.ageGroup() == TargetAgeGroup.ALL
                    ? List.of(TargetAgeGroup.ALL.name())
                    : List.of(criteria.ageGroup().name(), TargetAgeGroup.ALL.name());
            whereClause.append(" AND p.target_age_group IN (:ageGroupValues)");
            params.put("ageGroupValues", ageGroupValues);
        }

        if (criteria.minPrice() != null || criteria.maxPrice() != null) {
            whereClause.append(" AND EXISTS (SELECT 1 FROM product_variants pv WHERE pv.product_id = p.id");
            if (criteria.minPrice() != null) {
                whereClause.append(" AND pv.price >= :minPrice");
                params.put("minPrice", criteria.minPrice());
            }
            if (criteria.maxPrice() != null) {
                whereClause.append(" AND pv.price <= :maxPrice");
                params.put("maxPrice", criteria.maxPrice());
            }
            whereClause.append(")");
        }

        if (criteria.excludedAllergens() != null && !criteria.excludedAllergens().isEmpty()) {
            whereClause.append(
                    " AND (p.is_consumable = FALSE"
                            + " OR NOT (p.allergen_tags && string_to_array(:excludedAllergensCsv, ',')))"
            );
            params.put("excludedAllergensCsv", String.join(",", criteria.excludedAllergens()));
        }

        String countSql = "SELECT COUNT(*) FROM products p " + whereClause;
        Query countQuery = entityManager.createNativeQuery(countSql);
        bindParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        if (total == 0L) {
            return Page.empty(pageable);
        }

        String orderByClause = resolveOrderByClause(criteria.sort());
        String idSql = "SELECT p.id FROM products p " + whereClause + " " + orderByClause + " LIMIT :limit OFFSET :offset";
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

    private String resolveOrderByClause(String sort) {
        return switch (sort) {
            case "price_asc" -> "ORDER BY (SELECT MIN(pv.price) FROM product_variants pv WHERE pv.product_id = p.id)"
                    + " ASC NULLS LAST, p.id DESC";
            case "price_desc" -> "ORDER BY (SELECT MIN(pv.price) FROM product_variants pv WHERE pv.product_id = p.id)"
                    + " DESC NULLS LAST, p.id DESC";
            case "name_asc" -> "ORDER BY p.name ASC, p.id DESC";
            default -> "ORDER BY p.created_at DESC, p.id DESC";
        };
    }

    public record SearchCriteria(
            String query,
            List<Long> categoryIds,
            Long brandId,
            TargetSpecies species,
            TargetAgeGroup ageGroup,
            Long minPrice,
            Long maxPrice,
            List<String> excludedAllergens,
            String sort
    ) {
    }
}
