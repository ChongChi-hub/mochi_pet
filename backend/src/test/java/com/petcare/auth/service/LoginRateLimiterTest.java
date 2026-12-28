package com.petcare.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class LoginRateLimiterTest {

    @Test
    void evictsExpiredWindowsAndBoundsTrackedKeys() {
        AtomicReference<Instant> current = new AtomicReference<>(Instant.parse("2026-12-18T10:00:00Z"));
        Clock mutableClock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return current.get();
            }
        };

        LoginRateLimiter limiter = new LoginRateLimiter(2, 60, 3, mutableClock);

        limiter.checkAndRecordAttempt("10.0.0.1", "a@petcare.local");
        limiter.checkAndRecordAttempt("10.0.0.2", "b@petcare.local");
        limiter.checkAndRecordAttempt("10.0.0.3", "c@petcare.local");
        assertThat(limiter.trackedKeyCount()).isEqualTo(3);

        // Within same window, adding a 4th distinct key evicts oldest to stay bounded at maxTrackedKeys (3)
        limiter.checkAndRecordAttempt("10.0.0.4", "d@petcare.local");
        assertThat(limiter.trackedKeyCount()).isEqualTo(3);

        // Rate limit enforced for active key
        limiter.checkAndRecordAttempt("10.0.0.4", "d@petcare.local");
        assertThatThrownBy(() -> limiter.checkAndRecordAttempt("10.0.0.4", "d@petcare.local"))
                .isInstanceOf(AppException.class)
                .extracting(ex -> ((AppException) ex).getErrorCode())
                .isEqualTo(ErrorCode.RATE_LIMITED);

        // Advance past 60s window; expired entries are pruned on next call
        current.set(current.get().plusSeconds(61));
        limiter.checkAndRecordAttempt("10.0.0.5", "e@petcare.local");
        assertThat(limiter.trackedKeyCount()).isEqualTo(1);
    }
}
