package com.petcare.payment.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import com.petcare.payment.config.VnpayProperties;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * VNPay 2.1.0 request builder, HMAC-SHA512 signer, and constant-time signature verifier.
 */
@Service
public class VnpayService {

    private static final String HMAC_SHA512 = "HmacSHA512";
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNPAY_TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final HexFormat HEX_FORMAT = HexFormat.of();
    private static final int EXPIRE_MINUTES = 15;

    private final VnpayProperties properties;
    private final Clock clock;

    @Autowired
    public VnpayService(VnpayProperties properties) {
        this(properties, Clock.systemUTC());
    }

    VnpayService(VnpayProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Builds a signed VNPay 2.1.0 checkout redirect URL for an order with default Vietnamese description.
     */
    public String createPaymentUrl(String txnRef, long amount, String orderCode, String clientIp) {
        return createPaymentUrlWithInfo(txnRef, amount, "Thanh toan don hang " + orderCode, clientIp);
    }

    /**
     * Builds a signed VNPay 2.1.0 checkout redirect URL for the given transaction reference, VND amount, and info.
     */
    public String createPaymentUrlWithInfo(String txnRef, long amount, String orderInfo, String clientIp) {
        String tmnCode = requireConfigured(properties.getTmnCode(), "tmnCode");
        String payUrl = requireConfigured(properties.getPayUrl(), "payUrl");
        String returnUrl = requireConfigured(properties.getReturnUrl(), "returnUrl");
        requireConfigured(properties.getHashSecret(), "hashSecret");

        ZonedDateTime now = clock.instant().atZone(VN_ZONE);
        String createDate = VNPAY_TIMESTAMP_FORMATTER.format(now);
        String expireDate = VNPAY_TIMESTAMP_FORMATTER.format(now.plusMinutes(EXPIRE_MINUTES));

        TreeMap<String, String> params = new TreeMap<>();
        putIfNonBlank(params, "vnp_Version", properties.getVersion());
        putIfNonBlank(params, "vnp_Command", properties.getCommand());
        putIfNonBlank(params, "vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", String.valueOf(Math.multiplyExact(amount, 100L)));
        putIfNonBlank(params, "vnp_CurrCode", properties.getCurrCode());
        putIfNonBlank(params, "vnp_TxnRef", txnRef);
        putIfNonBlank(params, "vnp_OrderInfo", orderInfo);
        params.put("vnp_OrderType", "other");
        putIfNonBlank(params, "vnp_Locale", properties.getLocale());
        putIfNonBlank(params, "vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", normalizeClientIp(clientIp));
        params.put("vnp_CreateDate", createDate);
        params.put("vnp_ExpireDate", expireDate);

        String hashData = buildHashData(params);
        String query = buildEncodedQuery(params);
        String secureHash = computeHmacSha512Hex(hashData);
        String separator = payUrl.contains("?") ? "&" : "?";
        return payUrl + separator + query + "&vnp_SecureHash=" + secureHash;
    }

    /**
     * Verifies VNPay callback query parameters using constant-time HMAC-SHA512 comparison.
     */
    public boolean verifySignature(Map<String, String> params) {
        if (params == null || params.isEmpty()) {
            return false;
        }
        String receivedHash = params.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            return false;
        }

        TreeMap<String, String> sorted = filterSignableParams(params);
        if (sorted.isEmpty()) {
            return false;
        }

        String hashData = buildHashData(sorted);
        String expectedHash = computeHmacSha512Hex(hashData);
        byte[] expectedBytes = expectedHash.getBytes(StandardCharsets.UTF_8);
        byte[] receivedBytes = receivedHash.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, receivedBytes);
    }

    /**
     * Returns a sorted copy of signable parameters with {@code vnp_SecureHash} appended.
     */
    public Map<String, String> signParams(Map<String, String> params) {
        TreeMap<String, String> sorted = filterSignableParams(params);
        String secureHash = computeHmacSha512Hex(buildHashData(sorted));
        Map<String, String> signed = new LinkedHashMap<>(sorted);
        signed.put("vnp_SecureHash", secureHash);
        return signed;
    }

    /**
     * Computes lowercase hex HMAC-SHA512 using the configured VNPay secret key.
     */
    public String computeHmacSha512Hex(String data) {
        String hashSecret = requireConfigured(properties.getHashSecret(), "hashSecret");
        try {
            Mac mac = Mac.getInstance(HMAC_SHA512);
            SecretKeySpec secretKey = new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA512);
            mac.init(secretKey);
            byte[] digest = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HEX_FORMAT.formatHex(digest);
        } catch (GeneralSecurityException ex) {
            throw new AppException(ErrorCode.INTERNAL_ERROR, "Failed to compute VNPay HMAC signature");
        }
    }

    private TreeMap<String, String> filterSignableParams(Map<String, String> params) {
        TreeMap<String, String> sorted = new TreeMap<>();
        if (params == null) {
            return sorted;
        }
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || key.isBlank() || value == null || value.isBlank()) {
                continue;
            }
            if ("vnp_SecureHash".equals(key) || "vnp_SecureHashType".equals(key)) {
                continue;
            }
            sorted.put(key, value);
        }
        return sorted;
    }

    private String buildHashData(TreeMap<String, String> sortedParams) {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (builder.length() > 0) {
                builder.append('&');
            }
            builder.append(entry.getKey())
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        return builder.toString();
    }

    private String buildEncodedQuery(TreeMap<String, String> sortedParams) {
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (builder.length() > 0) {
                builder.append('&');
            }
            builder.append(URLEncoder.encode(entry.getKey(), StandardCharsets.US_ASCII))
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        return builder.toString();
    }

    private static void putIfNonBlank(Map<String, String> target, String key, String value) {
        if (value != null && !value.isBlank()) {
            target.put(key, value.trim());
        }
    }

    private static String normalizeClientIp(String clientIp) {
        if (clientIp == null || clientIp.isBlank() || "0:0:0:0:0:0:0:1".equals(clientIp.trim())
                || "::1".equals(clientIp.trim())) {
            return "127.0.0.1";
        }
        String trimmed = clientIp.trim();
        return trimmed.length() > 45 ? trimmed.substring(0, 45) : trimmed;
    }

    private static String requireConfigured(String value, String propertyName) {
        if (value == null || value.isBlank()) {
            throw new AppException(
                    ErrorCode.INTERNAL_ERROR,
                    "VNPay configuration is incomplete: missing " + propertyName
            );
        }
        return value.trim();
    }
}
