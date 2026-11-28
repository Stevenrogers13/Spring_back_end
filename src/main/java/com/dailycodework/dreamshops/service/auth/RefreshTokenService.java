package com.dailycodework.dreamshops.service.auth;

import com.dailycodework.dreamshops.config.AppProperties;
import com.dailycodework.dreamshops.exceptions.InvalidTokenException;
import com.dailycodework.dreamshops.model.RefreshToken;
import com.dailycodework.dreamshops.model.User;
import com.dailycodework.dreamshops.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Opaque, rotating refresh tokens. Only a SHA-256 hash is stored, every use issues a new token and
 * revokes the old one, and re-using a revoked token (a sign of theft) revokes the user's whole session set.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final AppProperties properties;

    public record Rotation(User user, String newRefreshToken) {
    }

    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(Instant.now().plus(properties.jwt().refreshTokenTtl()));
        repository.save(token);
        return rawToken;
    }

    // noRollbackFor: the "revoke everything" side effect of reuse detection must be committed.
    @Transactional(noRollbackFor = InvalidTokenException.class)
    public Rotation rotate(String rawToken) {
        RefreshToken token = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new InvalidTokenException("Invalid refresh token"));

        if (token.isRevoked()) {
            repository.revokeAllForUser(token.getUser().getId());
            throw new InvalidTokenException("Invalid refresh token");
        }
        if (token.getExpiresAt().isBefore(Instant.now()) || !token.getUser().isEnabled()) {
            throw new InvalidTokenException("Invalid refresh token");
        }

        token.setRevoked(true);
        User user = token.getUser();
        return new Rotation(user, issue(user));
    }

    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken)).ifPresent(token -> token.setRevoked(true));
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpired() {
        repository.deleteExpiredBefore(Instant.now());
    }

    private static String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
