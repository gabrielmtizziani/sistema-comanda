package com.goup.comandas.auth.service;

import com.goup.comandas.auth.config.AuthProperties;
import com.goup.comandas.shared.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class LoginRateLimiter {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final ConcurrentHashMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();
    private final AuthProperties properties;
    private final Clock clock;

    public LoginRateLimiter(AuthProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    public void check(String clientKey) {
        check(clientKey, properties.rateLimitAttempts(), "AUTH_RATE_LIMITED");
    }

    public void check(String clientKey, int limit) {
        check(clientKey, limit, "AUTH_RATE_LIMITED");
    }

    public void check(String clientKey, int limit, String code) {
        Instant now = clock.instant();
        AtomicBoolean allowed = new AtomicBoolean(true);

        if (attempts.size() >= CLEANUP_THRESHOLD && !attempts.containsKey(clientKey)) {
            attempts.entrySet().removeIf(entry -> !entry.getValue().endsAt().isAfter(now));
            if (attempts.size() >= CLEANUP_THRESHOLD) {
                throw rateLimited(code);
            }
        }

        attempts.compute(clientKey, (key, current) -> {
            if (current == null || !current.endsAt().isAfter(now)) {
                return new AttemptWindow(1, now.plus(properties.rateLimitWindow()));
            }
            if (current.count() >= limit) {
                allowed.set(false);
                return current;
            }
            return new AttemptWindow(current.count() + 1, current.endsAt());
        });

        if (attempts.size() > CLEANUP_THRESHOLD) {
            attempts.entrySet().removeIf(entry -> !entry.getValue().endsAt().isAfter(now));
        }

        if (!allowed.get()) {
            throw rateLimited(code);
        }
    }

    private BusinessException rateLimited(String code) {
        return new BusinessException(HttpStatus.TOO_MANY_REQUESTS, code,
                "Muitas tentativas de acesso. Tente novamente em instantes.");
    }

    private record AttemptWindow(int count, Instant endsAt) {
    }
}
