package com.streamguard.dto;

import java.time.Instant;

public record AggregatePoint(
        Instant windowStart,
        int windowSeconds,
        long count,
        long errorCount,
        String groupKey) {
}
