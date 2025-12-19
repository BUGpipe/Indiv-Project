package com.streamguard.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AggregateRepository extends JpaRepository<AggregateEntity, Long> {

    @Query("select a from AggregateEntity a where a.eventType = :eventType and a.windowSeconds = :window "
            + "and a.windowStart between :from and :to order by a.windowStart asc")
    List<AggregateEntity> findRange(
            @Param("eventType") String eventType,
            @Param("window") int window,
            @Param("from") Instant from,
            @Param("to") Instant to);

    @Query("select a from AggregateEntity a where a.eventType = :eventType and a.windowSeconds = :window and a.windowStart = :windowStart and coalesce(a.groupKey,'') = coalesce(:groupKey,'')")
    java.util.Optional<AggregateEntity> findForWindow(
            @Param("eventType") String eventType,
            @Param("window") int windowSeconds,
            @Param("windowStart") Instant windowStart,
            @Param("groupKey") String groupKey);
}
