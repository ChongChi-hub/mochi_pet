package com.petcare.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasLength;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.payment.config.PayosProperties;
import com.petcare.payment.dto.PayosPaymentInfo;
import com.petcare.payment.dto.PayosPaymentLinkResult;
import com.petcare.payment.service.PayosService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PayosServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-21T10:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    private PayosProperties properties;
    private RestClient.Builder restClientBuilder;
    private MockRestServiceServer mockServer;
    private PayosService payosService;

    @BeforeEach
    void setUp() {
        properties = new PayosProperties();
        properties.setClientId("client-id-123");
        properties.setApiKey("api-key-456");
        properties.setChecksumKey("test-checksum-key-123");
        properties.setBaseUrl("https://api-merchant.payos.vn");
        properties.setReturnUrl("http://localhost:5173/payment/payos-return");
        properties.setCancelUrl("http://localhost:5173/payment/payos-return");

        restClientBuilder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        payosService = new PayosService(properties, restClientBuilder, new ObjectMapper(), FIXED_CLOCK);
    }

    @Test
    void computeCreateSignatureMatchesKnownPayosHmacSha256Vector() {
        String signature = payosService.computeCreateSignature(
                100_000L,
                "http://localhost:5173/payment/payos-return",
                "Don hang DH12345",
                1734768000001L,
                "http://localhost:5173/payment/payos-return"
        );

        assertThat(signature).isEqualTo("8605626363b817e20db46c361213052f9e22b800ca98b4a7c9c41d486e1787c2");
    }

    @Test
    void verifyWebhookSignatureNormalizesNullAndUndefinedFieldsAndValidatesConstantTime() {
        Map<String, Object> webhookData = new LinkedHashMap<>();
        webhookData.put("orderCode", 1734768000001L);
        webhookData.put("amount", 100000);
        webhookData.put("description", "Don hang DH12345");
        webhookData.put("accountNumber", "12345678");
        webhookData.put("reference", "FT123");
        webhookData.put("transactionDateTime", "2026-12-21 10:00:00");
        webhookData.put("currency", "VND");
        webhookData.put("paymentLinkId", "pl-001");
        webhookData.put("code", "00");
        webhookData.put("desc", "success");
        webhookData.put("counterAccountBankId", null);
        webhookData.put("counterAccountBankName", "null");
        webhookData.put("counterAccountName", "undefined");
        webhookData.put("counterAccountNumber", null);
        webhookData.put("virtualAccountName", "undefined");
        webhookData.put("virtualAccountNumber", "null");

        String expected = "aba5593579300f329c5a4535011805d21f253d6d0f633df41aea4a30030feff7";

        assertThat(payosService.verifyWebhookSignature(webhookData, expected)).isTrue();
        assertThat(payosService.verifyWebhookSignature(webhookData, expected.toUpperCase())).isTrue();

        Map<String, Object> tamperedAmount = new LinkedHashMap<>(webhookData);
        tamperedAmount.put("amount", 200000);
        assertThat(payosService.verifyWebhookSignature(tamperedAmount, expected)).isFalse();

        Map<String, Object> tamperedOrderCode = new LinkedHashMap<>(webhookData);
        tamperedOrderCode.put("orderCode", 1734768000999L);
        assertThat(payosService.verifyWebhookSignature(tamperedOrderCode, expected)).isFalse();

        assertThat(payosService.verifyWebhookSignature(webhookData, null)).isFalse();
        assertThat(payosService.verifyWebhookSignature(webhookData, "   ")).isFalse();
        assertThat(payosService.verifyWebhookSignature(webhookData, "not-valid-hex")).isFalse();
        assertThat(payosService.verifyWebhookSignature(Map.of(), expected)).isFalse();
    }

    @Test
    void verifyWebhookSignatureHandlesNestedCollectionsAndMapsCleanly() {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", "Spa");
        item.put("qty", 1);
        Map<String, Object> webhookData = new LinkedHashMap<>();
        webhookData.put("orderCode", 999L);
        webhookData.put("items", List.of(item));
        webhookData.put("extra", Map.of("k", "v"));

        String expected = "333da95807ebedb7314cec745883c993ce137e60913b210c5c47cc9c069b7abd";
        assertThat(payosService.verifyWebhookSignature(webhookData, expected)).isTrue();
        assertThat(payosService.verifyWebhookSignature(webhookData, "deadbeef")).isFalse();
    }

    @Test
    void createPaymentLinkSendsHeadersTruncatesDescriptionAndParsesResponse() {
        long orderCode = 1734768000001L;
        long amount = 150_000L;
        String rawDescription = "  Thanh toán đơn hàng DH202612210001  ";
        String expectedDescription = "Thanh toan don hang DH202";
        long expectedExpiredAt = FIXED_INSTANT.plusSeconds(15 * 60L).getEpochSecond();
        String expectedSignature = payosService.computeCreateSignature(
                amount,
                properties.getCancelUrl(),
                expectedDescription,
                orderCode,
                properties.getReturnUrl()
        );

        String responseBody = """
                {
                  "code": "00",
                  "desc": "success",
                  "data": {
                    "paymentLinkId": "pl-abc-123",
                    "checkoutUrl": "https://pay.payos.vn/web/pl-abc-123",
                    "qrCode": "00020101021238570010A000000727",
                    "orderCode": 1734768000001,
                    "status": "PENDING"
                  }
                }
                """;

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-client-id", "client-id-123"))
                .andExpect(header("x-api-key", "api-key-456"))
                .andExpect(jsonPath("$.orderCode").value(orderCode))
                .andExpect(jsonPath("$.amount").value(amount))
                .andExpect(jsonPath("$.description").value(expectedDescription))
                .andExpect(jsonPath("$.description", hasLength(25)))
                .andExpect(jsonPath("$.cancelUrl").value("http://localhost:5173/payment/payos-return"))
                .andExpect(jsonPath("$.returnUrl").value("http://localhost:5173/payment/payos-return"))
                .andExpect(jsonPath("$.expiredAt").value(expectedExpiredAt))
                .andExpect(jsonPath("$.signature").value(expectedSignature))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        PayosPaymentLinkResult result = payosService.createPaymentLink(orderCode, amount, rawDescription);

        assertThat(result.orderCode()).isEqualTo(orderCode);
        assertThat(result.paymentLinkId()).isEqualTo("pl-abc-123");
        assertThat(result.checkoutUrl()).isEqualTo("https://pay.payos.vn/web/pl-abc-123");
        assertThat(result.qrCode()).isEqualTo("00020101021238570010A000000727");
        assertThat(result.status()).isEqualTo("PENDING");
        mockServer.verify();
    }

    @Test
    void createPaymentLinkThrowsBadGatewayOnNonSuccessPayosCode() {
        String responseBody = """
                {
                  "code": "20",
                  "desc": "Duplicate orderCode",
                  "data": null
                }
                """;

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> payosService.createPaymentLink(1734768000001L, 100_000L, "Don hang DH1"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.BAD_GATEWAY);

        mockServer.verify();
    }

    @Test
    void createPaymentLinkThrowsBadGatewayOnHttp5xx() {
        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_GATEWAY).body("Sensitive upstream secret trace"));

        assertThatThrownBy(() -> payosService.createPaymentLink(1734768000001L, 100_000L, "Don hang DH1"))
                .isInstanceOf(AppException.class)
                .hasMessage("Không thể kết nối tới cổng thanh toán PayOS")
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.BAD_GATEWAY);

        mockServer.verify();
    }

    @Test
    void createPaymentLinkStripsMultipleTrailingSlashesAndFallsBackOnBlankOrEmojiDescription() {
        properties.setBaseUrl("https://api-merchant.payos.vn///");
        long orderCode = 1734768000002L;
        long amount = 120_000L;
        String expectedDescription = "Thanh toan 1734768000002";
        String expectedSignature = payosService.computeCreateSignature(
                amount,
                properties.getCancelUrl(),
                expectedDescription,
                orderCode,
                properties.getReturnUrl()
        );

        String responseBody = """
                {
                  "code": "00",
                  "desc": "success",
                  "data": {
                    "paymentLinkId": "pl-emoji-1",
                    "checkoutUrl": "https://pay.payos.vn/web/pl-emoji-1",
                    "qrCode": "qr-emoji-1",
                    "orderCode": 1734768000002,
                    "status": "PENDING"
                  }
                }
                """;

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.description").value(expectedDescription))
                .andExpect(jsonPath("$.signature").value(expectedSignature))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        PayosPaymentLinkResult result = payosService.createPaymentLink(orderCode, amount, "   🎉✨  ");
        assertThat(result.checkoutUrl()).isEqualTo("https://pay.payos.vn/web/pl-emoji-1");
        mockServer.verify();
    }

    @Test
    void createPaymentLinkThrowsBadGatewayWhenCheckoutUrlIsBlank() {
        String responseBody = """
                {
                  "code": "00",
                  "desc": "success",
                  "data": {
                    "paymentLinkId": "pl-blank",
                    "checkoutUrl": "   ",
                    "qrCode": "qr-blank",
                    "orderCode": 1734768000001,
                    "status": "PENDING"
                  }
                }
                """;

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> payosService.createPaymentLink(1734768000001L, 100_000L, "Don hang DH1"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.BAD_GATEWAY);

        mockServer.verify();
    }

    @Test
    void createPaymentLinkThrowsInternalErrorWhenConfigMissing() {
        properties.setClientId("   ");

        assertThatThrownBy(() -> payosService.createPaymentLink(1734768000001L, 100_000L, "Don hang DH1"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.INTERNAL_ERROR);
    }

    @Test
    void getPaymentLinkInfoSendsAuthHeadersAndParsesPaymentInfo() {
        long orderCode = 1734768000001L;
        String responseBody = """
                {
                  "code": "00",
                  "desc": "success",
                  "data": {
                    "id": "pl-abc-123",
                    "orderCode": 1734768000001,
                    "amount": 150000,
                    "amountPaid": 150000,
                    "amountRemaining": 0,
                    "status": "PAID"
                  }
                }
                """;

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests/1734768000001"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("x-client-id", "client-id-123"))
                .andExpect(header("x-api-key", "api-key-456"))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        PayosPaymentInfo info = payosService.getPaymentLinkInfo(orderCode);

        assertThat(info.orderCode()).isEqualTo(orderCode);
        assertThat(info.id()).isEqualTo("pl-abc-123");
        assertThat(info.amount()).isEqualTo(150_000L);
        assertThat(info.amountPaid()).isEqualTo(150_000L);
        assertThat(info.amountRemaining()).isEqualTo(0L);
        assertThat(info.status()).isEqualTo("PAID");
        mockServer.verify();
    }

    @Test
    void getPaymentLinkInfoThrowsNotFoundOnHttp404AndBadGatewayOn5xx() {
        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests/999"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> payosService.getPaymentLinkInfo(999L))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);

        mockServer.verify();
        mockServer.reset();

        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests/999"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE).body("Internal stack trace"));

        assertThatThrownBy(() -> payosService.getPaymentLinkInfo(999L))
                .isInstanceOf(AppException.class)
                .hasMessage("Không thể kết nối tới cổng thanh toán PayOS")
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.BAD_GATEWAY);

        mockServer.verify();
        mockServer.reset();

        String code101Body = """
                {
                  "code": "101",
                  "desc": "Payment link does not exist",
                  "data": null
                }
                """;
        mockServer.expect(requestTo("https://api-merchant.payos.vn/v2/payment-requests/888"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(code101Body, MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> payosService.getPaymentLinkInfo(888L))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);

        mockServer.verify();
    }
}
