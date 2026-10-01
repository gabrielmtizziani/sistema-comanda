package com.goup.comandas.auth.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "app.auth")
public record AuthProperties(
        @NotBlank String refreshCookieName,
        boolean refreshCookieSecure,
        @Min(1) int maxFailedAttempts,
        @NotNull Duration lockDuration,
        @Min(1) int rateLimitAttempts,
        @NotNull Duration rateLimitWindow,
        @Min(1) int sourceRateLimitRequests,
        @Min(1) int apiRateLimitRequests
) {
}
