package com.streamguard.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record AggregateQueryRequest(
        @NotBlank String eventType,
        @Min(1) int window,
        @NotNull Instant from,
        @NotNull Instant to) {
}
