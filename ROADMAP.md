# Roadmap

Build order for OrderFlow. Each phase is independently runnable and ends with a
commit, so the repository history reads as a series of working states.

---

## Phase 0 — Environment ✅

- [x] Docker Desktop running
- [x] JDK 21, Node, Homebrew installed
- [x] Git configured, repository initialised

## Phase 1 — Infrastructure ✅

- [x] `docker-compose.yml` with Kafka (KRaft), PostgreSQL, Kafka UI
- [x] Health checks on Kafka and Postgres
- [x] Verified: topics, partitions, offsets, consumer groups, replay

## Phase 2 — order-service: REST and persistence ✅

- [x] Spring Boot project generated
- [x] `Order` entity, `OrderRepository`, `OrderService`, `OrderController`
- [x] `POST /orders`, `GET /orders`, `GET /orders/{id}`
- [x] Bean validation returning 400 on bad input

## Phase 3 — order-service: publish to Kafka ✅

- [x] `OrderEventProducer` writing `OrderCreated` to `orders.created`
- [x] Topic declared in code so a fresh checkout creates it automatically
- [x] Order id as the message key, so events for one order stay ordered
- [x] `eventId` on every event, ready for consumer-side idempotency

## Phase 4 — inventory-service: the first consumer ✅

- [x] Second Spring Boot service on port 8081, own `inventory` schema
- [x] `@KafkaListener` on `orders.created`, consumer group `inventory-service`
- [x] Idempotency: `processed_events` table, duplicates skipped
- [x] Optimistic locking on stock so concurrent reservations cannot both win
- [x] Publishes `RESERVED` / `REJECTED` to `inventory.results`
- [x] Own copy of the event record — no shared jar between services

## Phase 5 — Containerise the services ✅

- [x] Multi-stage `Dockerfile` per service, non-root user, `.dockerignore`
- [x] Dependency layer cached separately from the source layer
- [x] Both services in `docker-compose.yml`, wired to the internal listener
- [x] Health checks, and `depends_on` waiting for Kafka and Postgres
- [x] Whole system starts with a single `docker compose up --build`

## Phase 6 — Testing ✅

- [x] Testcontainers integration tests against real Kafka and Postgres
- [x] order-service: an order is persisted and its event reaches the topic
- [x] order-service: invalid input is rejected before it reaches the database
- [x] inventory-service: stock is reserved, and a redelivered event changes nothing
- [x] inventory-service: an unfulfillable order is rejected without touching stock
- [x] Verified the idempotency test fails when the guard is removed

## Phase 6.5 — Close the order lifecycle ✅

Added out of sequence: without it every order sits at PENDING forever, which
would make the dashboard in phase 10 show nothing worth looking at.

- [x] `InventoryResultConsumer` in order-service listening to `inventory.results`
- [x] Orders move PENDING → CONFIRMED or REJECTED, with a rejection reason
- [x] State transitions live on the `Order` entity, not in the service
- [x] Redelivery is safe: an order that is no longer PENDING is left alone

## Phase 7 — CI/CD with GitHub Actions ✅

- [x] Repository published at github.com/RASHAKOJAN/orderflow
- [x] Both test suites run on every push, Testcontainers included
- [x] Frontend build check
- [x] Images built with a shared buildx cache
- [x] Trivy scan failing the build on fixable HIGH or CRITICAL findings
- [x] Three real vulnerabilities found and fixed before the gate went in
- [ ] Push tagged images to Docker Hub — wired, waiting on the account secrets

## Phase 8 — Observability ⬅ next

## Phase 8 — Observability

- [ ] Prometheus scraping Actuator metrics
- [ ] Grafana dashboard, including Kafka consumer lag
- [ ] Loki plus Promtail for aggregated logs

## Phase 9 — Reliability patterns

- [ ] Transactional outbox, closing the save-then-publish gap
- [ ] Retry with backoff and a dead letter topic
- [ ] Flyway migrations replacing `ddl-auto=update`

## Phase 10 — React dashboard ✅

Pulled forward ahead of phases 7 to 9, so the system becomes something you can
watch rather than something you curl.

- [x] Live order list, colour-coded by status
- [x] Form for placing an order, with stock shown per product
- [x] Current stock levels from inventory-service
- [x] Vite dev proxy, so no CORS configuration is needed
- [x] Polling every two seconds
- [ ] Upgrade polling to server-sent events
- [ ] Containerise the frontend and add it to compose

## Phase 11 — Deploy somewhere real

- [ ] Oracle Cloud always-free instance or a small VPS
- [ ] Domain plus HTTPS
- [ ] Deployment triggered from CI

## Phase 12 — Kubernetes (optional)

- [ ] Local k3d cluster
- [ ] Manifests or a Helm chart for each service
