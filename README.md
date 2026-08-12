# OrderFlow

An event-driven order processing system built with Spring Boot and Apache Kafka,
running entirely on Docker Compose.

Services communicate through Kafka events rather than direct HTTP calls, so the
order service stays available even when downstream services are down, and new
consumers can be added without touching existing code.

## Status

Work in progress. Currently: infrastructure and the order service skeleton.

## Running locally

Requires Docker and JDK 21. Nothing else — Maven ships with the project via `mvnw`.

```bash
docker compose up -d
```

That starts Kafka (KRaft mode, no Zookeeper), PostgreSQL, and a Kafka web UI on
port 8085.

```bash
cd order-service && ./mvnw spring-boot:run
```

Health check: http://localhost:8080/actuator/health

## Architecture

```
React dashboard
      |
      v
 order-service  --->  PostgreSQL
      |
      v
 Kafka topic: orders.created
      |
      +--> inventory-service     (reserves stock)
      +--> notification-service  (sends emails)
      +--> analytics-service     (real-time metrics)
```

## Design decisions

**Kafka over RabbitMQ.** Consumers need to replay history and each service tracks
its own offset, so a durable log fits better than a queue that deletes on ack.

**Two Kafka listeners.** `INTERNAL://kafka:29092` for containers on the compose
network, `EXTERNAL://localhost:9092` for services running on the host during
development. A single advertised listener breaks one of the two.

**Shared PostgreSQL container.** A schema per service keeps the
database-per-service boundary without paying for three containers locally.
