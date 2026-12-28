package com.petcare.common.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Service;

/**
 * Cryptographic utility for generating CSPRNG opaque tokens and performing constant-time SHA-256 verification.
 */
@Service
public class TokenHashService {

    private static final int OPAQUE_TOKEN_BYTES = 32;
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a 256-bit random opaque token encoded as unpadded URL-safe Base64.
     */
    public String generateOpaqueToken() {
        byte[] bytes = new byte[OPAQUE_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * Computes the lowercase 64-character hexadecimal SHA-256 digest of a raw token.
     */
    public String sha256Hex(String rawToken) {
        if (rawToken == null) {
            throw new IllegalArgumentException("rawToken must not be null");
        }
        return HEX_FORMAT.formatHex(sha256Bytes(rawToken));
    }

    /**
     * Verifies a raw token against an expected SHA-256 hex digest in constant time.
     */
    public boolean matchesHash(String rawToken, String expectedHexHash) {
        if (rawToken == null || expectedHexHash == null) {
            return false;
        }
        byte[] expectedBytes;
        try {
            expectedBytes = HEX_FORMAT.parseHex(expectedHexHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        byte[] actualBytes = sha256Bytes(rawToken);
        return MessageDigest.isEqual(actualBytes, expectedBytes);
    }

    private byte[] sha256Bytes(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
        }
    }
}
