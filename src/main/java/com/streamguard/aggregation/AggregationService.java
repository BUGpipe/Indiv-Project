package com.streamguard.aggregation;

import com.streamguard.dto.AggregatePoint;
import com.streamguard.dto.AggregateQueryRequest;
import com.streamguard.persistence.AggregateEntity;
import com.streamguard.persistence.AggregateRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class AggregationService {

    private final AggregateRepository repository;

    public AggregationService(AggregateRepository repository) {
        this.repository = repository;
    }

    @Transactional
    @CacheEvict(cacheNames = "aggregates", allEntries = true)
    public void recordEvent(String eventType, Instant eventTime, int windowSeconds, String groupKey, boolean error) {
        Instant windowStart = truncateWindow(eventTime, windowSeconds);
        Optional<AggregateEntity> existing = repository.findForWindow(eventType, windowSeconds, windowStart, groupKey);
        AggregateEntity entity = existing.orElseGet(AggregateEntity::new);
        entity.setEventType(eventType);
        entity.setWindowStart(windowStart);
        entity.setWindowSeconds(windowSeconds);
        entity.setGroupKey(groupKey);
        entity.setCount(existing.map(AggregateEntity::getCount).orElse(0L) + 1);
        long currentErrors = existing.map(AggregateEntity::getErrorCount).orElse(0L);
        entity.setErrorCount(error ? currentErrors + 1 : currentErrors);
        repository.save(entity);
    }

    @Cacheable(cacheNames = "aggregates", key = "T(String).valueOf(#request.eventType()) + ':' + #request.window() + ':' + #request.from() + ':' + #request.to()")
    public List<AggregatePoint> query(AggregateQueryRequest request) {
        return repository.findRange(request.eventType(), request.window(), request.from(), request.to())
                .stream()
                .map(a -> new AggregatePoint(a.getWindowStart(), a.getWindowSeconds(), a.getCount(), a.getErrorCount(), a.getGroupKey()))
                .collect(Collectors.toList());
    }

    public Instant truncateWindow(Instant instant, int windowSeconds) {
        long epochSeconds = instant.getEpochSecond();
        long truncated = (epochSeconds / windowSeconds) * windowSeconds;
        return Instant.ofEpochSecond(truncated).truncatedTo(ChronoUnit.SECONDS);
    }
}
