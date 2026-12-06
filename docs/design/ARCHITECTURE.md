# CommerceLab — Architecture Diagram

Status: DESIGN DRAFT v1. Solid lines exist from the start. Dotted lines are
added in later phases.

```mermaid
flowchart TB
  client["Client: Postman or a future app"]
  nginx["Nginx reverse proxy (Phase 14)"]

  subgraph app["Spring Boot application: one deployable, modular monolith"]
    sec["Security filter: checks the JWT"]
    subgraph modules["Business modules"]
      user["user"]
      product["product"]
      inventory["inventory"]
      cart["cart"]
      order["order"]
      payment["payment"]
      shipping["shipping"]
      report["report"]
      notification["notification"]
      audit["audit"]
    end
    events["Spring in-process events"]
    jobs["Scheduled jobs: expire orders, reconcile payments, clean old data"]
  end

  pg[("PostgreSQL: system of record")]
  redis[("Redis (Phase 9): OTP, cache, latest location")]
  mongo[("MongoDB (undecided): location history, audit")]
  kafka["Kafka (Phase 10): replaces in-process events"]

  client --> nginx --> sec --> modules
  modules --> pg
  order -->|direct call| payment
  order -->|direct call| inventory
  payment -.->|PaymentSucceeded event| events
  events -.-> order
  events -.-> inventory
  events -.-> shipping
  jobs --> order
  report -->|read-only views| pg
  modules -.-> redis
  audit -.-> mongo
  events -.->|later| kafka
```

## How to read it

1. A request enters through Nginx (added in Phase 14; before that, the client
   calls Spring Boot directly).
2. The security filter checks the JWT, then the request reaches a module.
3. Modules read and write PostgreSQL. Each module touches only its own tables.
4. `order` calls `payment` and `inventory` directly (it needs an answer now).
5. `payment` announces results with events. `order`, `inventory` and `shipping`
   listen. Nothing calls back into `order` directly.
6. Scheduled jobs handle deadlines (expired orders, stuck payments, old data).
7. In Phase 15, each module can become its own service. The walls drawn here are
   where it would be cut.
