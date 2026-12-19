package com.petcare.catalog.dto;

import java.util.List;

/**
 * Public hierarchical category node returned by {@code GET /api/v1/categories}.
 */
public record CategoryResponse(
        Long id,
        String name,
        String slug,
        Long parentId,
        List<CategoryResponse> children
) {
}
