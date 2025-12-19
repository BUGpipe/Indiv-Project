package com.streamguard.service;

import com.streamguard.aggregation.AggregationService;
import com.streamguard.dto.EventRequest;
import com.streamguard.persistence.EventEntity;
import com.streamguard.persistence.EventRepository;
import com.streamguard.rate.RateLimiterService;
import com.streamguard.rules.RuleEngine;
import com.streamguard.rules.RuleService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

@Service
public class IngestionService {

    private static final Logger log = LoggerFactory.getLogger(IngestionService.class);

    private final Executor processingExecutor;
    private final RateLimiterService rateLimiterService;
    private final EventRepository eventRepository;
    private final AggregationService aggregationService;
    private final RuleService ruleService;
    private final RuleEngine ruleEngine = new RuleEngine();
    private final int defaultWindow;

    public IngestionService(
            @Qualifier("processingExecutor") Executor processingExecutor,
            RateLimiterService rateLimiterService,
            EventRepository eventRepository,
            AggregationService aggregationService,
            RuleService ruleService,
            @Value("${streamguard.aggregation.window-seconds:60}") int defaultWindow) {
        this.processingExecutor = processingExecutor;
        this.rateLimiterService = rateLimiterService;
        this.eventRepository = eventRepository;
        this.aggregationService = aggregationService;
        this.ruleService = ruleService;
        this.defaultWindow = defaultWindow;
    }

    public void ingest(EventRequest request, String clientKey) {
        rateLimiterService.checkRate(clientKey);
        try {
            CompletableFuture.runAsync(() -> processEvent(request), processingExecutor);
        } catch (RejectedExecutionException ex) {
            throw new QueueFullException("Processing queue full");
        }
    }

    public int ingestBatch(Iterable<EventRequest> requests, String clientKey) {
        int count = 0;
        for (EventRequest request : requests) {
            ingest(request, clientKey);
            count++;
        }
        return count;
    }

    private void processEvent(EventRequest request) {
        var result = ruleEngine.evaluate(request, ruleService.allRules());
        if (result.dropped()) {
            log.debug("Event dropped by rule, traceId={}", request.traceId());
            return;
        }
        EventEntity entity = toEntity(request, result.attributes());
        eventRepository.save(entity);
        aggregationService.recordEvent(entity.getEventType(), entity.getEventTime(), defaultWindow, entity.getSource(), false);
    }

    private EventEntity toEntity(EventRequest request, Map<String, Object> attributes) {
        EventEntity entity = new EventEntity();
        entity.setSource(request.source());
        entity.setEventType(request.eventType());
        entity.setEventTime(request.timestamp());
        entity.setTraceId(request.traceId());
        entity.setAttributes(attributes);
        return entity;
    }
}
