package com.streamguard.queue;

import com.streamguard.dto.EventRequest;

import java.time.Instant;
import java.util.UUID;

public record EventEnvelope(UUID id, EventRequest request, Instant enqueuedAt) {
    public static EventEnvelope of(EventRequest request) {
        return new EventEnvelope(UUID.randomUUID(), request, Instant.now());
    }
}
