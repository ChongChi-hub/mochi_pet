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
        @NotBlank(message = "Folder is required")
        @Pattern(
                regexp = "^(pets|vaccinations|avatars|products|progress)$",
                message = "Folder must be one of: pets, vaccinations, avatars, products, progress"
        )
        String folder,

        @NotBlank(message = "Content type is required")
        @Pattern(
                regexp = "^(image/jpeg|image/png|image/webp)$",
                message = "Content type must be image/jpeg, image/png, or image/webp"
        )
        String contentType,

        @NotNull(message = "File size is required")
        @Min(value = 1, message = "File size must be at least 1 byte")
        @Max(value = 5_242_880L, message = "File size must not exceed 5242880 bytes")
        Long fileSizeBytes
) {
    public UploadSignRequest {
        folder = folder == null ? null : folder.trim();
        contentType = contentType == null ? null : contentType.trim().toLowerCase(Locale.ROOT);
    }
}
