# OrderFlow

[![CI](https://github.com/rashakojan/orderflow/actions/workflows/ci.yml/badge.svg)](https://github.com/rashakojan/orderflow/actions/workflows/ci.yml)

An event-driven order processing system built with Spring Boot and Apache Kafka,
running entirely on Docker Compose.

Services communicate through Kafka events rather than direct HTTP calls, so the
order service stays available even when downstream services are down, and new
consumers can be added without touching existing code.

## Status

Work in progress. Currently: infrastructure and the order service skeleton.

## Running locally

Requires Docker. That is the whole list — the services are compiled inside the
build image, so no JDK or Maven is needed on the host.

```bash
docker compose up -d --build
```

| | |
|---|---|
| order-service | http://localhost:8080/orders |
| inventory-service | http://localhost:8081/inventory |
| Kafka UI | http://localhost:8085 |

Place an order and watch stock drop:

```bash
curl -X POST http://localhost:8080/orders -H 'Content-Type: application/json' -d '{"customerEmail":"you@example.com","productSku":"MOUSE","quantity":2,"totalPrice":50.00}'
```

### Dashboard

The React dashboard is not containerised yet, so it runs from the host:

```bash
cd frontend && npm install && npm run dev
```

Then open http://localhost:5173. Vite proxies `/api/orders` to port 8080 and
`/api/inventory` to port 8081, so the browser makes same-origin requests and
neither service needs CORS configuration.

### Working on the code

During development it is faster to run one service on the host and leave the
rest in containers, since a code change then costs a restart rather than an
image rebuild:

```bash
docker compose up -d kafka postgres kafka-ui && cd order-service && ./mvnw spring-boot:run
```

That path needs JDK 21 on the host. The `application.properties` defaults point
at `localhost`, and the compose file overrides them with container hostnames.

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
