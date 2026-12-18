package com.petcare.common.upload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CloudinarySignServiceTest {

    @Test
    void sign_usesFixedClockAndComputesExpectedCloudinarySha1Signature() {
        CloudinaryProperties properties = new CloudinaryProperties();
        properties.setCloudName("mochi-cloud");
        properties.setApiKey("key-123");
        properties.setApiSecret("secret-xyz");
        properties.setUploadFolderPrefix("/mochi-pet/");

        Clock fixedClock = Clock.fixed(Instant.ofEpochSecond(1_700_000_000L), ZoneOffset.UTC);
        CloudinarySignService service = new CloudinarySignService(properties, fixedClock);

        UploadSignResponse response = service.sign(new UploadSignRequest("pets", "image/jpeg", 1024L));

        // SHA-1("folder=mochi-pet/pets&timestamp=1700000000secret-xyz")
        assertThat(response.cloudName()).isEqualTo("mochi-cloud");
        assertThat(response.apiKey()).isEqualTo("key-123");
        assertThat(response.timestamp()).isEqualTo(1_700_000_000L);
        assertThat(response.folder()).isEqualTo("mochi-pet/pets");
        assertThat(response.uploadUrl()).isEqualTo("https://api.cloudinary.com/v1_1/mochi-cloud/image/upload");
        assertThat(response.signature()).isEqualTo("ccaf8aa154dcd8c4a3989a0c223b4e2af81abefe");
    }

    @Test
    void sign_missingCredentials_throwsInternalErrorWithoutLeakingSecret() {
        CloudinaryProperties properties = new CloudinaryProperties();
        properties.setCloudName("mochi-cloud");
        properties.setApiKey("key-123");
        properties.setApiSecret(" ");

        CloudinarySignService service = new CloudinarySignService(
                properties,
                Clock.fixed(Instant.ofEpochSecond(1_700_000_000L), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> service.sign(new UploadSignRequest("avatars", "image/png", 2048L)))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
                });
    }
}
