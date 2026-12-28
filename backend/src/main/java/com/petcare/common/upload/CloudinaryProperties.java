package com.petcare.common.upload;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized Cloudinary upload configuration bound from {@code app.cloudinary.*}.
 */
@ConfigurationProperties(prefix = "app.cloudinary")
public class CloudinaryProperties {

    private String cloudName;
    private String apiKey;
    private String apiSecret;
    private String uploadFolderPrefix = "mochi-pet";

    public String getCloudName() {
        return cloudName;
    }

    public void setCloudName(String cloudName) {
        this.cloudName = cloudName;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getApiSecret() {
        return apiSecret;
    }

    public void setApiSecret(String apiSecret) {
        this.apiSecret = apiSecret;
    }

    public String getUploadFolderPrefix() {
        return uploadFolderPrefix;
    }

    public void setUploadFolderPrefix(String uploadFolderPrefix) {
        this.uploadFolderPrefix = uploadFolderPrefix;
    }
}
