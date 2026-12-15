# CommerceLab: Project Roadmap and Execution Timeline

```
╔══════════════════════════════════════════════════════════════════════╗
║  CommerceLab  ·  Spring Boot E-commerce Backend  ·  Learning Project ║
║  Start: Sat 12 Dec 2026                                              ║
║  Stage 1 (all 15 phases):      Sun 28 Feb 2027   (Weeks 01-11)       ║
║  Stage 2 (full SRS):           Sun 21 Mar 2027   (Weeks 12-14)       ║
║  Stage 3 (microservices+prod): Sun 18 Apr 2027   (Weeks 15-18)       ║
║  Duration: 18 weeks            Effort: ~25 h/week  (~450 h total)    ║
║  Rule: NOTHING IS DROPPED. Late work moves forward, never out.       ║
║  Team: 1 developer (Aayush) + Kiro (mentor / tech lead)              ║
╚══════════════════════════════════════════════════════════════════════╝
```

Companion documents: `docs/ROADMAP.md` (phase index), `docs/requirements/SRS.md`,
`docs/design/*` (HLD, LLD, API, AUTH, schema). This file is the schedule.

---

## 0. Assumptions (confirm or correct)

| #  | Assumption                                                                                                                                                                                                                                                      | Impact if wrong                                                      |
| -- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------- |
| A1 | Weekly effort is 25 h: Mon-Fri 2.5 h each, Sat 6 h, Sun 6 h                                                                                                                                                                                                     | Below 25 h/week, later weeks shift forward (dates move, scope stays) |
| A2 | Some free time between 24 Dec and 1 Jan (used as buffer)                                                                                                                                                                                                        | Less buffer, more risk on Weeks 3-4                                  |
| A3 | CONFIRMED: you write all the code. When a kind of code becomes repetitive (you have written it at least once yourself, e.g. the 3rd DTO/mapper/CRUD endpoint), Kiro writes the rest of that kind                                                                | Uses most of the ~3 h/week slack in Weeks 1-4; watch Sunday hours    |
| A4 | Depth = "can build it and explain it", not expert level                                                                                                                                                                                                         | Expert depth needs production experience, not a schedule             |
| A5 | Stage 1 builds Release 1 business scope from SRS. ALL Release 2/3 business features (partner sellers, order splitting, drivers and trips, delivery OTP, live location, returns and refunds, reconciliation and cleanup jobs) are built in Stage 2 (Weeks 12-14) | None: they are scheduled, not removed                                |
| A6 | Databases: `commercelab` DB inside your `learn-postgres`, topics in `learn-kafka`. Redis runs in a NEW container created for CommerceLab (CONFIRMED). Kiro asks before every command against them                                                         | Per company-safety rules                                             |
| A7 | App on port 9080. Nginx on 8088. Fake shipping service on 9090                                                                                                                                                                                                  | Port clashes need re-planning                                        |
| A8 | Kubernetes, cloud deployment + HTTPS, real payment gateway (test mode), file uploads, email, MongoDB, Elasticsearch, Spring Batch, WebFlux, GraphQL, gRPC are all scheduled (Weeks 13-18)                                                                       | Cloud hosting may cost a little money: your decision in Week 17      |
| A9 | CONFIRMED: the monolith is split into microservices AFTER the full SRS scope is built (after R10, Week 14) and BEFORE Kubernetes (Weeks 15-16)                                                                                                                  | Splitting earlier makes Weeks 12-14 ~50% slower                      |

---

## 1. Project Overview

**What it is.** A backend for an Amazon-like shop: customers browse products,
fill a cart, check out, pay (simulated gateway), and track orders. Admins and
staff manage catalogue, stock and shipments. No frontend; Postman is the client.

**Objectives.**

1. Learn, hands-on, the tools a real Spring backend developer uses.
2. Build one coherent system instead of disconnected tutorials.
3. Be able to explain every layer end to end (interview-ready).

**Stage 1 deliverables (by 28 Feb 2027).**

- Modular-monolith Spring Boot app on GitHub (`aaysush/commercelab`).
- PostgreSQL schema managed by Flyway.
- Secured REST API (JWT, roles) with Swagger docs and a Postman collection.
- Redis caching, Kafka events with outbox, scheduled jobs, AOP audit log.
- Test suite (unit + integration with Testcontainers), JaCoCo report, load test.
- Docker Compose stack behind Nginx, GitHub Actions CI.
- Prometheus + Grafana dashboards, distributed tracing.
- One extracted microservice (notification) behind Spring Cloud Gateway.

**Stage 2 deliverables (by 21 Mar 2027), still a monolith.**

- Full SRS scope: partner sellers, order splitting, drivers and trips, delivery OTP,
  live location, returns, replacements and refunds, reconciliation and cleanup jobs.
- Real-world integrations: Razorpay/Stripe test mode, email, file uploads (S3-style).
- MongoDB for location history and audit (polyglot persistence).

**Stage 3 deliverables (by 18 Apr 2027).**

- Monolith migrated to microservices (strangler fig): user, catalog, inventory,
  order, payment, shipping, notification, report; database per service.
- Eureka discovery, Config Server, API Gateway, checkout saga, contract tests,
  tracing across all services.
- All services on Kubernetes; deployed to the cloud with domain and HTTPS.
- Hands-on with the wider ecosystem: Elasticsearch, Spring Batch, WebFlux, GraphQL, gRPC.

**Target architecture (end of Week 16).**

```
                          Client (Postman)
                                │
                              Nginx
                                │
                          API Gateway ──── Eureka ──── Config Server
   ┌──────────┬──────────┬──────┴────┬──────────┬──────────┬──────────┐
   v          v          v           v          v          v          v
 user     catalog    inventory     order     payment   shipping    report
   │          │          │           │          │          │          │
  DB         DB         DB          DB         DB      DB+Mongo   read DB
   └──────────┴──────────┴─────── Kafka ───────┴──────────┴──────────┘
                                    │
                          notification-service
```

**Major phases.**

```
 R0 ✓  Phase 0-1   Requirements + Design          (done before this plan)
 R1 ◉  Phase 2-4   Foundation, Core Java, Spring  (Weeks 1-2)
 R2 ○  Phase 5-6   Database + REST MVP            (Weeks 3-5)
 R3 ○  Phase 7-8   Transactions + Security        (Weeks 6-7)
 R4 ○  Phase 9-10  Redis + Kafka                  (Weeks 7-8)
 R5 ○  Phase 11-12 Concurrency + Advanced Spring  (Week 9)
 R6 ○  Phase 13    Testing                        (Week 10)
 R7 ○  Phase 14    Docker, Nginx, CI/CD           (Weeks 10-11)
 R8 ○  Phase 15    Observability + Microservice   (Week 11)
 ──────────────────────────────────────────────── Stage 2 ─────────
 R9  ○ SRS Release 2   Partners, shipments, drivers, live location (Weeks 12-13)
 R10 ○ SRS Release 3   Returns, refunds, real integrations          (Week 14)
 ──────────────────────────────────────────────── Stage 3 ─────────
 R11 ○ Microservices   Split, discovery, config, saga, contracts    (Weeks 15-16)
 R12 ○ Production      Kubernetes, cloud, HTTPS                     (Week 17)
 R13 ○ Ecosystem       Elasticsearch, Batch, WebFlux, GraphQL, gRPC (Week 18)
```

---

## 2. Master Project Timeline

| Release                          | Phases  | Start                   | End                             | Duration   |
| -------------------------------- | ------- | ----------------------- | ------------------------------- | ---------- |
| R1 Foundation                    | 3, 4    | Sat 12 Dec 2026         | Sun 27 Dec 2026                 | 16 days    |
| R2 MVP                           | 5, 6    | Mon 28 Dec 2026         | Sun 17 Jan 2027                 | 3 weeks    |
| R3 Reliable + secure             | 7, 8    | Mon 18 Jan 2027         | Sun 31 Jan 2027 (security part) | 2 weeks    |
| R4 Redis + Kafka                 | 9, 10   | Mon 25 Jan 2027 (Redis) | Sun 07 Feb 2027                 | ~1.5 weeks |
| R5 Advanced                      | 11, 12  | Mon 08 Feb 2027         | Sun 14 Feb 2027                 | 1 week     |
| R6 Testing                       | 13      | Mon 15 Feb 2027         | Sun 21 Feb 2027                 | 1 week     |
| R7 Deployment                    | 14      | Mon 15 Feb 2027         | Fri 26 Feb 2027                 | ~1.5 weeks |
| R8 Observability                 | 15      | Mon 22 Feb 2027         | Sun 28 Feb 2027                 | 1 week     |
| R9 SRS Release 2                 | Stage 2 | Mon 01 Mar 2027         | Sun 14 Mar 2027                 | 2 weeks    |
| R10 SRS Release 3 + integrations | Stage 2 | Mon 15 Mar 2027         | Sun 21 Mar 2027                 | 1 week     |
| R11 Microservices migration      | Stage 3 | Mon 22 Mar 2027         | Sun 04 Apr 2027                 | 2 weeks    |
| R12 Production deployment        | Stage 3 | Mon 05 Apr 2027         | Sun 11 Apr 2027                 | 1 week     |
| R13 Ecosystem topics             | Stage 3 | Mon 12 Apr 2027         | Sun 18 Apr 2027                 | 1 week     |

---

## 3. Detailed Weekly Breakdown

Every week ends with a **Sunday checkpoint**: `mvn ... clean verify` green,
commit pushed, and a 5-minute explain-back to Kiro.

Build command (always):
`mvn "-Dmaven.repo.local=C:\Users\AayushPandey\.m2-commercelab\repository" clean verify`

---

### ▌WEEK 01 · Sat 12 Dec → Sun 20 Dec 2026 · Phase 3 Core Java

**Objective.** A plain-Java domain model with business rules and unit tests. No Spring.

**Tasks.**

- [X] `Product` with validation, `equals`/`hashCode` on SKU, test
- [X] `PaymentStatus`, `FulfilmentStatus` enums with tests
- [ ] `Money`: add `equals`, `hashCode`, `toString`, `isGreaterThan`, `subtract` (no negatives)
- [ ] `OrderItem`: snapshot of SKU, name, unit price, quantity; `lineTotal()`
- [ ] `Order`: `List<OrderItem>`, `addItem`, `total()` using a Stream `reduce`, `findItem(sku)` returning `Optional`
- [ ] `Order` status moves through enum rules; illegal move throws `InvalidStatusTransitionException`
- [ ] `Payment`: INITIATED → OTP_PENDING → SUCCESS / FAILED, idempotency key, attempt counter
- [ ] `User` with `Set<Role>` (`EnumSet`), `Address` as a `record`
- [ ] `Cart`: `Map<String, Integer>` (SKU → quantity), merge on add, remove on zero
- [ ] Strategy pattern: `DiscountPolicy` interface, `PercentageDiscount`, `FlatDiscount`
- [ ] Sort order items with a `Comparator` (by line total, then name)
- [ ] Mini exercises (outside `domain`, in tests): `Deque`, generics with a bounded type, varargs

**Technical activities.** Encapsulation, immutability, interfaces, enums with
behaviour, records, collections, Streams, Optional, custom exceptions, JUnit 5.

**Output.** `com.commercelab.domain` package with 9+ classes and 25+ tests.

**Depends on.** Phase 2 project (✓).

**Definition of Done.**

- Build green, ≥25 tests passing.
- You can explain: why `Money` uses `BigDecimal`, why `equals`/`hashCode` go together,
  why `Order` copies product data (snapshot).

**Deadline.** ◆ Sun 20 Dec 2026, 21:00.

---

### ▌WEEK 02 · Mon 21 Dec → Sun 27 Dec 2026 · Phase 4 Spring Core

**Objective.** Spring creates and wires the objects. Real module packages, in-memory storage.

**Tasks.**

- [ ] Fix `application-dev.yaml` (remove `server.port: 9081` and repeated name)
- [ ] Create module packages per LLD: `user`, `product` each with `api`, `web`, `service`, `repository`
- [ ] `ProductRepository` interface + `InMemoryProductRepository` (`ConcurrentHashMap`)
- [ ] `ProductService` with constructor injection; business rules from Week 1 classes
- [ ] `ProductController`: `GET /api/v1/products`, `GET /api/v1/products/{sku}`, `POST /api/v1/products`
- [ ] Request/response DTOs as `record`s; simple mapper class
- [ ] `@Configuration` class exposing a `Clock` `@Bean` (testable time)
- [ ] `@ConfigurationProperties("commercelab")` for app settings (page size, OTP length)
- [ ] `@Profile("dev")` bean that seeds sample products at startup
- [ ] Demonstrate `@Qualifier` / `@Primary` with two `DiscountPolicy` beans
- [ ] Same structure for `user` module (register user in memory, get by id)
- [ ] Unit tests for services (fake repository), one `@SpringBootTest` context test

**Technical activities.** IoC, ApplicationContext, bean lifecycle (`@PostConstruct`),
component scan, stereotypes, DTO vs domain object.

**Output.** App runs on 9080; products and users served from memory via REST.

**Depends on.** Week 1 domain classes.

**Definition of Done.**

- Postman: create product → 201, get it → 200, unknown SKU → 404.
- You can explain who creates `ProductService` and why there is no `new` for it.

**Deadline.** ◆ Sun 27 Dec 2026.

---

### ▌WEEK 03 · Mon 28 Dec 2026 → Sun 03 Jan 2027 · Phase 5 Database (part 1)

**Objective.** Real persistence for identity and catalogue.

**Tasks.**

- [ ] (Ask first) Create database `commercelab` and app user in `learn-postgres`
- [ ] Add dependencies: `spring-boot-starter-data-jpa`, `postgresql`, `flyway-core`, `flyway-database-postgresql`
- [ ] `application-dev.yaml`: datasource URL, user, `${DB_PASSWORD}`, Hikari pool size, `ddl-auto: validate`
- [ ] Flyway `V1__identity.sql` and `V2__product.sql` from `docs/design/schema/`
- [ ] JPA entities: `User`, `UserRole`, `UserPersonalDetails`, `Address`, `Category`, `Product`, `ProductVariant`
- [ ] Relationships: `@OneToMany`/`@ManyToOne` (product → variants), `@ManyToMany` via join entity for roles
- [ ] JSONB variant attributes mapped (`@JdbcTypeCode(SqlTypes.JSON)`)
- [ ] Spring Data repositories replace in-memory ones; delete `InMemory*`
- [ ] Derived queries (`findBySku`), one JPQL `@Query`, one native query
- [ ] Pagination and sorting with `Pageable` on product list
- [ ] Reproduce the N+1 problem with SQL logging, then fix it with `@EntityGraph` or `JOIN FETCH`

**Technical activities.** Keys, constraints, indexes, persistence context, entity
lifecycle, lazy vs eager, HikariCP, migrations.

**Output.** Catalogue and users stored in PostgreSQL; schema created only by Flyway.

**Depends on.** Week 2 layers; DB access approved.

**Definition of Done.**

- Fresh DB → app start → Flyway applies V1, V2 → `flyway_schema_history` shows 2 rows.
- Product list endpoint returns paged JSON from the database.
- You can explain what SQL Hibernate sent for one request.

**Deadline.** Sun 03 Jan 2027. ⚠ Holiday week; good buffer if you have free days.

---

### ▌WEEK 04 · Mon 04 Jan → Sun 10 Jan 2027 · Phase 5 (part 2) + Phase 6 (part 1)

**Objective.** Inventory schema plus the first production-quality APIs.

**Tasks.**

- [ ] Flyway `V3__inventory.sql`, `V4__cart.sql`; entities `Location`, `StockLevel`, `StockMovement`
- [ ] JPA auditing: `created_at`, `updated_at` via `@CreatedDate`, `@LastModifiedDate`
- [ ] Product search/filter with `Specification` (category, price range, text, in stock)
- [ ] `POST /api/v1/auth/register` with `@Valid` DTO, password hashed using `spring-security-crypto` BCrypt
- [ ] Category and product admin CRUD (`POST`, `PUT`, `PATCH`, `DELETE`) per `API.md`
- [ ] Custom validator annotation (e.g. `@ValidSku`)
- [ ] `@RestControllerAdvice` producing the standard error format from `API.md`
- [ ] Correct status codes: 201, 200, 204, 400, 404, 409; `Location` header on create
- [ ] springdoc OpenAPI: Swagger UI at `/swagger-ui.html`
- [ ] Postman collection v1 committed under `docs/postman/`

**Technical activities.** REST design, HTTP semantics, validation, central error handling.

**Output.** Catalogue, search and registration APIs, documented in Swagger.

**Depends on.** Week 3 entities and repositories.

**Definition of Done.**

- Invalid register request → 400 with field errors in standard format.
- Duplicate email → 409. Filtered search returns correct page.

**Deadline.** Sun 10 Jan 2027.

---

### ▌WEEK 05 · Mon 11 Jan → Sun 17 Jan 2027 · Phase 6 (part 2) · MVP

**Objective.** The full shopping flow works end to end.

**Tasks.**

- [ ] Cart APIs: add item, change quantity, remove, view with totals (variant price)
- [ ] Wishlist APIs: add, remove, list
- [ ] Coupon entity + validation (expiry, min order value, usage limit) using `DiscountPolicy`
- [ ] Flyway `V5__order.sql`, `V6__payment.sql`, `V7__shipping.sql`
- [ ] Checkout: create order (UNPAID / UNFULFILLED, `expires_at`), copy snapshots, reserve stock
- [ ] `Idempotency-Key` header on checkout and payment; repeat request returns the first result
- [ ] Simulated payment: initiate → OTP generated → `POST /payments/{id}/verify-otp`
- [ ] Spring event `PaymentSucceeded` / `PaymentFailed` → `order` listener updates `payment_status`
- [ ] Order history, order detail, reorder list
- [ ] Staff endpoint: update shipment status (PACKED → IN_TRANSIT → DELIVERED)
- [ ] Postman collection v2 runs the full flow in order

**Technical activities.** Module boundaries via `api` packages, events vs direct calls,
snapshots, idempotency.

**Output.** ◆ Working MVP (Release 2 milestone).

**Depends on.** Week 4 catalogue, inventory schema, error handling.

**Definition of Done.**

- Postman runner: register → browse → cart → checkout → verify OTP → order shows PAID.
- Same `Idempotency-Key` twice → one order only.

**Deadline.** ◆ Sun 17 Jan 2027.

---

### ▌WEEK 06 · Mon 18 Jan → Sun 24 Jan 2027 · Phase 7 + Phase 8 (part 1)

**Objective.** Checkout is safe under failure and concurrency; login works.

**Tasks.**

- [ ] Define `@Transactional` boundaries in services (not controllers); `readOnly` for queries
- [ ] Rollback rules: checked vs unchecked exceptions, `rollbackFor`
- [ ] Propagation demo: `REQUIRES_NEW` for a failure log that must survive rollback
- [ ] Isolation demo test: READ COMMITTED vs REPEATABLE READ
- [ ] Race-condition test: 2 threads buy the last item → reproduce overselling
- [ ] Fix with pessimistic lock (`@Lock(PESSIMISTIC_WRITE)`) on stock row
- [ ] Add `@Version` optimistic locking on `StockLevel`; handle `OptimisticLockException` → 409
- [ ] `@Scheduled` expiry job: cancel expired UNPAID orders, release reserved stock
- [ ] Payment failure path: release stock, order stays UNPAID until expiry or retry
- [ ] Security start: `SecurityFilterChain` (stateless), `UserDetailsService` from DB
- [ ] `POST /api/v1/auth/login` via `AuthenticationManager` (returns placeholder until JWT)

**Technical activities.** Transactions, locking, idempotency, scheduling, filter chain.

**Output.** Concurrency-safe checkout; authenticated login.

**Depends on.** Week 5 checkout flow.

**Definition of Done.**

- Race test passes: exactly 1 of 2 parallel buyers succeeds; stock never negative.
- Expiry job releases stock in a test with a fixed `Clock`.

**Deadline.** Sun 24 Jan 2027. ⚠ Hardest concepts of the project.

---

### ▌WEEK 07 · Mon 25 Jan → Sun 31 Jan 2027 · Phase 8 (part 2) + Phase 9 Redis

**Objective.** Fully secured API; Redis for cache and temporary data.

**Tasks.**

- [ ] JWT access token (15 min) with `uid` and roles claims; signing key from env var
- [ ] `JwtAuthenticationFilter` (`OncePerRequestFilter`) placed before username filter
- [ ] Refresh tokens: stored hashed, rotated on use, revoked on logout
- [ ] Authorization matrix from `API.md`: URL rules + `@PreAuthorize` on admin/staff methods
- [ ] Custom 401 (`AuthenticationEntryPoint`) and 403 (`AccessDeniedHandler`) JSON
- [ ] CORS config; CSRF disabled with written reason (stateless API)
- [ ] Security tests: anonymous → 401, customer on admin route → 403
- [ ] (Ask first) Create `commercelab-redis` container
- [ ] `spring-boot-starter-data-redis`; `@EnableCaching`
- [ ] `@Cacheable` product detail, `@CacheEvict` on update; TTL 10 min
- [ ] Move payment OTP to Redis with 5-min TTL
- [ ] Login rate limit: `INCR` + `EXPIRE` (5 tries / 15 min) → 429
- [ ] Redis lock (`SET NX PX`) so only one instance runs the expiry job

**Technical activities.** Authentication vs authorization, tokens, filters, caching,
TTL, invalidation, distributed locks.

**Output.** ◆ Reliable + secure backend (Release 3 milestone) with Redis.

**Depends on.** Week 6 login; Redis container approved.

**Definition of Done.**

- All non-public endpoints reject missing/expired tokens.
- Second product GET does not hit PostgreSQL (visible in SQL log).
- OTP expires after TTL.

**Deadline.** ◆ Sun 31 Jan 2027.

---

### ▌WEEK 08 · Mon 01 Feb → Sun 07 Feb 2027 · Phase 10 Kafka

**Objective.** Replace in-process events with Kafka; reliable event delivery.

**Tasks.**

- [ ] (Ask first) Create topics in `learn-kafka`: `order-events`, `payment-events`, `notification-events`, plus DLTs
- [ ] `spring-kafka`; JSON serializer/deserializer with trusted packages
- [ ] Producer: `KafkaTemplate`, message key = `orderId` (keeps order per partition)
- [ ] Consumers with `@KafkaListener`, consumer group per module
- [ ] Manual acknowledgment; explain offsets and rebalancing
- [ ] Retries with backoff (`@RetryableTopic`), dead-letter topic, DLT handler logs
- [ ] Idempotent consumer: `processed_events` table, skip duplicates
- [ ] Transactional outbox: `outbox_events` table written in same DB transaction; scheduled publisher sends and marks sent
- [ ] `payment → order` now via Kafka; `order` emits `OrderCreated`, `OrderPaid`
- [ ] Notification module consumes events, stores `notifications` rows (simulated send)

**Technical activities.** Topics, partitions, consumer groups, offsets, at-least-once,
eventual consistency, outbox.

**Output.** ◆ Event-driven order processing (Release 4 milestone).

**Depends on.** Week 5 events, Week 6 transactions.

**Definition of Done.**

- Kill the app after checkout, restart: outbox still publishes, order becomes PAID.
- Same event delivered twice → processed once.
- Poison message lands in DLT.

**Deadline.** ◆ Sun 07 Feb 2027. ⚠ Debugging serialization and offsets is slow.

---

### ▌WEEK 09 · Mon 08 Feb → Sun 14 Feb 2027 · Phase 11 + Phase 12 + External API

**Objective.** Concurrency, AOP, resilience, and calling another system over HTTP.

**Tasks.**

- [ ] Report module: SQL views for sales by day/region/category (SELECT-only DB user)
- [ ] Dashboard endpoint builds 4 reports in parallel with `CompletableFuture` on a custom `ExecutorService`
- [ ] Exercise tests: `AtomicInteger`, `ConcurrentHashMap`, `CountDownLatch`, `synchronized` vs lock
- [ ] `@Async` for notification sending with a configured `ThreadPoolTaskExecutor`
- [ ] Custom `@Audited` annotation + `@Aspect` writing to `audit_log` table
- [ ] Timing/logging aspect; demonstrate the self-invocation proxy trap
- [ ] Servlet `Filter` adding a correlation id (MDC); `HandlerInterceptor` for request logging
- [ ] Fake shipping-rate service: tiny Spring Boot app on port 9090 (`shipping-rate-service/`)
- [ ] Call it with `RestClient` (connect/read timeouts)
- [ ] Resilience4j: circuit breaker, retry, time limiter, rate limiter, fallback rate
- [ ] Patterns: `CheckoutFacade`, validation chain (Chain of Responsibility) before checkout

**Technical activities.** Threads, pools, futures, proxies, aspects, filters vs
interceptors, resilience patterns.

**Output.** Dashboard, audit log, resilient external call.

**Depends on.** Week 8 notifications; Week 5 orders (report data).

**Definition of Done.**

- Dashboard is measurably faster in parallel than sequential (logged timings).
- Stop shipping service → circuit opens → fallback returned, no 500.
- Admin actions appear in `audit_log`.

**Deadline.** Sun 14 Feb 2027. ⚠ Overloaded week; spill-over rule in Section 8.

---

### ▌WEEK 10 · Mon 15 Feb → Sun 21 Feb 2027 · Phase 13 + Phase 14 (part 1)

**Objective.** Professional test suite; app runs in containers.

**Tasks.**

- [ ] Mockito unit tests for every service's main paths and error branches
- [ ] `@WebMvcTest` controller tests with MockMvc (validation, status codes, error JSON)
- [ ] Security tests with `@WithMockUser` and real JWT
- [ ] `@DataJpaTest` with Testcontainers PostgreSQL (Flyway runs in test)
- [ ] `@SpringBootTest` integration: checkout with Testcontainers Kafka + Redis
- [ ] WireMock test for shipping-rate client (timeouts, 500s)
- [ ] JaCoCo report; target ≥70% line coverage on `service` packages
- [ ] Gatling (Java DSL) load test: product search + checkout, record p95 latency
- [ ] Multi-stage `Dockerfile` (Maven build stage → JRE 17 runtime stage), non-root user
- [ ] `docker-compose.yml`: app, PostgreSQL, Redis, Kafka (all `commercelab-*` containers), `.env` not committed

**Technical activities.** Test pyramid, test slices, containers in tests, coverage,
images, layers, volumes, networks.

**Output.** ◆ Tested and containerized app (Release 6 milestone).

**Depends on.** Weeks 3-9 features.

**Definition of Done.**

- `clean verify` runs all tests green (Docker Desktop running).
- `docker compose up` → health endpoint UP inside the stack.

**Deadline.** ◆ Sun 21 Feb 2027.

---

### ▌WEEK 11 · Mon 22 Feb → Sun 28 Feb 2027 · Phase 14 (part 2) + Phase 15

**Objective.** Production-style operations and the first microservice.

**Tasks.**

- [ ] Nginx container: reverse proxy 8088 → app, gzip, request size limit, basic rate limit
- [ ] GitHub Actions: build + test on push and PR; build Docker image
- [ ] Spring Actuator (health, info, metrics), secure non-health endpoints
- [ ] Micrometer → Prometheus scrape; custom metrics (orders created, payment failures)
- [ ] Grafana dashboard: request rate, p95 latency, errors, JVM memory, business metrics
- [ ] JSON structured logs with correlation id
- [ ] OpenTelemetry tracing → Zipkin or Jaeger; trace one checkout across app and Kafka
- [ ] Extract `notification` into its own service (own DB schema, consumes Kafka)
- [ ] Spring Cloud Gateway in front of monolith + notification service
- [ ] Final: README (run instructions, architecture diagram link), tag `v1.0.0`

**Technical activities.** Reverse proxy, CI, metrics, dashboards, tracing, service extraction, gateway.

**Output.** ◆ Stage 1 complete: all 15 roadmap phases (Release 8 milestone).

**Depends on.** Week 10 containers and tests.

**Definition of Done.** Section 9 "Stage 1" checklist fully ticked.

**Deadline.** ◆ Sun 28 Feb 2027. Thu 25 → Sun 28 Feb reserved partly as buffer.

---

## ─────────── STAGE 2 · MARCH 2027 · Full SRS scope (still a monolith) ───────────

Stage 2 builds every remaining business feature inside the monolith. Same rules:
you write the code, Sunday checkpoint, build green, explain-back.

---

### ▌WEEK 12 · Mon 01 Mar → Sun 07 Mar 2027 · Partner sellers + order splitting

**Objective.** CommerceLab becomes a marketplace (SRS FR-3, FR-15, FR-35, FR-45 to FR-48).

**Tasks.**

- [ ] Flyway: `partners`, `business_accounts`, `business_members` per `identity.sql`
- [ ] Signup as PARTNER_SELLER → status PENDING_APPROVAL; admin approve/reject endpoints
- [ ] Ownership authorization: partner edits only own products (`@PreAuthorize` with a bean check, e.g. `@productSecurity.isOwner(...)`)
- [ ] Partner locations; partner manages stock only at own locations
- [ ] STORE_BUYER role: wholesale buyer flow (pricing tiers per open question 3; decide in this week)
- [ ] Order splitting: one shipment per fulfilment location at checkout
- [ ] Fulfilment status derived from all shipments (DELIVERED only when all are)
- [ ] Partner views orders/shipments containing their products; marks shipment PACKED
- [ ] Commission per partner item; profit rule from HLD
- [ ] Kafka: `ShipmentCreated` events per shipment

**Technical activities.** Ownership-based (row-level) authorization, aggregate status
derivation, multi-tenant style data access.

**Output.** Partner marketplace with split shipments.

**Depends on.** Stage 1 (security, Kafka, orders).

**Definition of Done.**

- Partner A editing partner B's product → 403.
- Order with warehouse item + partner item → 2 shipments; order DELIVERED only after both.

**Deadline.** Sun 07 Mar 2027.

---

### ▌WEEK 13 · Mon 08 Mar → Sun 14 Mar 2027 · Drivers, trips, live location, MongoDB

**Objective.** Delivery operations (SRS FR-36 to FR-44).

**Tasks.**

- [ ] Full shipment state machine from `STATE_MACHINES.md` (CREATED → … → DELIVERED / FAILED)
- [ ] Trips: admin/warehouse staff group shipments into a trip with one driver + vehicle
- [ ] Driver APIs: my trips only, truck load, update item status
- [ ] Delivery OTP: generated for customer, driver must enter it; wrong OTP rejected
- [ ] Live location: driver posts coordinates every ~15 s; latest stored in Redis
- [ ] (Ask first) `commercelab-mongo` container; location history in MongoDB with Spring Data MongoDB
- [ ] Customer fetches latest location of own shipment only; "no location yet" response
- [ ] Scheduled cleanup job: delete old location history (TTL index or job)
- [ ] Payment reconciliation job: find INITIATED/OTP_PENDING payments past timeout, resolve them
- [ ] Decide open question 4 (where history lives) and record it in HLD

**Technical activities.** State machines, high-write data, Redis + MongoDB polyglot
persistence, scheduled maintenance jobs.

**Output.** Drivers deliver with OTP; customers track live location. ◆ SRS Release 2 complete.

**Depends on.** Week 12 shipments.

**Definition of Done.**

- Driver sees only own trips. Wrong OTP keeps shipment undelivered.
- Location history older than the limit is removed by the job.

**Deadline.** ◆ Sun 14 Mar 2027.

---

### ▌WEEK 14 · Mon 15 Mar → Sun 21 Mar 2027 · Returns, refunds, real integrations

**Objective.** After-sales flows and real external services (SRS FR-10, Release 3).

**Tasks.**

- [ ] Decide return rules (open question 2: time limit, who pays shipping)
- [ ] `return_requests` per item: REQUESTED → APPROVED → PICKED_UP → RECEIVED → REFUNDED / REPLACED
- [ ] Refunds: payment status PARTIALLY_REFUNDED / REFUNDED; stock back in on receipt
- [ ] Replacement creates a new shipment for the same item
- [ ] SUPPORT_AGENT endpoints: view orders, cancel, approve returns
- [ ] Razorpay (or Stripe) test mode behind the existing payment interface (Adapter pattern); verify webhook signature
- [ ] Email with Spring Mail to a local Mailpit container (order confirmation, password reset)
- [ ] Password reset flow with one-time token
- [ ] Product image upload: multipart endpoint → MinIO (S3-compatible) container; size/type validation
- [ ] Audit log moved to MongoDB (or kept in PostgreSQL with written reason)
- [ ] Tag `v2.0.0` (feature-complete monolith: the starting point for Stage 3)

**Technical activities.** Adapter pattern for gateways, webhooks and signatures,
multipart uploads, object storage, SMTP.

**Output.** ◆ Full SRS scope done (Release 3 business features).

**Depends on.** Week 13 shipments; Stage 1 payment module.

**Definition of Done.**

- Return on a non-DELIVERED order → rejected. Approved return → refund recorded once.
- Test-mode payment succeeds through Razorpay; forged webhook rejected.
- Uploaded image retrievable by URL; 20 MB file rejected.

**Deadline.** ◆ Sun 21 Mar 2027.

---

## ─────────── STAGE 3 · MICROSERVICES + PRODUCTION · Weeks 15-18 ───────────

The monolith is now feature-complete and fully tested. Stage 3 migrates it to
microservices the way companies do it (strangler fig: move one piece at a time,
everything keeps working), then runs it on Kubernetes and in the cloud.

Why now and not earlier: clean module boundaries (W2-5), Kafka + outbox (W8),
resilience (W9), tests as a safety net (W10), Docker (W10) and tracing (W11)
all exist, and every feature is built (W14).

---

### ▌WEEK 15 · Mon 22 Mar → Sun 28 Mar 2027 · Microservices I: extract services

**Objective.** Split catalog, inventory, payment and shipping out of the monolith,
each with its own database, behind a gateway.

**Tasks.**

- [ ] Service map: which module becomes which service, who owns which tables (short section in `HLD.md`)
- [ ] Maven multi-module build: parent POM, one module per service, shared `commercelab-events` library (event records only)
- [ ] Eureka server; every service registers and is found by name
- [ ] Spring Cloud Config Server (config files in a Git-backed folder); services read config at startup
- [ ] Gateway routes by path (`/api/v1/products/** → catalog-service`); JWT checked at the gateway
- [ ] Switch JWT signing to RS256 (private key in user module, public key for every service)
- [ ] Each service is an OAuth2 resource server and validates the JWT itself (zero trust)
- [ ] Strangler fig: move one route at a time from monolith to the new service; Postman suite after each move
- [ ] Extract `catalog-service`: own database, data migration script, Flyway per service
- [ ] Extract `inventory-service`: own database, reservation API, publishes `StockReserved` / `StockReleased`
- [ ] Extract `payment-service`: own database, OTP in Redis, publishes `PaymentSucceeded` / `PaymentFailed`
- [ ] Extract `shipping-service`: shipments, trips, live location (Redis + MongoDB)
- [ ] Service-to-service calls with Spring HTTP interface clients (`@HttpExchange`) + load balancing
- [ ] `docker-compose.yml` runs all services + infrastructure

**Technical activities.** Service boundaries, database per service, discovery,
central config, gateway routing, token validation across services, migration.

**Output.** Monolith + 5 services (incl. notification from W11) behind one gateway.

**Depends on.** Week 14 full scope; Weeks 8-11 Kafka, resilience, tests, Docker, tracing.

**Definition of Done.**

- Full Postman collection passes through the gateway with 4 extracted services running separately.
- No service reads another service's tables (each has its own DB user and schema).
- Stopping `catalog-service` gives a fast 503 from the gateway, not a hang.

**Deadline.** Sun 28 Mar 2027. ⚠ Most moving parts of the project.

---

### ▌WEEK 16 · Mon 29 Mar → Sun 04 Apr 2027 · Microservices II: order, saga, contracts

**Objective.** Finish the split and make checkout work across services without a
shared transaction.

**Tasks.**

- [ ] Extract `user-service` (signup, login, JWT issuing, roles, partners)
- [ ] Extract `order-service` (cart, checkout, orders, returns)
- [ ] `report-service` builds its own read model from Kafka events (no shared DB; CQRS idea)
- [ ] Checkout saga, orchestrated by `order-service`, with a saga state table:
  reserve stock → initiate payment → confirm reservation → create shipments
- [ ] Compensation steps: payment failed → release stock → cancel order; timeout → same
- [ ] Compare with choreography (shipping → notification flow already works that way)
- [ ] Outbox in every service that publishes; idempotent consumers in every service that listens
- [ ] Replace cross-service foreign keys with stored ids (closes open question 5)
- [ ] Contract tests with Spring Cloud Contract between `order-service` and `inventory-service`
- [ ] Resilience4j on every synchronous call: timeout, retry, circuit breaker, bulkhead
- [ ] Tracing: one checkout visible across gateway + 5 services in Zipkin/Jaeger
- [ ] Grafana: one dashboard row per service
- [ ] Retire the monolith; tag `v3.0.0`

**Technical activities.** Saga (orchestration vs choreography), compensation,
eventual consistency, CQRS read models, consumer-driven contracts, distributed tracing.

**Output.** ◆ CommerceLab runs fully as microservices.

**Depends on.** Week 15 services, discovery, config, gateway.

**Definition of Done.**

- Kill `payment-service` in the middle of a checkout → after restart the saga
  either completes or compensates; stock is never leaked or double-reserved.
- Changing a field in inventory's API breaks the contract test before deployment.
- One checkout trace shows spans from at least 5 services.

**Deadline.** ◆ Sun 04 Apr 2027. ⚠ Saga failure cases take time to test.

---

### ▌WEEK 17 · Mon 05 Apr → Sun 11 Apr 2027 · Kubernetes + cloud deployment

**Objective.** Run all CommerceLab services the way companies run them.

**Tasks.**

- [ ] Local cluster (kind or minikube) (ask before installing)
- [ ] Kubernetes per service: Deployment, Service, ConfigMap, Secret, liveness/readiness probes from Actuator
- [ ] Kustomize overlays (dev, prod) for all services
- [ ] Kubernetes service discovery vs Eureka: switch to Kubernetes Services and explain why Eureka is no longer needed
- [ ] Ingress → gateway; scale `catalog-service` to 3 replicas; prove the Redis job lock works with 2 `order-service` pods
- [ ] Rolling update of one service with zero downtime
- [ ] Choose host (business decision: AWS free tier, or a small VPS, cost)
- [ ] Deploy stack to the host; managed or containerized PostgreSQL
- [ ] Domain + HTTPS (Let's Encrypt) through Nginx
- [ ] Database backup script and one test restore
- [ ] GitHub Actions: deploy job on tag

**Technical activities.** Container orchestration, probes, config vs secrets,
TLS certificates, backups, continuous deployment.

**Output.** All services live on the internet over HTTPS; also run on local Kubernetes.

**Depends on.** Week 16 microservices; Stage 1 Docker, Nginx, CI.

**Definition of Done.**

- `https://<your-domain>/api/v1/health` → UP (through gateway).
- Killing one pod of any service does not stop the API.
- Backup restored into a fresh database successfully.

**Deadline.** Sun 11 Apr 2027.

---

### ▌WEEK 18 · Mon 12 Apr → Sun 18 Apr 2027 · Wider Spring ecosystem

**Objective.** Hands-on with the remaining tools real backend teams use. Each is
added to CommerceLab, not as a separate tutorial.

**Tasks.**

- [ ] Elasticsearch (~6 h): new `search-service` indexes products from catalog Kafka events; full-text search with typo tolerance
- [ ] Spring Batch (~5 h): nightly job exporting daily sales to CSV (reader → processor → writer, restartable)
- [ ] WebFlux (~5 h): reactive live-location stream endpoint (Server-Sent Events) with `Flux`
- [ ] GraphQL (~4 h): Spring for GraphQL read API for products and orders
- [ ] gRPC (~4 h): shipping-rate service rewritten as a gRPC server; `order-service` calls it via a stub

**Technical activities.** Search engines, batch processing, reactive programming,
alternative API styles.

**Output.** ◆ Project finished: full scope + ecosystem tour.

**Depends on.** Week 16 services, Week 13 live location, Week 9 shipping service.

**Definition of Done.** Section 9 checklists (all stages) fully ticked; tag `v3.1.0`.

**Deadline.** ◆ Sun 18 Apr 2027.

---

## 4. Weekly Visual Timeline

```
 WEEK 01 ──── WEEK 02 ──── WEEK 03 ──── WEEK 04 ──── WEEK 05 ──── WEEK 06
 12-20 Dec    21-27 Dec    28 Dec-3 Jan 4-10 Jan     11-17 Jan    18-24 Jan
    │            │            │            │            │            │
    v            v            v            v            v            v
 Core Java    Spring core  PostgreSQL   REST APIs    MVP flow     Transactions
 domain       DI + layers  JPA, Flyway  validation   checkout     locking, auth
    │            │            │            │            │            │
    ◉ ◆          ○ ◆          ○            ○            ○ ◆          ○ ⚠


 WEEK 07 ──── WEEK 08 ──── WEEK 09 ──── WEEK 10 ──── WEEK 11
 25-31 Jan    1-7 Feb      8-14 Feb     15-21 Feb    22-28 Feb
    │            │            │            │            │
    v            v            v            v            v
 JWT + Redis  Kafka        Concurrency  Testing      Nginx, CI
 roles, cache outbox, DLT  AOP, Res4j   Docker       metrics, μservice
    │            │            │            │            │
    ○ ◆          ○ ◆ ⚠        ○ ⚠          ○ ◆          ○ ◆

 ═══════════════════════════ STAGE 2 ═══════════════════════════

 WEEK 12 ──── WEEK 13 ──── WEEK 14
 1-7 Mar      8-14 Mar     15-21 Mar
    │            │            │
    v            v            v
 Partners     Drivers      Returns
 split ship.  live loc.    Razorpay
              MongoDB      email, S3
    │            │            │
    ○            ○ ◆          ○ ◆

 ═══════════════════════════ STAGE 3 ═══════════════════════════

 WEEK 15 ──── WEEK 16 ──── WEEK 17 ──── WEEK 18
 22-28 Mar    29 Mar-4 Apr 5-11 Apr     12-18 Apr
    │            │            │            │
    v            v            v            v
 Extract      Order svc    Kubernetes   Elasticsearch
 services     saga         cloud HTTPS  Batch, WebFlux
 Eureka,Cfg   contracts                 GraphQL, gRPC
    │            │            │            │
    ○ ⚠          ○ ◆ ⚠        ○ ⚠          ○ ◆ FINISH

 Legend:  ✓ Completed   ◉ In progress   ○ Pending   ◆ Major milestone   ⚠ Risk
```

---

## 5. Milestones & Checkpoints

| ID     | Milestone                       | Target     | Achievement                             | Required deliverables                                | Acceptance criteria                            |
| ------ | ------------------------------- | ---------- | --------------------------------------- | ---------------------------------------------------- | ---------------------------------------------- |
| M0 ✓  | Design complete                 | done       | SRS + all design docs                   | `docs/requirements`, `docs/design`               | Exists, reviewed                               |
| M1 ◆  | Domain model                    | Sun 20 Dec | Business rules in plain Java            | `domain` package, 25+ tests                        | Build green; explain snapshot + `BigDecimal` |
| M2 ◆  | Spring layers (R1)              | Sun 27 Dec | DI-wired modules                        | `user`, `product` modules, REST                  | 201/200/404 in Postman                         |
| M3     | Persistent catalogue            | Sun 10 Jan | DB-backed APIs                          | Flyway V1-V4, Swagger, error format                  | Fresh DB migrates; validation 400s             |
| M4 ◆  | MVP (R2)                        | Sun 17 Jan | Full shopping flow                      | Cart, checkout, payment, orders                      | Postman runner passes end to end               |
| M5 ◆  | Reliable + secure (R3)          | Sun 31 Jan | Safe checkout, JWT, Redis               | Locking, expiry job, JWT, cache                      | Race test passes; 401/403 correct              |
| M6 ◆  | Event-driven (R4)               | Sun 07 Feb | Kafka + outbox                          | Topics, consumers, DLT, outbox                       | Crash-restart test passes                      |
| M7     | Advanced (R5)                   | Sun 14 Feb | Concurrency, AOP, resilience            | Dashboard, audit, Resilience4j                       | Circuit breaker fallback works                 |
| M8 ◆  | Tested + containerized (R6)     | Sun 21 Feb | Test suite, Docker                      | Tests, JaCoCo, Gatling, Compose                      | ≥70% service coverage; stack starts           |
| M9 ◆  | Stage 1 complete (R7 + R8)      | Sun 28 Feb | All 15 phases done                      | Nginx, CI, Grafana, tracing, μservice               | Section 9 Stage 1 ticked                       |
| M10 ◆ | SRS Release 2 (R9)              | Sun 14 Mar | Marketplace + delivery                  | Partners, split shipments, trips, OTP, live location | Ownership 403s; wrong OTP rejected             |
| M11 ◆ | Full SRS scope (R10)            | Sun 21 Mar | After-sales + integrations              | Returns, refunds, Razorpay, email, uploads           | Refund once; forged webhook rejected           |
| M12    | Services extracted (R11 part 1) | Sun 28 Mar | 4 services + gateway, discovery, config | Service map, Eureka, Config Server, 4 services       | Postman suite passes via gateway               |
| M13 ◆ | Microservices complete (R11)    | Sun 04 Apr | Monolith retired                        | user + order services, saga, contracts, tracing      | Saga survives payment crash; `v3.0.0`        |
| M14    | Production deployment (R12)     | Sun 11 Apr | Live on internet                        | K8s manifests, cloud host, HTTPS, backups            | HTTPS health UP; pod kill survives             |
| M15 ◆ | Project finished (R13)          | Sun 18 Apr | Ecosystem tour                          | Elasticsearch, Batch, WebFlux, GraphQL, gRPC         | Section 9 all ticked; `v3.1.0`               |

**Weekly checkpoint ritual (every Sunday, 20 min).**

```
 1. Build green?            yes / no
 2. Definition of Done met? yes / partly / no
 3. Hours spent this week:  ___ / 25
 4. Explain-back to Kiro:   done / not done
 5. Commit pushed:          hash ______
 → If "no" on 1 or 2: apply the spill-over rule (Section 8)
```

---

## 6. Task Dependencies

**Critical path (each step blocks the next).**

```
 Domain model (W1)
      │
      v
 Spring layers + DTOs (W2)
      │
      v
 Flyway schema + JPA entities (W3)
      │
      v
 Repositories + error handling (W4)
      │
      v
 Cart → Checkout → Payment → Order events (W5)
      │
      v
 Transactions + locking + expiry job (W6)
      │
      v
 Security: login → JWT → roles (W6-W7)
      │
      v
 Kafka + outbox (W8)
      │
      v
 Integration tests with Testcontainers (W10)
      │
      v
 Docker Compose (W10) ──> Nginx + CI (W11) ──> Observability + μservice (W11)
      │
      v                                  ═══ Stage 2 ═══
 Partners + split shipments (W12)
      │
      v
 Trips → delivery OTP → live location (W13)
      │
      v
 Returns → refunds → replacements (W14)
      │
      v                                  ═══ Stage 3 ═══
 Service map → Eureka + Config + Gateway (W15)
      │
      v
 Extract catalog → inventory → payment → shipping (W15, one at a time)
      │
      v
 Extract user + order → checkout saga → contracts (W16)
      │
      v
 Kubernetes for all services → cloud + HTTPS (W17)
      │
      v
 Ecosystem topics (W18)
```

**Parallel tracks (can be done in any order inside their week).**

```
 W4:  Swagger setup   ║  custom validator  ║  Specification search
 W5:  Wishlist        ║  Coupons           ║  (after cart)
 W7:  Redis cache     ║  Redis OTP         ║  rate limiting      (independent of JWT)
 W9:  Reports+futures ║  AOP audit         ║  RestClient+Resilience4j
 W10: Mockito tests   ║  Dockerfile        ║  Gatling script
 W11: Prometheus/Grafana ║ Tracing ║ CI pipeline   (μservice extraction after Kafka is stable)
 W14: Returns flow    ║  Razorpay adapter  ║  Email  ║  Image uploads
 W15: Eureka server   ║  Config Server     ║  (then extractions, strictly one at a time)
 W16: Contract tests  ║  Report read model ║  Grafana per service   (after saga works)
 W18: Elasticsearch   ║  Spring Batch      ║  WebFlux ║ GraphQL ║ gRPC  (fully independent)
```

**Cross-week dependencies.**

```
 W1 DiscountPolicy ──────────> W5 Coupons
 W3 SQL logging ─────────────> W3 N+1 fix ───> W9 report queries
 W5 Spring events ───────────> W8 Kafka (replaces them)
 W6 Expiry job ──────────────> W7 Redis lock on the job
 W7 JWT ─────────────────────> W10 security tests, W11 gateway
 W9 Fake shipping service ───> W10 WireMock test
 W9 Correlation id filter ───> W11 structured logs + tracing
 W7 Redis ───────────────────> W13 latest driver location
 W8 Kafka events ────────────> W12 ShipmentCreated, W16 saga, W18 Elasticsearch indexing
 W8 Outbox + idempotency ────> W16 outbox in every service
 W9 Resilience4j ────────────> W15-16 every service-to-service call
 W9 Shipping service ────────> W18 gRPC version
 W5 Payment interface ───────> W14 Razorpay adapter
 W10 Tests + Postman ────────> W15 safety net after each extraction
 W11 Notification pilot ─────> W15 same recipe for the other services
 W11 Tracing ────────────────> W16 one trace across all services
 W11 Actuator ───────────────> W17 Kubernetes probes
```

---

## 7. Deadline & Progress Tracking

Priority: 🔴 Critical (blocks critical path) · 🟠 High · 🟡 Medium · 🟢 Low
Status: ✓ done · ◉ in progress · ○ pending

| #  | Task                                                       | Week | Start  | Deadline | Priority | Status |
| -- | ---------------------------------------------------------- | ---- | ------ | -------- | -------- | ------ |
| 1  | Product class + test                                       | 1    | 12 Dec | 20 Dec   | 🔴       | ✓     |
| 2  | Status enums + tests                                       | 1    | 12 Dec | 20 Dec   | 🔴       | ✓     |
| 3  | Money equals/hashCode/subtract                             | 1    | 12 Dec | 20 Dec   | 🔴       | ◉     |
| 4  | OrderItem + Order + total via streams                      | 1    | 14 Dec | 20 Dec   | 🔴       | ○     |
| 5  | Payment state rules + custom exceptions                    | 1    | 16 Dec | 20 Dec   | 🔴       | ○     |
| 6  | User, Address record, Cart map                             | 1    | 17 Dec | 20 Dec   | 🟠       | ○     |
| 7  | DiscountPolicy strategy                                    | 1    | 19 Dec | 20 Dec   | 🟠       | ○     |
| 8  | Collections/generics exercises                             | 1    | 19 Dec | 20 Dec   | 🟡       | ○     |
| 9  | Module packages + in-memory repo                           | 2    | 21 Dec | 27 Dec   | 🔴       | ○     |
| 10 | Product/user REST + DTOs                                   | 2    | 22 Dec | 27 Dec   | 🔴       | ○     |
| 11 | @Configuration, @Bean, properties, profiles                | 2    | 24 Dec | 27 Dec   | 🟠       | ○     |
| 12 | Create `commercelab` DB (ask first)                      | 3    | 28 Dec | 28 Dec   | 🔴       | ○     |
| 13 | Flyway V1-V2 + JPA entities                                | 3    | 28 Dec | 03 Jan   | 🔴       | ○     |
| 14 | Spring Data repos, paging, N+1 fix                         | 3    | 30 Dec | 03 Jan   | 🔴       | ○     |
| 15 | Flyway V3-V4 inventory + cart                              | 4    | 04 Jan | 10 Jan   | 🔴       | ○     |
| 16 | Registration + BCrypt                                      | 4    | 05 Jan | 10 Jan   | 🔴       | ○     |
| 17 | Catalogue CRUD + Specification search                      | 4    | 06 Jan | 10 Jan   | 🔴       | ○     |
| 18 | Validation + @RestControllerAdvice                         | 4    | 07 Jan | 10 Jan   | 🔴       | ○     |
| 19 | Swagger + Postman v1                                       | 4    | 09 Jan | 10 Jan   | 🟡       | ○     |
| 20 | Cart + wishlist APIs                                       | 5    | 11 Jan | 17 Jan   | 🔴       | ○     |
| 21 | Coupons                                                    | 5    | 12 Jan | 17 Jan   | 🟡       | ○     |
| 22 | Checkout + stock reservation + idempotency                 | 5    | 13 Jan | 17 Jan   | 🔴       | ○     |
| 23 | Simulated payment + OTP + events                           | 5    | 14 Jan | 17 Jan   | 🔴       | ○     |
| 24 | Order history + shipment status                            | 5    | 16 Jan | 17 Jan   | 🟠       | ○     |
| 25 | @Transactional boundaries + rollback                       | 6    | 18 Jan | 24 Jan   | 🔴       | ○     |
| 26 | Race test + pessimistic/optimistic locks                   | 6    | 19 Jan | 24 Jan   | 🔴       | ○     |
| 27 | Expiry @Scheduled job                                      | 6    | 21 Jan | 24 Jan   | 🔴       | ○     |
| 28 | SecurityFilterChain + login                                | 6    | 22 Jan | 24 Jan   | 🔴       | ○     |
| 29 | JWT + refresh tokens + filter                              | 7    | 25 Jan | 31 Jan   | 🔴       | ○     |
| 30 | Roles, @PreAuthorize, 401/403, CORS                        | 7    | 26 Jan | 31 Jan   | 🔴       | ○     |
| 31 | Redis container (ask first) + cache                        | 7    | 28 Jan | 31 Jan   | 🟠       | ○     |
| 32 | Redis OTP, rate limit, job lock                            | 7    | 29 Jan | 31 Jan   | 🟠       | ○     |
| 33 | Kafka topics, producer, consumers                          | 8    | 01 Feb | 07 Feb   | 🔴       | ○     |
| 34 | Retries, DLT, idempotent consumer                          | 8    | 03 Feb | 07 Feb   | 🔴       | ○     |
| 35 | Transactional outbox                                       | 8    | 04 Feb | 07 Feb   | 🔴       | ○     |
| 36 | Notification consumer                                      | 8    | 06 Feb | 07 Feb   | 🟠       | ○     |
| 37 | Reports + CompletableFuture dashboard                      | 9    | 08 Feb | 14 Feb   | 🟠       | ○     |
| 38 | @Async + concurrency exercises                             | 9    | 09 Feb | 14 Feb   | 🟡       | ○     |
| 39 | AOP audit + filter/interceptor                             | 9    | 10 Feb | 14 Feb   | 🟠       | ○     |
| 40 | Shipping service + RestClient + Resilience4j               | 9    | 11 Feb | 14 Feb   | 🟠       | ○     |
| 41 | Facade + chain patterns                                    | 9    | 13 Feb | 14 Feb   | 🟢       | ○     |
| 42 | Mockito + MockMvc + security tests                         | 10   | 15 Feb | 21 Feb   | 🔴       | ○     |
| 43 | Testcontainers + WireMock + JaCoCo                         | 10   | 16 Feb | 21 Feb   | 🔴       | ○     |
| 44 | Gatling load test                                          | 10   | 18 Feb | 21 Feb   | 🟡       | ○     |
| 45 | Dockerfile + Compose                                       | 10   | 19 Feb | 21 Feb   | 🔴       | ○     |
| 46 | Nginx + GitHub Actions                                     | 11   | 22 Feb | 28 Feb   | 🔴       | ○     |
| 47 | Actuator, Prometheus, Grafana                              | 11   | 23 Feb | 28 Feb   | 🟠       | ○     |
| 48 | Structured logs + OpenTelemetry tracing                    | 11   | 24 Feb | 28 Feb   | 🟠       | ○     |
| 49 | Notification microservice + Gateway                        | 11   | 25 Feb | 28 Feb   | 🟠       | ○     |
| 50 | README + tag v1.0.0                                        | 11   | 27 Feb | 28 Feb   | 🔴       | ○     |
|    | **── Stage 2 ──**                                |      |        |          |          |        |
| 51 | Partner signup, approval, ownership checks                 | 12   | 01 Mar | 07 Mar   | 🔴       | ○     |
| 52 | Partner stock, orders, commission; STORE_BUYER             | 12   | 03 Mar | 07 Mar   | 🟠       | ○     |
| 53 | Order splitting into shipments + derived status            | 12   | 04 Mar | 07 Mar   | 🔴       | ○     |
| 54 | Shipment state machine + trips + driver APIs               | 13   | 08 Mar | 14 Mar   | 🔴       | ○     |
| 55 | Delivery OTP                                               | 13   | 10 Mar | 14 Mar   | 🔴       | ○     |
| 56 | Live location: Redis latest + MongoDB history              | 13   | 11 Mar | 14 Mar   | 🟠       | ○     |
| 57 | Cleanup job + payment reconciliation job                   | 13   | 13 Mar | 14 Mar   | 🟠       | ○     |
| 58 | Returns, replacements, refunds, support agent              | 14   | 15 Mar | 21 Mar   | 🔴       | ○     |
| 59 | Razorpay test mode + webhook signature                     | 14   | 17 Mar | 21 Mar   | 🟠       | ○     |
| 60 | Email (Mailpit) + password reset                           | 14   | 18 Mar | 21 Mar   | 🟠       | ○     |
| 61 | Image upload to MinIO                                      | 14   | 19 Mar | 21 Mar   | 🟡       | ○     |
| 62 | Tag v2.0.0 (feature-complete monolith)                     | 14   | 21 Mar | 21 Mar   | 🔴       | ○     |
|    | **── Stage 3 ──**                                |      |        |          |          |        |
| 63 | Service map + Maven multi-module + events library          | 15   | 22 Mar | 28 Mar   | 🔴       | ○     |
| 64 | Eureka + Config Server + gateway routing                   | 15   | 22 Mar | 28 Mar   | 🔴       | ○     |
| 65 | RS256 JWT + resource server in every service               | 15   | 23 Mar | 28 Mar   | 🔴       | ○     |
| 66 | Extract catalog + inventory (own DBs)                      | 15   | 24 Mar | 28 Mar   | 🔴       | ○     |
| 67 | Extract payment + shipping (own DBs)                       | 15   | 26 Mar | 28 Mar   | 🔴       | ○     |
| 68 | Extract user + order services                              | 16   | 29 Mar | 04 Apr   | 🔴       | ○     |
| 69 | Checkout saga + compensation                               | 16   | 30 Mar | 04 Apr   | 🔴       | ○     |
| 70 | Outbox/idempotency in all services; report read model      | 16   | 31 Mar | 04 Apr   | 🟠       | ○     |
| 71 | Spring Cloud Contract tests                                | 16   | 01 Apr | 04 Apr   | 🟠       | ○     |
| 72 | Cross-service tracing + per-service dashboards; tag v3.0.0 | 16   | 02 Apr | 04 Apr   | 🔴       | ○     |
| 73 | Kubernetes for all services (probes, Kustomize, scaling)   | 17   | 05 Apr | 11 Apr   | 🔴       | ○     |
| 74 | Cloud deploy + domain + HTTPS + backups                    | 17   | 07 Apr | 11 Apr   | 🔴       | ○     |
| 75 | Elasticsearch search-service                               | 18   | 12 Apr | 18 Apr   | 🟠       | ○     |
| 76 | Spring Batch export job                                    | 18   | 13 Apr | 18 Apr   | 🟡       | ○     |
| 77 | WebFlux SSE live-location stream                           | 18   | 14 Apr | 18 Apr   | 🟡       | ○     |
| 78 | GraphQL read API                                           | 18   | 15 Apr | 18 Apr   | 🟡       | ○     |
| 79 | gRPC shipping-rate service                                 | 18   | 16 Apr | 18 Apr   | 🟡       | ○     |
| 80 | Final README + tag v3.1.0                                  | 18   | 17 Apr | 18 Apr   | 🔴       | ○     |

Priority here means order of work inside the week, not "can be skipped".
Every row is mandatory.

---

## 8. Risks & Buffer Time

**Risk register.**

| Risk                                                                      | Likelihood | Impact | Mitigation                                                                |
| ------------------------------------------------------------------------- | ---------- | ------ | ------------------------------------------------------------------------- |
| ⚠ Missing planned hours (work crunch, illness)                           | High       | High   | Spill-over rule below; holiday buffer                                     |
| ⚠ JPA mapping errors / Flyway mismatch (`ddl-auto: validate` fails)    | High       | Medium | Map one table at a time; run app after each entity                        |
| ⚠ Transactions and locking concepts (W6)                                 | Medium     | High   | Reproduce bug first, then fix; extra weekend hour                         |
| ⚠ Spring Security filter debugging (W6-7)                                | High       | High   | Enable `DEBUG` for `org.springframework.security`; one rule at a time |
| ⚠ Kafka serialization / offsets (W8)                                     | Medium     | High   | Start with String messages, then JSON                                     |
| ⚠ Docker/Testcontainers on company laptop (proxy, Docker Desktop limits) | Medium     | High   | Test Docker early in W7 with Redis container                              |
| ⚠ Port conflicts (8080 busy)                                             | Low        | Low    | Fixed ports in A7                                                         |
| ⚠ Week 9 and Week 11 overloaded                                          | High       | Medium | Spill-over rule below (work moves forward, nothing removed)               |
| ⚠ Extraction breaks working features (W15)                               | High       | High   | One service at a time; full Postman + test suite after each move          |
| ⚠ Saga failure paths hard to reproduce (W16)                             | High       | High   | Write the compensation test first; kill containers on purpose             |
| ⚠ Laptop memory with 8+ services + infra (W15-17)                        | High       | Medium | Small JVM heaps (`-Xmx256m`); run only needed services                  |
| ⚠ Cloud setup, DNS, certificates (W17)                                   | Medium     | Medium | Do Kubernetes locally first; cloud second                                 |
| ⚠ Five new tools in one week (W18)                                       | High       | Medium | Each tool is independent; spill-over allowed                              |
| ⚠ Spring Boot 4.x newer than most tutorials                              | Medium     | Medium | Kiro checks current docs; prefer official guides                          |

**Buffer time.**

```
 Built-in   ~3 h/week slack inside 25 h            →  ~30 h total
 Holiday    24 Dec – 1 Jan (if free)               →  +5-10 h
 Final      Thu 25 – Sun 28 Feb partly reserved    →  ~8 h
 Recommended buffer before big milestones:
   M4 MVP        → finish Week 5 tasks by Saturday, Sunday = buffer
   M5 Secure     → same
   M9 Stage 1    → last 2 days for fixes + README only
   M11 Full SRS  → Sunday 21 Mar = buffer
   M13 μservices → Sunday 4 Apr = buffer for saga failure tests
   M15 Finish    → Sat-Sun 17-18 Apr for fixes + final README
```

**Spill-over rule (nothing is ever dropped).** If a Sunday checkpoint fails:

1. Unfinished tasks move to the START of next week, before new tasks.
2. Next weekend gets +2 h to absorb them.
3. If two weeks in a row fail, every later week shifts by one week and the
   dates in this file are updated. The end date moves; the scope never shrinks.
4. No task is ever reduced to "concept only". Every row in Section 7 gets built.

---

## 9. Final Project Completion Checklist

### Stage 1 (by Sun 28 Feb 2027)

**Code and build**

- [ ] `clean verify` green from a fresh clone (with Docker running)
- [ ] No secrets in Git; all passwords/keys from environment variables
- [ ] `v1.0.0` tag pushed to `aaysush/commercelab`

**Functionality (Release 1 scope)**

- [ ] Register, login, refresh, logout
- [ ] Customer, admin and staff roles enforced per `API.md` matrix
- [ ] Categories, products, variants CRUD (admin)
- [ ] Search, filter, sort, pagination
- [ ] Cart, wishlist, coupons
- [ ] Checkout with stock reservation, idempotency, expiry
- [ ] Simulated payment with OTP; order PAID via event
- [ ] Order history, reorder list, shipment status updates
- [ ] Notifications created from events

**Engineering quality**

- [ ] Flyway owns the schema; `ddl-auto: validate`
- [ ] Standard error format on every error
- [ ] Concurrency test: no overselling
- [ ] Outbox + idempotent consumers + DLT working
- [ ] Redis cache with eviction, OTP TTL, rate limit
- [ ] Audit log via AOP; correlation id in every log line
- [ ] Resilience4j protects the external shipping call
- [ ] ≥70% line coverage on service packages; integration tests with Testcontainers
- [ ] Load test results recorded (p95 latency)

**Operations**

- [ ] `docker compose up` starts full stack behind Nginx
- [ ] GitHub Actions passes on `main`
- [ ] Grafana dashboard shows traffic, latency, errors, business metrics
- [ ] One checkout visible as a single trace
- [ ] Notification service runs separately behind the gateway

**Understanding (the real goal)**

- [ ] Explain a request's path: Nginx → filter chain → controller → service → repository → DB
- [ ] Explain checkout: transaction, locks, idempotency, outbox, events
- [ ] Explain JWT login and refresh
- [ ] Explain why the project is a modular monolith and how notification was extracted
- [ ] README written in your own words

### Stage 2 (by Sun 21 Mar 2027)

**Full SRS business scope**

- [ ] Partner signup → admin approval → partner manages only own products, stock, shipments
- [ ] STORE_BUYER wholesale flow
- [ ] Orders split into shipments per location; order status derived from shipments
- [ ] Trips with driver + vehicle; driver sees only own trips
- [ ] Delivery OTP required for DELIVERED
- [ ] Live location: driver posts, customer polls own shipment only
- [ ] Returns, replacements, refunds; support agent tools
- [ ] Location cleanup job and payment reconciliation job running

**Real-world integrations**

- [ ] Razorpay/Stripe test mode with verified webhooks
- [ ] Email sending + password reset
- [ ] Product image upload to S3-compatible storage
- [ ] MongoDB used for location history (and audit, if chosen)
- [ ] `v2.0.0` tag pushed (feature-complete monolith)

**Understanding**

- [ ] Explain ownership-based authorization vs role-based
- [ ] Explain why location data lives in Redis + MongoDB, not only PostgreSQL

### Stage 3 (by Sun 18 Apr 2027)

**Microservices**

- [ ] Services running separately: user, catalog, inventory, order, payment, shipping, notification, report
- [ ] Database per service; no service reads another's tables
- [ ] Gateway, discovery and central config working
- [ ] Every service validates the JWT itself (RS256)
- [ ] Checkout saga completes or compensates when any step fails
- [ ] Outbox + idempotent consumers in every service
- [ ] Contract tests between order and inventory pass in CI
- [ ] One checkout trace spans all involved services
- [ ] Monolith retired; `v3.0.0` tag pushed

**Production**

- [ ] All services on local Kubernetes with probes, scaling, rolling update
- [ ] Live on the internet over HTTPS with a domain
- [ ] Backup and restore tested

**Wider ecosystem**

- [ ] Elasticsearch search-service
- [ ] Spring Batch export job
- [ ] WebFlux SSE stream
- [ ] GraphQL read API
- [ ] gRPC shipping-rate service
- [ ] `v3.1.0` tag pushed

**Understanding**

- [ ] Explain why we built a monolith first and how the strangler fig migration worked
- [ ] Explain a saga: each step, each compensation, why no shared transaction exists
- [ ] Explain the trade-offs: what got harder after the split, and when a company should NOT split
- [ ] Explain Eureka vs Kubernetes service discovery
- [ ] Explain when you would pick REST vs GraphQL vs gRPC, and MVC vs WebFlux

---

## 10. Scope guarantee

Everything from the 15-phase roadmap, the full SRS (Releases 1-3) and the
extra topics discussed in chat (external API calls, load testing, full
microservices migration, Kubernetes, cloud, real gateway, uploads, email,
Elasticsearch, Batch, WebFlux, GraphQL, gRPC) is scheduled in Weeks 1-18.
Nothing is listed as optional.

---

## 11. Open questions (answer when you can; plan uses the assumptions until then)

1. Is 25 h/week realistic every week? (Less is fine; dates shift, scope stays.)
2. Which days between 24 Dec and 1 Jan are free?
3. Is Docker Desktop allowed and working on this laptop for new `commercelab-*` containers?
4. Gatling (Java) for load testing OK, or do you prefer JMeter?
