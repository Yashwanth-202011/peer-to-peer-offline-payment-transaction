package com.sotpn.wallet;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A thread-safe rate limiter that enforces request limits per user within a rolling window.
 * This is used to prevent flooding/DDoS attacks on the transfer processing engine.
 */
public class RateLimiter {
    private final int maxRequests;
    private final long windowMillis;
    private final ConcurrentHashMap<String, RequestCounter> userRequests = new ConcurrentHashMap<>();

    /**
     * Constructs a RateLimiter.
     * @param maxRequests Maximum number of requests allowed per user in the timeframe.
     * @param windowMillis The duration of the rate-limiting window in milliseconds.
     */
    public RateLimiter(int maxRequests, long windowMillis) {
        this.maxRequests = maxRequests;
        this.windowMillis = windowMillis;
    }

    /**
     * Attempts to acquire capacity for a specific user.
     * @param userId The ID of the user to check against.
     * @return true if the request is permitted (within limit), false if throttled.
     */
    public boolean tryAcquire(String userId) {
        long now = System.currentTimeMillis();
        RequestCounter counter = userRequests.computeIfAbsent(userId, k -> new RequestCounter(now));

        synchronized (counter) {
            if (now - counter.windowStart >= windowMillis) {
                counter.windowStart = now;
                counter.count.set(1);
                return true;
            } else {
                if (counter.count.get() < maxRequests) {
                    counter.count.incrementAndGet();
                    return true;
                } else {
                    return false;
                }
            }
        }
    }

    /**
     * Internal structure to track request counts per window for a single user.
     */
    private static class RequestCounter {
        long windowStart;
        final AtomicLong count = new AtomicLong(0);

        RequestCounter(long windowStart) {
            this.windowStart = windowStart;
        }
    }
}
