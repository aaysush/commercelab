# CommerceLab Roadmap (Master Index)

This is the map of the whole journey: 15 phases, grouped into 9 releases (R0 to R8).
Use it to see where you are, what comes next, and what "finished" means for each phase.

Legend: DONE / IN PROGRESS / NOT STARTED

Schedule: the week-by-week plan with deadlines is in `docs/TIMELINE.md`
(Stage 1, all 15 phases: Sun 28 Feb 2027. Stage 2, full SRS scope: Sun 21 Mar
2027. Stage 3, full microservices migration, Kubernetes, cloud, wider
ecosystem: Sun 18 Apr 2027. ~25 h/week. Nothing is dropped.)

---

## 1. The big picture

```
R0  Requirements + Design      Phase 0, 1        what and how (documents)
R1  Java + Spring foundation   Phase 2, 3, 4     a running app, Java skills, Spring core
R2  Working e-commerce MVP     Phase 5, 6        database + real REST APIs
R3  Reliable + secure          Phase 7, 8        transactions, login, roles
R4  Redis + Kafka              Phase 9, 10       caching, events
R5  Advanced backend           Phase 11, 12      concurrency, AOP, resilience
R6  Automated testing          Phase 13          professional test suite
R7  Containerized deployment   Phase 14          Docker, Nginx, CI/CD
R8  Observability + scale-out  Phase 15          monitoring, tracing, microservices path
```

Rule from the steering file: a release is not "done" just because the code compiles.
You must be able to explain the important concepts and the implementation in your own words.

## 2. Status at a glance

| Phase | Name | Release | Status |
|---|---|---|---|
| 0 | Product discovery and requirements | R0 | DONE (draft, re-read SRS yourself) |
| 1 | System architecture and design | R0 | DONE (comprehension review partly skipped) |
| 2 | Development environment and foundation | R1 | DONE (build ok, pushed to GitHub) |
| 3 | Core Java and domain modeling | R1 | IN PROGRESS |
| 4 | Spring core and application layers | R1 | NOT STARTED |
| 5 | Database and persistence | R2 | NOT STARTED |
| 6 | REST APIs and business workflows | R2 | NOT STARTED |
| 7 | Transactions and data consistency | R3 | NOT STARTED |
| 8 | Spring Security | R3 | NOT STARTED |
| 9 | Redis | R4 | NOT STARTED |
| 10 | Kafka and event-driven architecture | R4 | NOT STARTED |
| 11 | Multithreading and concurrency | R5 | NOT STARTED |
| 12 | Advanced Spring and enterprise concepts | R5 | NOT STARTED |
| 13 | Testing and code quality | R6 | NOT STARTED |
| 14 | Docker, Nginx and deployment | R7 | NOT STARTED |
| 15 | Observability and distributed systems | R8 | NOT STARTED |

Phase 3 so far (seen in the code): `Money`, `PaymentStatus`, `FulfilmentStatus`, `Product`
exist in `com.commercelab.domain`, with tests for `Money`, `PaymentStatus`, `FulfilmentStatus`.
Not yet present: `User`, `Order`, `OrderItem`, `Payment`, collections/streams exercises.

---

## 3. Phase by phase

### Phase 0: Product discovery and requirements (R0) DONE
- Goal: know what we are building before coding.
- Covered: stakeholders, functional and non-functional requirements, user stories, acceptance criteria, MVP, scope.
- Deliverable: `docs/requirements/SRS.md`.
- Done when: you can explain who uses CommerceLab, what the MVP contains, and what is excluded.

### Phase 1: System architecture and design (R0) DONE
- Goal: know how we will build it.
- Covered: modular monolith, modules and boundaries, layered architecture, ER diagram, API design, auth design, sync vs async communication, design patterns, SOLID, cohesion/coupling, UML, state machines.
- Deliverables: `HLD.md`, `LLD.md`, `schema/ER.md`, `schema/*.sql`, `API.md`, `AUTH.md`, `ARCHITECTURE.md`, `UML.md`, `STATE_MACHINES.md`, `PRINCIPLES.md`, `PATTERNS.md` (all in `docs/design/`).
- Done when: you can explain the system back in your own words (still partly open: variant/SKU, snapshots, idempotency, the two order statuses; revisit while building).

### Phase 2: Development environment and foundation (R1) DONE
- Goal: a working Spring Boot project.
- Covered: JDK 17, Maven and its lifecycle, project structure, `application.yaml`, profiles, logging, Git and GitHub, environment-variable secrets.
- Deliverable: app running on port 9080 with `GET /api/v1/health`.
- Open cleanup: remove `server.port: 9081` from `application-dev.yaml` if you want dev on 9080.

### Phase 3: Core Java and domain modeling (R1) IN PROGRESS
- Goal: be comfortable with Java before leaning on Spring.
- Topics:
  - Building blocks: classes, constructors, access modifiers, encapsulation, inheritance, composition, polymorphism, interfaces, abstract classes, enums, records, static/final, nested classes, sealed classes.
  - Collections and generics: List, ArrayList, LinkedList, Set, HashSet, Map, HashMap, Queue, Deque, Comparable, Comparator, generics, bounded generics, wildcards.
  - Modern Java: lambdas, functional interfaces, method references, Streams, Optional, Predicate/Function/Consumer/Supplier, switch expressions.
  - Language extras: exceptions, custom exceptions, try-with-resources, equals/hashCode, toString, varargs, reflection basics, annotations, immutability.
  - OO design and patterns: SOLID, Factory, Builder, Strategy, Observer, Adapter, Decorator, State.
- Deliverable: plain-Java domain model (User, Product, Order, OrderItem, Payment), basic business operations, unit tests.
- Done when: you can write an Order that totals its items with Money, moves through its statuses safely, and explain every line, with passing JUnit tests.
- Method: small exercises; you type the code, I review.

### Phase 4: Spring core and application layers (R1) NOT STARTED
- Goal: understand how Spring creates and connects objects.
- Topics: IoC, dependency injection, ApplicationContext, BeanFactory, beans and their lifecycle, component scanning, constructor injection (and why it beats field `@Autowired`), `@Component`, `@Service`, `@Repository`, `@Controller`, `@RestController`, `@Configuration`, `@Bean`, `@Qualifier`, `@Primary`, `@Profile`, conditional beans, configuration properties.
- Deliverable: Spring-managed user and product modules in Controller, Service, Repository structure (repository can be in-memory at this stage).
- Done when: you can explain who creates each object and why nothing calls `new` on a service.

### Phase 5: Database and persistence (R2) NOT STARTED
- Goal: save data properly.
- Topics: PostgreSQL, SQL, keys, constraints, indexes, joins, transactions, normalization; JPA, Hibernate, Spring Data JPA, entity lifecycle, persistence context, EntityManager, JPQL, native queries, pagination, sorting, Specifications, Criteria API, lazy vs eager loading, the N+1 problem, optimistic and pessimistic locking, auditing, HikariCP, Flyway migrations.
- Database: separate `commercelab` database inside your own `learn-postgres` container (ask before touching it).
- Deliverable: persistent users, products, categories, migrations, repository operations.
- Done when: schema comes from Flyway migrations and you can explain what Hibernate sends to the database.

### Phase 6: REST APIs and business workflows (R2) NOT STARTED
- Goal: the first usable backend (the MVP).
- Build: registration, product CRUD, search and filtering, cart, wishlist, coupon validation, checkout, order creation, mock payments, inventory updates.
- Topics: REST principles, HTTP methods and status codes, request/response DTOs, `@Valid`, `@Validated`, custom validators, `@ControllerAdvice`, `ResponseEntity`, exception handling, API versioning, OpenAPI/Swagger.
- Deliverable: working MVP APIs matching `docs/design/API.md` (Release 1).
- Done when: you can run the whole shopping flow from Postman: sign up, browse, add to cart, check out, pay, see the order.

### Phase 7: Transactions and data consistency (R3) NOT STARTED
- Goal: keep business operations reliable.
- Topics: `@Transactional`, boundaries, propagation, isolation levels, rollback rules, database locking, optimistic and pessimistic locking, race conditions, idempotency, inventory consistency, payment failure handling.
- Main example: checkout (two customers buying the last item).
- Deliverable: reliable order and inventory workflows, including the expiry job that releases reserved stock.

### Phase 8: Spring Security (R3) NOT STARTED
- Goal: secure the backend, following `docs/design/AUTH.md`.
- Topics: authentication vs authorization, BCrypt, JWT, access and refresh tokens, SecurityFilterChain, filters, UserDetails, UserDetailsService, AuthenticationManager, role-based and method-level security, CORS, CSRF, OAuth2 concepts.
- Deliverable: secure customer and admin APIs with roles.

### Phase 9: Redis (R4) NOT STARTED
- Goal: caching and fast temporary data.
- Topics: Redis data structures, RedisTemplate, Spring Cache annotations, invalidation, TTL, Redis-backed carts, OTP expiry, rate limiting, distributed locks.
- Deliverable: product caching and Redis-backed temporary data.

### Phase 10: Kafka and event-driven architecture (R4) NOT STARTED
- Goal: asynchronous communication between modules.
- Events: OrderCreated, PaymentProcessed, InventoryUpdated, ShipmentCreated.
- Topics: producers, consumers, topics, partitions, consumer groups, offsets, serialization, retries, dead-letter topics, idempotent consumers, eventual consistency, transactional outbox.
- Replaces: the in-process Spring events from earlier phases (fixes the "event lost on crash" weakness).
- Uses your own `learn-kafka` container (ask first).
- Deliverable: event-driven order processing and async notifications.

### Phase 11: Multithreading and concurrency (R5) NOT STARTED
- Topics: Thread, Runnable, Callable, Future, ExecutorService, ThreadPoolExecutor, CompletableFuture, synchronized, volatile, atomics, locks, semaphores, ConcurrentHashMap, CountDownLatch, `@Async`, `@Scheduled`.
- Deliverable: parallel report/dashboard processing and background jobs.

### Phase 12: Advanced Spring and enterprise concepts (R5) NOT STARTED
- Topics: AOP, proxies, aspects, advice, pointcuts, custom annotations, interceptors, filters, application events, scheduling, Quartz concepts, Resilience4j (circuit breaker, retry, timeout, rate limiter), Facade, Chain of Responsibility, Specification, Template Method.
- Deliverable: a more maintainable and resilient application (audit logging via AOP, resilient payment calls).

### Phase 13: Testing and code quality (R6) NOT STARTED
- Topics: JUnit 5, Mockito, AssertJ, MockMvc, `@SpringBootTest`, `@WebMvcTest`, `@DataJpaTest`, Testcontainers, WireMock, JaCoCo, test data, security tests, Kafka/Redis integration tests, transaction and concurrency tests.
- Deliverable: a reliable automated test suite with coverage report.
- Note: you already write unit tests from Phase 3; this phase makes it systematic.

### Phase 14: Docker, Nginx and deployment (R7) NOT STARTED
- Topics: images and containers, Dockerfile, multi-stage builds, Docker Compose, networking, volumes, env variables, Nginx reverse proxy, GitHub Actions CI/CD, secrets management.
- Deliverable: CommerceLab and its infrastructure running through Docker Compose.
- Safety: only containers created for CommerceLab; never touch company containers.

### Phase 15: Observability and distributed systems (R8) NOT STARTED
- Topics: Actuator, Micrometer, Prometheus, Grafana, structured logging, correlation IDs, OpenTelemetry tracing, API gateway, Config Server, service discovery, microservice boundaries, Saga pattern, distributed transactions.
- Deliverable: observable backend with dashboards; optional extraction of a module into a microservice.

---

## 4. Feature coverage: which phase builds which business feature

| Business feature (from SRS) | Modeled in | Persisted in | API built in | Hardened in |
|---|---|---|---|---|
| Signup, login, roles | 3 | 5 | 6 | 8 |
| Products, variants, categories | 3 | 5 | 6 | 9 (cache) |
| Search, filter, sort, pagination | | 5 | 6 | 9 |
| Inventory and stock reservation | 3 | 5 | 6 | 7 |
| Cart, wishlist | 3 | 5 | 6 | 9 (Redis) |
| Checkout and orders | 3 | 5 | 6 | 7, 10 |
| Simulated payment (OTP, idempotency) | 3 | 5 | 6 | 7, 12 |
| Shipping and tracking | 3 | 5 | 6/Release 2 | 10 |
| Notifications | | | | 10 |
| Reports and dashboards | | 5 (views) | Release 3 | 11 |
| Audit log | | | | 12 |

## 5. How each phase should run (the loop)

1. I teach the big picture and the concepts (no code dump).
2. We split the work into small tasks.
3. You type the code, I review and correct.
4. We test and verify.
5. I summarize what you learned; you explain it back briefly.
6. Commit to a feature branch, then merge.

## 6. Where to look

- Current progress and decisions: `.kiro/steering/commercelab-progress.md`
- Teaching rules: `.kiro/steering/instructions1.md`
- Requirements: `docs/requirements/SRS.md`
- Design documents: `docs/design/`
