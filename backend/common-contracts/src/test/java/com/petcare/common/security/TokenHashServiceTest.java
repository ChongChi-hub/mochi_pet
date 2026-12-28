package com.petcare.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class TokenHashServiceTest {

    private final TokenHashService tokenHashService = new TokenHashService();

    @Test
    void generateOpaqueTokenReturnsUniqueUrlSafeToken() {
        String first = tokenHashService.generateOpaqueToken();
        String second = tokenHashService.generateOpaqueToken();

        assertThat(first)
                .isNotBlank()
                .hasSize(43)
                .matches("^[A-Za-z0-9_-]+$")
                .doesNotContain("=");
        assertThat(second).isNotBlank().isNotEqualTo(first);
    }

    @Test
    void sha256HexReturnsKnown64CharLowercaseDigest() {
        String hash = tokenHashService.sha256Hex("abc");

        assertThat(hash)
                .isNotEqualTo("abc")
                .hasSize(64)
                .matches("^[0-9a-f]{64}$")
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void sha256HexRejectsNullInput() {
        assertThatThrownBy(() -> tokenHashService.sha256Hex(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void matchesHashReturnsTrueForMatchingRawToken() {
        String raw = tokenHashService.generateOpaqueToken();
        String hash = tokenHashService.sha256Hex(raw);

        assertThat(tokenHashService.matchesHash(raw, hash)).isTrue();
    }

    @Test
    void matchesHashReturnsFalseForWrongOrInvalidInputs() {
        String raw = "valid-opaque-token";
        String validHash = tokenHashService.sha256Hex(raw);

        assertThat(tokenHashService.matchesHash("wrong-token", validHash)).isFalse();
        assertThat(tokenHashService.matchesHash(null, validHash)).isFalse();
        assertThat(tokenHashService.matchesHash(raw, null)).isFalse();
        assertThat(tokenHashService.matchesHash(raw, "")).isFalse();
        assertThat(tokenHashService.matchesHash(raw, "not-valid-hex")).isFalse();
        assertThat(tokenHashService.matchesHash(raw, validHash.substring(0, 32))).isFalse();
    }
}
