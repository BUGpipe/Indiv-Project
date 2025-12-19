# StreamGuard — Event Processing & Monitoring Platform (Java/Spring Boot)

StreamGuard is a production-style event ingestion, processing, and monitoring service built with Java 17 + Spring Boot. It supports clear contracts, async processing, persistence, caching, observability, and ops-friendly workflows.

## Tech Stack
- Java 17, Spring Boot 3 (Web, Validation, Data JPA, Cache, Redis, Actuator)
- PostgreSQL for events and aggregates
- Redis for caching and rate limiting state
- CompletableFuture + bounded thread pool for async processing

## Key Features
- Event ingestion API with validation and predictable errors
- Async processing pipeline with configurable concurrency and backpressure
- Rule-based filtering/routing/enrichment (JSON-configurable)
- Time-window aggregation for analytics
- Redis caching for hot aggregate queries
- Basic rate limiting per client key
- Actuator endpoints for health and metrics

## Getting Started
### Run with Docker Compose
```bash
docker compose up --build
```
Services:
- API: http://localhost:8080
- PostgreSQL: localhost:5432
- Redis: localhost:6379

Health check:
```bash
curl http://localhost:8080/actuator/health
```

### Run Locally
Prereqs: Java 17, PostgreSQL, Redis.
```bash
./mvnw spring-boot:run
# or
mvn spring-boot:run
```
Start dependencies with `docker compose up -d postgres redis` if desired.

## Configuration
Environment-driven (12-factor). Common vars:
- `SERVER_PORT` (default 8080)
- `SPRING_DATASOURCE_URL` (default jdbc:postgresql://localhost:5432/streamguard)
- `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD`
- `REDIS_HOST` / `REDIS_PORT`
- `SG_QUEUE_MAX_SIZE` (default 5000)
- `SG_WORKER_THREADS` (default 8)
- `SG_RATE_LIMIT_RPS` (default 200)
- `SG_CACHE_TTL_SECONDS` (default 30)
- `SG_AGG_WINDOW_SECONDS` (default 60)

## API Contracts
### 1) Ingest Events
`POST /api/v1/events`
```json
{
  "source": "checkout-service",
  "eventType": "ORDER_PLACED",
  "timestamp": "2025-01-20T10:15:30Z",
  "traceId": "c1b7b9a2-1b8b-4c4f-9d19-2b0d2b6a8d3a",
  "attributes": { "storeId": "AU_1032", "amount": 58.40, "currency": "AUD" }
}
```
Responses: `202` on accept, `400` on validation errors, `429` on rate limit, `503` if backpressure.

### 2) Query Aggregates
`GET /api/v1/aggregates?eventType=ORDER_PLACED&window=60&from=2025-01-20T10:00:00Z&to=2025-01-20T11:00:00Z`

### 3) Rule Management
CRUD under `/api/v1/rules`. Example:
```json
{
  "name": "Drop noisy debug events",
  "enabled": true,
  "when": { "eventType": "DEBUG_LOG" },
  "actions": [ { "type": "DROP" } ]
}
```

## Processing Pipeline
1. Validate and normalize ingest payloads.
2. Apply rate limit per client key (header `X-Api-Key` or remote IP).
3. Enqueue async processing (bounded executor; rejects with 503 when saturated).
4. Rule engine filters/enriches/routes events.
5. Persist events and update aggregates per window.
6. Serve aggregate queries with Redis caching.

## Testing
```bash
mvn test
```
Focus areas: rule engine, validation, aggregation boundaries. Testcontainers stubs are present for DB-backed tests if you want deeper coverage.

## Deployment Notes
- Dockerfile uses multi-stage build.
- Health endpoints via Actuator (`/actuator/health`, `/actuator/metrics`, `/actuator/prometheus`).
- Prefer managed PostgreSQL/Redis in production; tune thread pool and queue sizes to match capacity.
