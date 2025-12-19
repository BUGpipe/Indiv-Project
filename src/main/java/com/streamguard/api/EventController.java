package com.streamguard.api;

import com.streamguard.dto.EventRequest;
import com.streamguard.dto.BatchIngestResponse;
import com.streamguard.service.IngestionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private final IngestionService ingestionService;

    public EventController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping
    public ResponseEntity<Void> ingest(
            @Valid @RequestBody EventRequest request,
            @RequestHeader(value = "X-Api-Key", required = false) String apiKey,
            HttpServletRequest servletRequest) {
        String clientKey = apiKey != null ? apiKey : servletRequest.getRemoteAddr();
        ingestionService.ingest(request, clientKey);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/batch")
    public ResponseEntity<BatchIngestResponse> ingestBatch(
            @Valid @RequestBody List<EventRequest> requests,
            @RequestHeader(value = "X-Api-Key", required = false) String apiKey,
            HttpServletRequest servletRequest) {
        String clientKey = apiKey != null ? apiKey : servletRequest.getRemoteAddr();
        int accepted = ingestionService.ingestBatch(requests, clientKey);
        return ResponseEntity.accepted().body(new BatchIngestResponse(accepted));
    }
}
