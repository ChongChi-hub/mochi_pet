package com.petcare.catalog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Admin reply payload for responding to a customer product review.
 */
public record AdminReplyReviewRequest(
        @NotBlank(message = "Vui lòng nhập nội dung phản hồi.")
        @Size(max = 1000, message = "Nội dung phản hồi tối đa 1000 ký tự.")
        String reply
) {
}
