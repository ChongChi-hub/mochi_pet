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
        @NotNull(message = "Danh mục sản phẩm không được để trống")
        Long categoryId,

        Long brandId,

        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 200, message = "Tên sản phẩm không được vượt quá 200 ký tự")
        String name,

        @NotBlank(message = "Đường dẫn (slug) sản phẩm không được để trống")
        @Size(max = 220, message = "Đường dẫn (slug) sản phẩm không được vượt quá 220 ký tự")
        String slug,

        String description,

        @NotNull(message = "Loài thú cưng phù hợp không được để trống")
        TargetSpecies targetSpecies,

        @NotNull(message = "Độ tuổi phù hợp không được để trống")
        TargetAgeGroup targetAgeGroup,

        Boolean isConsumable,

        List<String> allergenTags,

        String ingredients,

        ProductStatus status
) {
}
