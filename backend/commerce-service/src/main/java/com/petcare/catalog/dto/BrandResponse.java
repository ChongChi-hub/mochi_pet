package com.petcare.catalog.dto;

import com.petcare.catalog.domain.Brand;

/**
 * Public brand representation returned by {@code GET /api/v1/brands}.
 */
public record BrandResponse(
        Long id,
        String name,
        String logoUrl
) {
    public static BrandResponse from(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getLogoUrl());
    }
}
