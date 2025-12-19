package com.streamguard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Map;

public record EventRequest(
        @NotBlank @Size(max = 128) String source,
        @NotBlank @Size(max = 128) String eventType,
        @NotNull Instant timestamp,
        @NotBlank @Size(max = 128) String traceId,
        @NotNull Map<String, Object> attributes) {
}
