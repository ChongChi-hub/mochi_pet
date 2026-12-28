package com.petcare.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Admin/Sales payload for creating or updating a catalog category.
 */
public record AdminCategoryRequest(
        Long parentId,

        @NotBlank(message = "Tên danh mục không được để trống")
        @Size(max = 120, message = "Tên danh mục không được vượt quá 120 ký tự")
        String name,

        @NotBlank(message = "Đường dẫn (slug) danh mục không được để trống")
        @Size(max = 150, message = "Đường dẫn (slug) danh mục không được vượt quá 150 ký tự")
        String slug
) {
}
