package com.dailycodework.dreamshops.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-IP fixed-window limiter for the authentication endpoints (slows down credential stuffing
 * and brute force). In-memory, so each application instance counts separately; with several
 * instances, enforce the limit at the gateway / load balancer instead (or back this with Redis).
 * Behind a proxy, set FORWARD_HEADERS_STRATEGY=native so the client IP is the real one.
 */
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = 60_000L;

    private record Window(long startMillis, int count) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final String protectedPrefix;
    private final int maxRequestsPerWindow;
    private final JsonErrorWriter errorWriter;
    private volatile long lastCleanupMillis = System.currentTimeMillis();

    public RateLimitFilter(String protectedPrefix, int maxRequestsPerWindow, JsonErrorWriter errorWriter) {
        this.protectedPrefix = protectedPrefix;
        this.maxRequestsPerWindow = maxRequestsPerWindow;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(protectedPrefix);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        long now = System.currentTimeMillis();
        cleanupIfDue(now);
        if (!tryAcquire(request.getRemoteAddr(), now)) {
            response.setHeader("Retry-After", "60");
            errorWriter.write(response, HttpStatus.TOO_MANY_REQUESTS, "Too many requests, please try again later");
            return;
        }
        chain.doFilter(request, response);
    }

    boolean tryAcquire(String clientKey, long nowMillis) {
        boolean[] allowed = {true};
        windows.compute(clientKey, (key, window) -> {
            if (window == null || nowMillis - window.startMillis() >= WINDOW_MILLIS) {
                return new Window(nowMillis, 1);
            }
            if (window.count() >= maxRequestsPerWindow) {
                allowed[0] = false;
                return window;
            }
            return new Window(window.startMillis(), window.count() + 1);
        });
        return allowed[0];
    }

    private void cleanupIfDue(long now) {
        if (now - lastCleanupMillis >= WINDOW_MILLIS) {
            lastCleanupMillis = now;
            windows.entrySet().removeIf(entry -> now - entry.getValue().startMillis() >= WINDOW_MILLIS);
        }
    }
}
