package com.dailycodework.dreamshops.security;

import com.dailycodework.dreamshops.config.AppProperties;
import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.model.User;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-unit-test-secret-0123456789";

    private static JwtService service(String secret, Duration accessTtl) {
        AppProperties properties = new AppProperties(
                new AppProperties.Jwt(secret, "dream-shops", accessTtl, Duration.ofDays(7)),
                new AppProperties.Cors(List.of("http://localhost:3000"), Duration.ofHours(1)),
                new AppProperties.RateLimit(10),
                new AppProperties.BootstrapAdmin("", ""));
        return new JwtService(properties);
    }

    private static User user() {
        User user = new User();
        user.setId(7L);
        user.setEmail("admin@example.com");
        user.setRole(Role.ADMIN);
        return user;
    }

    @Test
    void validTokenRoundTrips() {
        JwtService jwtService = service(SECRET, Duration.ofMinutes(15));

        Optional<AuthenticatedUser> parsed = jwtService.parseAccessToken(jwtService.generateAccessToken(user()));

        assertEquals(Optional.of(new AuthenticatedUser(7L, "admin@example.com", Role.ADMIN)), parsed);
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwtService = service(SECRET, Duration.ofMinutes(15));
        String token = jwtService.generateAccessToken(user());

        assertTrue(jwtService.parseAccessToken(token + "x").isEmpty());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String foreignToken = service("another-secret-another-secret-0123456789ab", Duration.ofMinutes(15))
                .generateAccessToken(user());

        assertTrue(service(SECRET, Duration.ofMinutes(15)).parseAccessToken(foreignToken).isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwtService = service(SECRET, Duration.ofMinutes(-5));

        assertTrue(jwtService.parseAccessToken(jwtService.generateAccessToken(user())).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        JwtService jwtService = service(SECRET, Duration.ofMinutes(15));

        assertTrue(jwtService.parseAccessToken("not-a-jwt").isEmpty());
        assertTrue(jwtService.parseAccessToken("").isEmpty());
    }
}
