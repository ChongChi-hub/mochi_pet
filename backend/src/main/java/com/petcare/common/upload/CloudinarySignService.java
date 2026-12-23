package com.petcare.common.upload;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Service;

/**
 * Generates Cloudinary SHA-1 direct-upload signatures without exposing {@code apiSecret}.
 */
@Service
@EnableConfigurationProperties(CloudinaryProperties.class)
public class CloudinarySignService {

    private static final HexFormat HEX_FORMAT = HexFormat.of();
    private static final String UPLOAD_URL_TEMPLATE = "https://api.cloudinary.com/v1_1/%s/image/upload";

    private final CloudinaryProperties properties;
    private final Clock clock;

    @Autowired
    public CloudinarySignService(CloudinaryProperties properties) {
        this(properties, Clock.systemUTC());
    }

    CloudinarySignService(CloudinaryProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Generates signed direct-upload parameters for the requested target folder.
     */
    public UploadSignResponse sign(UploadSignRequest request) {
        String cloudName = requireConfigured(properties.getCloudName(), "cloudName");
        String apiKey = requireConfigured(properties.getApiKey(), "apiKey");
        String apiSecret = requireConfigured(properties.getApiSecret(), "apiSecret");

        String fullFolder = resolveFullFolder(request.folder());
        long timestamp = clock.instant().getEpochSecond();
        String payload = "asset_folder=" + fullFolder + "&timestamp=" + timestamp + apiSecret;
        String signature = sha1Hex(payload);

        return new UploadSignResponse(
                cloudName,
                apiKey,
                timestamp,
                signature,
                fullFolder,
                UPLOAD_URL_TEMPLATE.formatted(cloudName)
        );
    }

    private String resolveFullFolder(String folder) {
        String prefix = properties.getUploadFolderPrefix();
        if (prefix == null) {
            return folder;
        }
        String normalizedPrefix = prefix.trim().replaceAll("^/+|/+$", "");
        return normalizedPrefix.isEmpty() ? folder : normalizedPrefix + "/" + folder;
    }

    private String requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new AppException(
                    ErrorCode.INTERNAL_ERROR,
                    "Cấu hình Cloudinary chưa đầy đủ: thiếu " + propertyName
            );
        }
        return value.trim();
    }

    private String sha1Hex(String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            return HEX_FORMAT.formatHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Thuật toán mã hóa SHA-1 không khả dụng");
        }
    }
}
