package com.streamguard.rules;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RuleModel(
        UUID id,
        String name,
        boolean enabled,
        Map<String, Object> conditions,
        List<Map<String, Object>> actions) {
}
