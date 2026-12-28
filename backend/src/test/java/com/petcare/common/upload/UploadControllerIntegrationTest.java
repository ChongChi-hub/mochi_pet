package com.petcare.common.upload;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.security.JwtService;
import com.petcare.support.AbstractIntegrationTest;
import com.petcare.user.domain.User;
import com.petcare.common.domain.UserRole;
import com.petcare.common.domain.UserStatus;
import com.petcare.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@AutoConfigureMockMvc
class UploadControllerIntegrationTest extends AbstractIntegrationTest {

    private static final String SIGN_ENDPOINT = "/api/v1/uploads/sign";
    private static final String TEST_API_SECRET = "demo-api-secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @AfterEach
    void cleanUpTestUsers() {
        jdbcTemplate.update("DELETE FROM users WHERE LOWER(email) <> 'admin@petcare.local'");
    }

    @Test
    void signUpload_unauthenticated_returns401() throws Exception {
        mockMvc.perform(post(SIGN_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "folder", "pets",
                                "contentType", "image/jpeg",
                                "fileSizeBytes", 1024
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void signUpload_validImagePayloads_returnsSha1SignatureWithoutSecret() throws Exception {
        String accessToken = issueCustomerToken("upload.customer@petcare.local");

        List<Map<String, Object>> validRequests = List.of(
                Map.of("folder", "pets", "contentType", "image/jpeg", "fileSizeBytes", 1L),
                Map.of("folder", "vaccinations", "contentType", "image/png", "fileSizeBytes", 512_000L),
                Map.of("folder", "profiles", "contentType", " IMAGE/WEBP ", "fileSizeBytes", 5_242_880L),
                Map.of("folder", "avatars", "contentType", "image/png", "fileSizeBytes", 2048L),
                Map.of("folder", "products", "contentType", "image/jpeg", "fileSizeBytes", 1024L),
                Map.of("folder", "progress", "contentType", "image/jpeg", "fileSizeBytes", 2048L)
        );

        for (Map<String, Object> payload : validRequests) {
            long beforeEpochSeconds = Instant.now().getEpochSecond();

            MvcResult result = mockMvc.perform(post(SIGN_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.cloudName").value("demo-cloud"))
                    .andExpect(jsonPath("$.data.apiKey").value("demo-api-key"))
                    .andExpect(jsonPath("$.data.folder").value("mochi-pet/" + payload.get("folder")))
                    .andExpect(jsonPath("$.data.uploadUrl").value("https://api.cloudinary.com/v1_1/demo-cloud/image/upload"))
                    .andExpect(jsonPath("$.data.apiSecret").doesNotExist())
                    .andReturn();

            long afterEpochSeconds = Instant.now().getEpochSecond();
            String rawBody = result.getResponse().getContentAsString();
            assertThat(rawBody).doesNotContain(TEST_API_SECRET);

            JsonNode data = objectMapper.readTree(rawBody).get("data");
            long timestamp = data.get("timestamp").asLong();
            String folder = data.get("folder").asText();
            String signature = data.get("signature").asText();

            assertThat(timestamp).isBetween(beforeEpochSeconds - 1, afterEpochSeconds + 1);
            String expectedSignature = sha1Hex("asset_folder=" + folder + "&timestamp=" + timestamp + TEST_API_SECRET);
            assertThat(signature).isEqualTo(expectedSignature);
        }
    }

    @Test
    void signUpload_invalidMimeFolderOrSize_returns400ValidationError() throws Exception {
        String accessToken = issueCustomerToken("upload.invalid@petcare.local");

        List<Map<String, Object>> invalidRequests = List.of(
                Map.of("folder", "pets", "contentType", "application/pdf", "fileSizeBytes", 1024),
                Map.of("folder", "pets", "contentType", "image/svg+xml", "fileSizeBytes", 1024),
                Map.of("folder", "pets", "contentType", "   ", "fileSizeBytes", 1024),
                Map.of("folder", "unknown", "contentType", "image/jpeg", "fileSizeBytes", 1024),
                Map.of("folder", "../pets", "contentType", "image/jpeg", "fileSizeBytes", 1024),
                Map.of("folder", "pets", "contentType", "image/jpeg", "fileSizeBytes", 0),
                Map.of("folder", "pets", "contentType", "image/jpeg", "fileSizeBytes", -10),
                Map.of("folder", "pets", "contentType", "image/jpeg", "fileSizeBytes", 5_242_881)
        );

        for (Map<String, Object> payload : invalidRequests) {
            mockMvc.perform(post(SIGN_ENDPOINT)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(payload)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"));
        }
    }

    private String issueCustomerToken(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("SecurePass123!"));
        user.setFullName("Upload Tester");
        user.setRole(UserRole.CUSTOMER);
        user.setStatus(UserStatus.ACTIVE);
        User saved = userRepository.save(user);
        return jwtService.generateAccessToken(saved);
    }

    private static String sha1Hex(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
    }
}
