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
        Instant now = clock.instant();
        AtomicBoolean allowed = new AtomicBoolean(true);

        attempts.compute(clientKey, (key, current) -> {
            if (current == null || !current.endsAt().isAfter(now)) {
                return new AttemptWindow(1, now.plus(properties.rateLimitWindow()));
            }
            if (current.count() >= properties.rateLimitAttempts()) {
                allowed.set(false);
                return current;
            }
            return new AttemptWindow(current.count() + 1, current.endsAt());
        });

        if (attempts.size() > CLEANUP_THRESHOLD) {
            attempts.entrySet().removeIf(entry -> !entry.getValue().endsAt().isAfter(now));
        }

        if (!allowed.get()) {
            throw new BusinessException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AUTH_RATE_LIMITED",
                    "Muitas tentativas de login. Tente novamente em instantes."
            );
        }
    }

    private record AttemptWindow(int count, Instant endsAt) {
    }
}
