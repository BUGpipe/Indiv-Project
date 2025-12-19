package com.streamguard.api;

import com.streamguard.aggregation.AggregationService;
import com.streamguard.dto.AggregatePoint;
import com.streamguard.dto.AggregateQueryRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/aggregates")
public class AggregateController {

    private final AggregationService aggregationService;

    public AggregateController(AggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    @GetMapping
    public List<AggregatePoint> getAggregates(
            @RequestParam String eventType,
            @RequestParam int window,
            @RequestParam Instant from,
            @RequestParam Instant to) {
        AggregateQueryRequest request = new AggregateQueryRequest(eventType, window, from, to);
        return aggregationService.query(request);
    }
}
