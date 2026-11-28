package com.dailycodework.dreamshops.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimitFilterTest {

    @Test
    void blocksAfterTheLimitAndRecoversInTheNextWindow() {
        RateLimitFilter filter = new RateLimitFilter("/api/v1/auth/", 3, null);

        assertTrue(filter.tryAcquire("10.0.0.1", 0));
        assertTrue(filter.tryAcquire("10.0.0.1", 1_000));
        assertTrue(filter.tryAcquire("10.0.0.1", 2_000));
        assertFalse(filter.tryAcquire("10.0.0.1", 3_000));

        assertTrue(filter.tryAcquire("10.0.0.1", 60_000));
    }

    @Test
    void clientsAreCountedSeparately() {
        RateLimitFilter filter = new RateLimitFilter("/api/v1/auth/", 1, null);

        assertTrue(filter.tryAcquire("10.0.0.1", 0));
        assertFalse(filter.tryAcquire("10.0.0.1", 1));
        assertTrue(filter.tryAcquire("10.0.0.2", 1));
    }
}
