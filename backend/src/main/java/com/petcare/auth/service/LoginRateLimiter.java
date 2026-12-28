package com.petcare.auth.service;

import com.petcare.common.exception.AppException;
import com.petcare.common.exception.ErrorCode;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * In-memory sliding-window rate limiter for login attempts keyed by client IP and normalized email.
 * Automatically evicts expired windows and bounds total tracked keys to prevent unbounded growth.
 */
@Component
public class LoginRateLimiter {

    private static final int DEFAULT_MAX_TRACKED_KEYS = 10_000;
    private static final int CLEANUP_INTERVAL = 256;

    private final int maxAttempts;
    private final long windowSeconds;
    private final int maxTrackedKeys;
    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();
    private final AtomicInteger operationCounter = new AtomicInteger(0);

    @Autowired
    public LoginRateLimiter(
            @Value("${app.auth.login-rate-limit.max-attempts:5}") int maxAttempts,
            @Value("${app.auth.login-rate-limit.window-seconds:60}") long windowSeconds,
            @Value("${app.auth.login-rate-limit.max-tracked-keys:10000}") int maxTrackedKeys
    ) {
        this(maxAttempts, windowSeconds, maxTrackedKeys, Clock.systemUTC());
    }

    LoginRateLimiter(int maxAttempts, long windowSeconds, Clock clock) {
        this(maxAttempts, windowSeconds, DEFAULT_MAX_TRACKED_KEYS, clock);
    }

    LoginRateLimiter(int maxAttempts, long windowSeconds, int maxTrackedKeys, Clock clock) {
        if (maxAttempts <= 0) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("windowSeconds must be positive");
        }
        if (maxTrackedKeys <= 0) {
            throw new IllegalArgumentException("maxTrackedKeys must be positive");
        }
        this.maxAttempts = maxAttempts;
        this.windowSeconds = windowSeconds;
        this.maxTrackedKeys = maxTrackedKeys;
        this.clock = clock;
    }

    /**
     * Checks whether the IP + email key has exceeded the login attempt threshold and records the attempt.
     */
    public void checkAndRecordAttempt(String clientIp, String normalizedEmail) {
        String ip = (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
        String key = ip + "|" + normalizedEmail;

        Instant now = clock.instant();
        Instant cutoff = now.minusSeconds(windowSeconds);

        boolean periodicCleanup = (operationCounter.incrementAndGet() & (CLEANUP_INTERVAL - 1)) == 0;
        if (periodicCleanup || attempts.size() >= maxTrackedKeys) {
            evictExpired(cutoff);
        }

        if (!attempts.containsKey(key) && attempts.size() >= maxTrackedKeys) {
            evictOldestUntilBelowCapacity();
        }

        attempts.compute(key, (ignored, existing) -> {
            Deque<Instant> window = existing != null ? existing : new ArrayDeque<>();
            pruneExpired(window, cutoff);
            if (window.size() >= maxAttempts) {
                throw new AppException(ErrorCode.RATE_LIMITED, "Bạn đã đăng nhập sai quá nhiều lần. Vui lòng thử lại sau.");
            }
            window.addLast(now);
            return window;
        });
    }

    /**
     * Clears tracked attempts (primarily for test isolation).
     */
    public void clear() {
        attempts.clear();
        operationCounter.set(0);
    }

    int trackedKeyCount() {
        return attempts.size();
    }

    private void evictExpired(Instant cutoff) {
        for (String existingKey : attempts.keySet()) {
            attempts.computeIfPresent(existingKey, (ignored, window) -> {
                pruneExpired(window, cutoff);
                return window.isEmpty() ? null : window;
            });
        }
    }

    private void evictOldestUntilBelowCapacity() {
        while (attempts.size() >= maxTrackedKeys) {
            String oldestKey = null;
            Instant oldestLatestAttempt = null;
            for (var entry : attempts.entrySet()) {
                Deque<Instant> deque = entry.getValue();
                Instant latest = deque.peekLast();
                if (latest == null) {
                    oldestKey = entry.getKey();
                    break;
                }
                if (oldestLatestAttempt == null || latest.isBefore(oldestLatestAttempt)) {
                    oldestLatestAttempt = latest;
                    oldestKey = entry.getKey();
                }
            }
            if (oldestKey == null) {
                break;
            }
            attempts.remove(oldestKey);
        }
    }

    private void pruneExpired(Deque<Instant> window, Instant cutoff) {
        while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
            window.pollFirst();
        }
    }
}
