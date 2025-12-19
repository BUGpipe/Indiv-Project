package com.streamguard.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record RuleDto(
        String id,
        @NotBlank String name,
        boolean enabled,
        @NotNull Map<String, Object> when,
        @NotNull List<Map<String, Object>> actions) {
}
