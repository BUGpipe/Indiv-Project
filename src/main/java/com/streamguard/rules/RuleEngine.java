package com.streamguard.rules;

import com.streamguard.dto.EventRequest;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class RuleEngine {

    public Result evaluate(EventRequest request, List<RuleModel> rules) {
        Map<String, Object> attributes = new HashMap<>(request.attributes());
        boolean dropped = false;
        String routeKey = null;

        for (RuleModel rule : rules) {
            if (!rule.enabled()) {
                continue;
            }
            if (!matches(rule.conditions(), request)) {
                continue;
            }
            for (Map<String, Object> action : rule.actions()) {
                String type = (String) action.getOrDefault("type", "").toString().toUpperCase();
                switch (type) {
                    case "DROP" -> dropped = true;
                    case "ROUTE" -> routeKey = Objects.toString(action.get("key"), routeKey);
                    case "ENRICH" -> {
                        Object enrichObj = action.get("attributes");
                        if (enrichObj instanceof Map<?, ?> enrichMap) {
                            enrichMap.forEach((k, v) -> attributes.put(k.toString(), v));
                        }
                    }
                    case "SAMPLE" -> {
                        Number pct = (Number) action.getOrDefault("percent", 100);
                        double r = Math.random() * 100;
                        if (r > pct.doubleValue()) {
                            dropped = true;
                        }
                    }
                    default -> {
                        // no-op for unknown actions
                    }
                }
            }
        }
        return new Result(dropped, attributes, routeKey);
    }

    private boolean matches(Map<String, Object> conditions, EventRequest request) {
        if (conditions == null || conditions.isEmpty()) {
            return true;
        }
        for (Map.Entry<String, Object> entry : conditions.entrySet()) {
            String key = entry.getKey();
            Object expected = entry.getValue();
            if ("eventType".equalsIgnoreCase(key) && !Objects.equals(request.eventType(), expected)) {
                return false;
            }
            if ("source".equalsIgnoreCase(key) && !Objects.equals(request.source(), expected)) {
                return false;
            }
            if (key.startsWith("attributes.")) {
                String attrKey = key.substring("attributes.".length());
                Object actual = request.attributes().get(attrKey);
                if (!Objects.equals(actual, expected)) {
                    return false;
                }
            }
            if (key.endsWith(">")) {
                String attrKey = key.substring(0, key.length() - 1);
                Object actual = request.attributes().get(attrKey);
                if (!(actual instanceof Number actualNum) || !(expected instanceof Number expNum) || actualNum.doubleValue() <= expNum.doubleValue()) {
                    return false;
                }
            }
            if (key.endsWith("<")) {
                String attrKey = key.substring(0, key.length() - 1);
                Object actual = request.attributes().get(attrKey);
                if (!(actual instanceof Number actualNum) || !(expected instanceof Number expNum) || actualNum.doubleValue() >= expNum.doubleValue()) {
                    return false;
                }
            }
        }
        return true;
    }

    public record Result(boolean dropped, Map<String, Object> attributes, String routeKey) {
    }
}
