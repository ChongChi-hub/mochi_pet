package com.petcare.common.upload;

/**
 * Signed direct-upload parameters returned to clients for uploading images directly to Cloudinary.
 */
public record UploadSignResponse(
        String cloudName,
        String apiKey,
        long timestamp,
        String signature,
        String folder,
        String uploadUrl
) {
}
