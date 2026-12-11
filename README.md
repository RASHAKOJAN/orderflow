# OrderFlow

[![CI](https://github.com/rashakojan/orderflow/actions/workflows/ci.yml/badge.svg)](https://github.com/rashakojan/orderflow/actions/workflows/ci.yml)

An event-driven order processing system built with Spring Boot and Apache Kafka,
running entirely on Docker Compose.

Services communicate through Kafka events rather than direct HTTP calls, so the
order service stays available even when downstream services are down, and new
consumers can be added without touching existing code.

![OrderFlow dashboard: seven orders confirmed, three rejected, with live stock levels](docs/screenshots/dashboard.png)

The dashboard after ten orders. Orders that ask for more than the stock on hand,
or for a product that does not exist, are rejected by inventory-service and the
reason is shown next to them.

## Status

The full order lifecycle runs end to end: an order is placed, inventory reserves
or rejects it through Kafka, and the order moves from `PENDING` to `CONFIRMED` or
`REJECTED`.

| Done | Next |
|---|---|
| Two Spring Boot services talking only through Kafka | Observability: Prometheus, Grafana, Loki |
| Idempotent consumer and optimistic locking on stock | Transactional outbox, retries and a dead letter topic |
| Testcontainers integration tests against real Kafka and Postgres | Cloud deployment |
| GitHub Actions CI with a Trivy vulnerability gate | |
| React dashboard with live order status | |

The full build order is in [ROADMAP.md](ROADMAP.md).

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
       |  REST
       v
 order-service  ------------------>  PostgreSQL (public schema)
       |      ^
       |      |  inventory.results   (RESERVED / REJECTED)
       v      |
 orders.created
       |      |
       v      |
 inventory-service  -------------->  PostgreSQL (inventory schema)
```

Both topics are keyed by order id, so every event about one order lands on the
same partition and is processed in order. inventory-service records each
`eventId` it handles, so a redelivered event changes nothing.

![An OrderCreated event in Kafka UI, with the order id as the message key](docs/screenshots/kafka-message.png)

An `OrderCreated` event on `orders.created`, seen in Kafka UI. The message key is
the order id, and the `eventId` in the body is what inventory-service uses to
detect duplicates.

New consumers, such as a notification service, can subscribe to
`orders.created` later without any change to order-service.

## Design decisions

**Kafka over RabbitMQ.** Consumers need to replay history and each service tracks
its own offset, so a durable log fits better than a queue that deletes on ack.

**Two Kafka listeners.** `INTERNAL://kafka:29092` for containers on the compose
network, `EXTERNAL://localhost:9092` for services running on the host during
development. A single advertised listener breaks one of the two.

**Shared PostgreSQL container.** A schema per service keeps the
database-per-service boundary without paying for a container per service locally.

**Local credentials.** The `orderflow` / `orderflow` database credentials in
`docker-compose.yml` and `application.properties` exist only for the local
demo. A real deployment would take them from a secrets store or environment
variables.
