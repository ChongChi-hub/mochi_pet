package com.petcare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.core.OutputStreamAppender;
import ch.qos.logback.core.encoder.LayoutWrappingEncoder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.api.ApiMeta;
import com.petcare.common.api.ApiResponse;
import com.petcare.common.config.RequestIdFilter;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.common.exception.GlobalExceptionHandler;
import com.petcare.support.AbstractIntegrationTest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc(addFilters = false)
class PetCareApplicationTests extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private GlobalExceptionHandler globalExceptionHandler;

    @Autowired
    private RequestIdFilter requestIdFilter;

    @Test
    void contextLoadsAndHealthIsUp() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        List<String> extensions = jdbcTemplate.queryForList(
                "SELECT extname FROM pg_extension WHERE extname IN ('btree_gist', 'vector')",
                String.class
        );
        assertThat(extensions).containsExactlyInAnyOrder("btree_gist", "vector");
    }

    @Test
    void apiResponseErrorEnvelopeSerializesExpectedFields() throws Exception {
        ApiResponse<Void> payload = ApiResponse.error(
                ErrorCode.VALIDATION_ERROR,
                "Validation failed",
                List.of("email: must not be blank")
        );

        String json = objectMapper.writeValueAsString(payload);
        JsonNode node = objectMapper.readTree(json);

        assertThat(node.get("success").asBoolean()).isFalse();
        assertThat(node.has("data")).isFalse();
        assertThat(node.has("meta")).isFalse();
        assertThat(node.get("error").get("code").asText()).isEqualTo("VALIDATION_ERROR");
        assertThat(node.get("error").get("message").asText()).isEqualTo("Validation failed");
        assertThat(node.get("error").get("details").get(0).asText()).isEqualTo("email: must not be blank");
    }

    @Test
    void apiResponseSuccessWithMetaSerializesExpectedFields() throws Exception {
        ApiResponse<List<String>> payload = ApiResponse.ok(
                List.of("item-1"),
                new ApiMeta(0, 20, 1L)
        );

        String json = objectMapper.writeValueAsString(payload);
        JsonNode node = objectMapper.readTree(json);

        assertThat(node.get("success").asBoolean()).isTrue();
        assertThat(node.get("data").get(0).asText()).isEqualTo("item-1");
        assertThat(node.get("meta").get("page").asInt()).isEqualTo(0);
        assertThat(node.get("meta").get("size").asInt()).isEqualTo(20);
        assertThat(node.get("meta").get("total").asLong()).isEqualTo(1L);
        assertThat(node.has("error")).isFalse();
    }

    @Test
    void globalExceptionHandlerMapsAppExceptionToApiError() {
        ResponseEntity<ApiResponse<Void>> response = globalExceptionHandler.handleAppException(
                new AppException(ErrorCode.EMAIL_EXISTS, "Email already registered")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isFalse();
        assertThat(response.getBody().error().code()).isEqualTo("EMAIL_EXISTS");
        assertThat(response.getBody().error().message()).isEqualTo("Email already registered");
    }

    @Test
    void requestIdFilterPropagatesAndClearsMdc() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/ping");
        request.addHeader("X-Request-Id", "req-test-123");
        MockHttpServletResponse response = new MockHttpServletResponse();

        StringBuilder observedMdc = new StringBuilder();
        MockFilterChain chain = new MockFilterChain() {
            @Override
            public void doFilter(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res)
                    throws java.io.IOException, jakarta.servlet.ServletException {
                observedMdc.append(MDC.get("requestId"));
                super.doFilter(req, res);
            }
        };

        requestIdFilter.doFilter(request, response, chain);

        assertThat(observedMdc.toString()).isEqualTo("req-test-123");
        assertThat(response.getHeader("X-Request-Id")).isEqualTo("req-test-123");
        assertThat(MDC.get("requestId")).isNull();
    }

    @Test
    void openApiDocsEndpointExposesTitleAndBearerScheme() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("PetCare Hub API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void logbackMasksSensitiveValuesAndIncludesRequestId() {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        Logger root = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        @SuppressWarnings("unchecked")
        OutputStreamAppender<ILoggingEvent> console =
                (OutputStreamAppender<ILoggingEvent>) root.getAppender("CONSOLE");
        assertThat(console).isNotNull();

        @SuppressWarnings("unchecked")
        LayoutWrappingEncoder<ILoggingEvent> encoder =
                (LayoutWrappingEncoder<ILoggingEvent>) console.getEncoder();

        MDC.put("requestId", "req-log-42");
        try {
            LoggingEvent event = new LoggingEvent(
                    PetCareApplicationTests.class.getName(),
                    root,
                    Level.INFO,
                    "Authorization: Bearer jwt.secret.val password=mySecret123 token=raw_tok_99",
                    null,
                    null
            );
            String formatted = encoder.getLayout().doLayout(event);
            assertThat(formatted).contains("req-log-42");
            assertThat(formatted).doesNotContain("jwt.secret.val");
            assertThat(formatted).doesNotContain("mySecret123");
            assertThat(formatted).doesNotContain("raw_tok_99");
            assertThat(formatted).contains("***REDACTED***");
        } finally {
            MDC.remove("requestId");
        }
    }
}
