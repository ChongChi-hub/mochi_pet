package com.petcare.catalog.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Customer rating and optional comment submission for a catalog product.
 */
public record CreateProductReviewRequest(
        @NotNull(message = "Vui lòng chọn số sao đánh giá (1 đến 5 sao).")
        @Min(value = 1, message = "Số sao đánh giá tối thiểu là 1 sao.")
        @Max(value = 5, message = "Số sao đánh giá tối đa là 5 sao.")
        Integer rating,
        @Size(max = 1000, message = "Nội dung đánh giá tối đa 1000 ký tự.")
        String comment
) {
}
