package com.streamguard.rate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimiterService {

    private final int limitPerSecond;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();

    public RateLimiterService(@Value("${streamguard.rate-limit.rps:200}") int limitPerSecond) {
        this.limitPerSecond = limitPerSecond;
    }

    public void checkRate(String clientKey) {
        long window = Instant.now().getEpochSecond();
        WindowCounter counter = counters.computeIfAbsent(clientKey, key -> new WindowCounter());
        if (counter.window != window) {
            synchronized (counter) {
                if (counter.window != window) {
                    counter.window = window;
                    counter.count.set(0);
                }
            }
        }
        int current = counter.count.incrementAndGet();
        if (current > limitPerSecond) {
            throw new RateLimitException("Rate limit exceeded for client: " + clientKey);
        }
    }

    private static class WindowCounter {
        volatile long window = Instant.now().getEpochSecond();
        final AtomicInteger count = new AtomicInteger();
    }
}
