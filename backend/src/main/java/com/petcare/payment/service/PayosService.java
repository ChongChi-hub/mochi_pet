package com.petcare.payment.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.dto.PayosPaymentInfo;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * PayOS v2 payment request client, HMAC-SHA256 signer, and constant-time webhook verifier.
 */
@Service
public class PayosService {

    private static final Logger log = LoggerFactory.getLogger(PayosService.class);
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final HexFormat HEX_FORMAT = HexFormat.of();
    private static final long EXPIRE_SECONDS = 15L * 60L;
    private static final int MAX_DESCRIPTION_LENGTH = 25;
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_ASCII_PRINTABLE = Pattern.compile("[^\\x20-\\x7E]");

    private final PayosProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Autowired
    public PayosService(
            PayosProperties properties,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper
    ) {
        this(properties, restClientBuilder, objectMapper, Clock.systemUTC());
    }

    public PayosService(
            PayosProperties properties,
            RestClient.Builder restClientBuilder,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * Computes PayOS v2 payment-request creation signature using exact alphabetical field order.
     */
    public String computeCreateSignature(
            long amount,
            String cancelUrl,
            String description,
            long orderCode,
            String returnUrl
    ) {
        String data = "amount=" + amount
                + "&cancelUrl=" + cancelUrl
                + "&description=" + description
                + "&orderCode=" + orderCode
                + "&returnUrl=" + returnUrl;
        return computeHmacSha256Hex(data);
    }

    /**
     * Verifies a PayOS webhook {@code data} payload against the received HMAC-SHA256 signature.
     */
    public boolean verifyWebhookSignature(Map<String, Object> data, String receivedSignature) {
        if (data == null || data.isEmpty() || receivedSignature == null || receivedSignature.isBlank()) {
            return false;
        }

        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, Object> entry : data.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank()) {
                continue;
            }
            sorted.put(key, normalizeWebhookValue(entry.getValue()));
        }

        if (sorted.isEmpty()) {
            return false;
        }

        StringBuilder payload = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (payload.length() > 0) {
                payload.append('&');
            }
            payload.append(entry.getKey()).append('=').append(entry.getValue());
        }

        String expectedSignature = computeHmacSha256Hex(payload.toString());
        byte[] expectedBytes = expectedSignature.getBytes(StandardCharsets.UTF_8);
        byte[] receivedBytes = receivedSignature.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, receivedBytes);
    }

    /**
     * Creates a signed PayOS VietQR payment link via {@code POST /v2/payment-requests}.
     */
    public PayosPaymentLinkResult createPaymentLink(long orderCode, long amount, String description) {
        String clientId = requireConfigured(properties.getClientId(), "clientId");
        String apiKey = requireConfigured(properties.getApiKey(), "apiKey");
        requireConfigured(properties.getChecksumKey(), "checksumKey");
        String baseUrl = normalizeBaseUrl(requireConfigured(properties.getBaseUrl(), "baseUrl"));
        String returnUrl = requireConfigured(properties.getReturnUrl(), "returnUrl");
        String cancelUrl = requireConfigured(properties.getCancelUrl(), "cancelUrl");

        String normalizedDescription = normalizeDescription(description, orderCode);
        long expiredAt = Instant.now(clock).plusSeconds(EXPIRE_SECONDS).getEpochSecond();
        String signature = computeCreateSignature(amount, cancelUrl, normalizedDescription, orderCode, returnUrl);

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("orderCode", orderCode);
        requestBody.put("amount", amount);
        requestBody.put("description", normalizedDescription);
        requestBody.put("cancelUrl", cancelUrl);
        requestBody.put("returnUrl", returnUrl);
        requestBody.put("expiredAt", expiredAt);
        requestBody.put("signature", signature);

        JsonNode response;
        try {
            response = restClient.post()
                    .uri(baseUrl + "/v2/payment-requests")
                    .header("x-client-id", clientId)
                    .header("x-api-key", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (RestClientException ex) {
            log.error("Failed to create PayOS payment link for orderCode={}", orderCode, ex);
            throw new AppException(
                    ErrorCode.BAD_GATEWAY,
                    "Không thể kết nối tới cổng thanh toán PayOS"
            );
        }

        if (response == null) {
            throw new AppException(ErrorCode.BAD_GATEWAY, "Không thể tạo liên kết thanh toán PayOS: phản hồi trống");
        }

        String code = textOrNull(response.get("code"));
        String desc = textOrNull(response.get("desc"));
        JsonNode dataNode = response.get("data");
        String checkoutUrl = dataNode == null ? null : textOrNull(dataNode.get("checkoutUrl"));
        if (!"00".equals(code) || dataNode == null || dataNode.isNull()
                || checkoutUrl == null || checkoutUrl.isBlank()) {
            throw new AppException(
                    ErrorCode.BAD_GATEWAY,
                    "Không thể tạo liên kết thanh toán PayOS: mã lỗi=" + code + ", mô tả=" + desc
            );
        }

        long resolvedOrderCode = dataNode.hasNonNull("orderCode")
                ? dataNode.get("orderCode").asLong()
                : orderCode;
        return new PayosPaymentLinkResult(
                resolvedOrderCode,
                textOrNull(dataNode.get("paymentLinkId")),
                checkoutUrl,
                textOrNull(dataNode.get("qrCode")),
                textOrNull(dataNode.get("status"))
        );
    }

    /**
     * Queries payment link status from PayOS via {@code GET /v2/payment-requests/{orderCode}}.
     */
    public PayosPaymentInfo getPaymentLinkInfo(long orderCode) {
        String clientId = requireConfigured(properties.getClientId(), "clientId");
        String apiKey = requireConfigured(properties.getApiKey(), "apiKey");
        String baseUrl = normalizeBaseUrl(requireConfigured(properties.getBaseUrl(), "baseUrl"));

        JsonNode response;
        try {
            response = restClient.get()
                    .uri(baseUrl + "/v2/payment-requests/{orderCode}", orderCode)
                    .header("x-client-id", clientId)
                    .header("x-api-key", apiKey)
                    .retrieve()
                    .body(JsonNode.class);
        } catch (HttpClientErrorException.NotFound ex) {
            throw new AppException(
                    ErrorCode.NOT_FOUND,
                    "Không tìm thấy liên kết thanh toán PayOS cho mã giao dịch: " + orderCode
            );
        } catch (RestClientException ex) {
            log.error("Failed to query PayOS payment link for orderCode={}", orderCode, ex);
            throw new AppException(
                    ErrorCode.BAD_GATEWAY,
                    "Không thể kết nối tới cổng thanh toán PayOS"
            );
        }

        if (response == null) {
            throw new AppException(ErrorCode.BAD_GATEWAY, "Không thể tra cứu liên kết thanh toán PayOS: phản hồi trống");
        }

        String code = textOrNull(response.get("code"));
        String desc = textOrNull(response.get("desc"));
        if ("404".equals(code) || "101".equals(code)) {
            throw new AppException(
                    ErrorCode.NOT_FOUND,
                    "Không tìm thấy liên kết thanh toán PayOS cho mã giao dịch: " + orderCode
            );
        }

        JsonNode dataNode = response.get("data");
        if (!"00".equals(code) || dataNode == null || dataNode.isNull()) {
            throw new AppException(
                    ErrorCode.BAD_GATEWAY,
                    "Không thể tra cứu liên kết thanh toán PayOS: mã lỗi=" + code + ", mô tả=" + desc
            );
        }

        long resolvedOrderCode = dataNode.hasNonNull("orderCode")
                ? dataNode.get("orderCode").asLong()
                : orderCode;
        return new PayosPaymentInfo(
                resolvedOrderCode,
                textOrNull(dataNode.get("id")),
                dataNode.path("amount").asLong(0L),
                dataNode.path("amountPaid").asLong(0L),
                dataNode.path("amountRemaining").asLong(0L),
                textOrNull(dataNode.get("status"))
        );
    }

    private String computeHmacSha256Hex(String data) {
        String checksumKey = requireConfigured(properties.getChecksumKey(), "checksumKey");
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(checksumKey.getBytes(StandardCharsets.UTF_8), HMAC_SHA256);
            mac.init(secretKey);
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HEX_FORMAT.formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể tạo chữ ký bảo mật PayOS");
        }
    }

    private String normalizeWebhookValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String str) {
            return ("null".equals(str) || "undefined".equals(str)) ? "" : str;
        }
        if (value instanceof Map<?, ?> || value instanceof Collection<?>) {
            try {
                return objectMapper.writeValueAsString(value);
            } catch (JsonProcessingException ex) {
                throw new AppException(ErrorCode.INTERNAL_ERROR, "Không thể xử lý trường dữ liệu webhook PayOS");
            }
        }
        String text = String.valueOf(value);
        return ("null".equals(text) || "undefined".equals(text)) ? "" : text;
    }

    private static String normalizeDescription(String description, long orderCode) {
        String raw = (description == null || description.isBlank())
                ? "Thanh toan " + orderCode
                : description;
        String replaced = raw.replace('đ', 'd').replace('Đ', 'D');
        String decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        String withoutDiacritics = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        String asciiOnly = NON_ASCII_PRINTABLE.matcher(withoutDiacritics).replaceAll("").trim();
        if (asciiOnly.isEmpty()) {
            asciiOnly = "Thanh toan " + orderCode;
        }
        return asciiOnly.length() <= MAX_DESCRIPTION_LENGTH
                ? asciiOnly
                : asciiOnly.substring(0, MAX_DESCRIPTION_LENGTH).trim();
    }

    private static String normalizeBaseUrl(String baseUrl) {
        String normalized = baseUrl;
        while (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private static String textOrNull(JsonNode node) {
        return (node == null || node.isNull()) ? null : node.asText();
    }

    private static String requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new AppException(
                    ErrorCode.INTERNAL_ERROR,
                    "Cấu hình PayOS chưa đầy đủ: thiếu " + propertyName
            );
        }
        return value.trim();
    }
}
