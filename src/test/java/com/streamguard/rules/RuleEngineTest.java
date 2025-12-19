package com.streamguard.rules;

import com.streamguard.dto.EventRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class RuleEngineTest {

    @Test
    void dropRuleRemovesEvent() {
        RuleEngine engine = new RuleEngine();
        RuleModel rule = new RuleModel(UUID.randomUUID(), "drop-debug", true,
                Map.of("eventType", "DEBUG"),
                List.of(Map.of("type", "DROP")));
        EventRequest request = new EventRequest("svc", "DEBUG", Instant.now(), "t1", Map.of());

        RuleEngine.Result result = engine.evaluate(request, List.of(rule));

        assertThat(result.dropped()).isTrue();
    }

    @Test
    void enrichRuleAddsAttributes() {
        RuleEngine engine = new RuleEngine();
        RuleModel rule = new RuleModel(UUID.randomUUID(), "enrich", true,
                Map.of("source", "svc"),
                List.of(Map.of("type", "ENRICH", "attributes", Map.of("region", "us-east-1"))));
        EventRequest request = new EventRequest("svc", "INFO", Instant.now(), "t1", Map.of());

        RuleEngine.Result result = engine.evaluate(request, List.of(rule));

        assertThat(result.dropped()).isFalse();
        assertThat(result.attributes()).containsEntry("region", "us-east-1");
    }
}
