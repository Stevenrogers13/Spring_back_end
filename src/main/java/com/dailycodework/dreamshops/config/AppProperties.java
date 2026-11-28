package com.dailycodework.dreamshops.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Typed, validated application settings (prefix "app"). A missing or weak value stops the
 * application at startup instead of failing later at runtime.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @NotNull @Valid Jwt jwt,
        @NotNull @Valid Cors cors,
        @NotNull @Valid RateLimit rateLimit,
        @NotNull BootstrapAdmin bootstrapAdmin) {

    public record Jwt(
            @NotBlank @Size(min = 32, message = "must be at least 32 characters") String secret,
            @NotBlank String issuer,
            @NotNull Duration accessTokenTtl,
            @NotNull Duration refreshTokenTtl) {
    }

    public record Cors(
            @NotEmpty List<String> allowedOrigins,
            @NotNull Duration maxAge) {
    }

    public record RateLimit(@Min(1) int authRequestsPerMinute) {
    }

    public record BootstrapAdmin(String email, String password) {
    }
}
