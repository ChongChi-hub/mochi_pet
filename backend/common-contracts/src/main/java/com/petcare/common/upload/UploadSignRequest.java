package com.petcare.common.upload;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Locale;

/**
 * Request payload for generating a Cloudinary signed direct-upload signature.
 */
public record UploadSignRequest(
        @NotBlank(message = "Vui lòng chọn thư mục tải ảnh")
        @Pattern(
                regexp = "^(pets|vaccinations|profiles|avatars|products|progress)$",
                message = "Thư mục tải ảnh không hợp lệ (chỉ hỗ trợ: pets, vaccinations, profiles, avatars, products, progress)"
        )
        String folder,

        @NotBlank(message = "Vui lòng cung cấp định dạng ảnh")
        @Pattern(
                regexp = "^(image/jpeg|image/png|image/webp)$",
                message = "Định dạng ảnh phải là JPEG, PNG hoặc WebP"
        )
        String contentType,

        @NotNull(message = "Vui lòng cung cấp dung lượng ảnh")
        @Min(value = 1, message = "Dung lượng ảnh phải lớn hơn 0 byte")
        @Max(value = 5_242_880L, message = "Dung lượng ảnh tối đa là 5MB")
        Long fileSizeBytes
) {
    public UploadSignRequest {
        folder = folder == null ? null : folder.trim();
        contentType = contentType == null ? null : contentType.trim().toLowerCase(Locale.ROOT);
    }
}
