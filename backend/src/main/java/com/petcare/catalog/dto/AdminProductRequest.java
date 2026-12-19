package com.petcare.catalog.dto;

import com.petcare.catalog.domain.ProductStatus;
import com.petcare.catalog.domain.TargetAgeGroup;
import com.petcare.catalog.domain.TargetSpecies;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Admin/Sales payload for creating or updating a catalog product.
 */
public record AdminProductRequest(
        @NotNull(message = "Category ID is required")
        Long categoryId,

        Long brandId,

        @NotBlank(message = "Product name is required")
        @Size(max = 200, message = "Product name must not exceed 200 characters")
        String name,

        @NotBlank(message = "Product slug is required")
        @Size(max = 220, message = "Product slug must not exceed 220 characters")
        String slug,

        String description,

        @NotNull(message = "Target species is required")
        TargetSpecies targetSpecies,

        @NotNull(message = "Target age group is required")
        TargetAgeGroup targetAgeGroup,

        Boolean isConsumable,

        List<String> allergenTags,

        String ingredients,

        ProductStatus status
) {
}
