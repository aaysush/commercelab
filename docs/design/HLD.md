# CommerceLab — High-Level Design (HLD)

Status: DRAFT (Phase 1, in progress)
Based on: docs/requirements/SRS.md

---

## 1. Architecture Style

**Modular monolith.** One deployable Spring Boot application, split into
business modules with strict boundaries. Microservices are a possible later
step, not a starting point.

Reasons:
- Simpler to build, run and debug while learning.
- Avoids network failures and distributed transactions for now.
- Clear module walls make a later split into services possible.

Request flow: `Client -> Nginx -> Spring Boot -> Business Modules -> Data stores`

## 2. Modules

| Module | Owns | SRS sections |
|---|---|---|
| user | Accounts, roles, onboarding, login | 6.1, 6.11 |
| partner | Seller applications, approval, commission | 6.10 |
| product | Products, variants (SKUs), categories | 6.3 |
| inventory | Stock per SKU per location, reservations | 6.4 |
| cart | Shopping cart | 6.6 |
| order | Orders, order history, returns and replacements | 6.2 |
| payment | Simulated gateway, OTP, idempotency | 6.7 |
| shipping | Shipments, trips, drivers, live location | 6.8, 6.9 |
| report | Analyst queries | 6.12 |
| audit | Audit log | FR-52 |
| notification | Delivering OTPs and messages | FR-29, FR-40 |

## 3. Boundary Rules

1. A module may use another module only through its public interface.
2. A module never reads or writes another module's tables directly.
3. Dependencies must not form cycles (A needs B and B needs A is not allowed).
4. Inside a module the layers are Controller -> Service -> Repository.
   Controllers hold no business rules. Calls never go upward.
5. When a module needs to announce that something happened, it publishes an
   event instead of calling the other module back.

## 4. Main Dependencies

```text
order -> cart
order -> inventory
order -> payment
order -> shipping
```

`order` coordinates checkout. The other modules do not call `order`. They reach
it only through events. The full dependency map, including `cart`, `product`,
`user` and the leaf `notification` module, is in `docs/design/LLD.md` section 4.

## 5. Data Stores (tentative)

Principle: start with PostgreSQL only. Add another store only when a
requirement shows PostgreSQL is a poor fit. Every piece of data has exactly
one owner store. Other stores may hold caches or copies only.

| Data | Likely store | Reason |
|---|---|---|
| Users, products, orders, payments, stock | PostgreSQL | Relational, needs transactions and consistency |
| Cart, OTP codes, cache, latest driver location | Redis | Fast, temporary, expiring |
| Location history, audit log | MongoDB (to be decided) | High write volume, no joins, deleted by age |
| Flexible product attributes | PostgreSQL JSONB (to be decided) | May avoid needing another store |

A schema will be defined for each store when its feature is designed:
tables for PostgreSQL, key patterns for Redis, document shapes for MongoDB.

## 6. Communication Between Modules

### 6.1 Direct calls (synchronous)
Used when the caller needs an answer right now and the dependency direction
is clear, for example `order` calling `inventory` to reserve stock.

### 6.2 Events (asynchronous)
Used when a module announces that something happened and does not care who
reacts. The publisher has no dependency on the listeners.

Example: `payment` publishes `PaymentSucceeded(orderId, paymentId)`.
- `order` listens and sets the order's payment status to PAID.
- `order` then calls `inventory` (confirm stock) and `shipping` (create
  shipments) directly, because `order` is the coordinator.

Why not direct call: `order -> payment` already exists, so `payment -> order`
would create a dependency cycle.
Why not polling or blocking wait: polling is wasteful and delayed; waiting
can block forever.

First implementation: Spring in-process application events (no Kafka needed
while everything runs in one application). Later the same design can move to
Kafka, which carries events between separate programs.

Known weakness: an in-memory event can be lost if the server crashes after the
payment is saved but before the event is handled. Planned fixes: the
transactional outbox pattern (Phase 10) and the payment reconciliation job
(FR-33).

### Checkout flow summary
1. `POST /checkout`: order created as UNPAID and UNFULFILLED with `expires_at`,
   stock reserved, payment initiated (direct calls, one transaction). The
   request returns immediately.
2. `POST /payments/{id}/verify-otp`: payment becomes SUCCESS and publishes
   `PaymentSucceeded`.
3. `order` listens, sets its payment status to PAID, then calls `inventory`
   (confirm stock reduction) and `shipping` (create shipments) directly.
4. A scheduled job cancels expired unpaid orders and releases stock.

Direction rule: `order -> payment` is a direct call; `payment -> order` is an
event. This avoids a dependency cycle.

### 6.3 Timeouts: never wait, use a deadline
- Checkout creates the order as UNPAID and UNFULFILLED with an `expires_at` time
  and returns immediately.
- A scheduled job periodically finds unpaid orders past `expires_at`, cancels
  them and releases the reserved stock.
- The deadline is stored in the database, so it survives a server restart.

## 7. Reporting

`report` is allowed one documented exception to the boundary rule: it reads
data through **database views it owns**, using a database user with SELECT
permission only. This suits SQL aggregation and guarantees that reporting code
cannot modify business data.

The views are a contract. A module that changes its tables must keep the views
working. Later, reporting can move to separate tables filled from events.

## 8. Identity and Accounts (user module)

Principle: separate **who you are** (account), **what you are called and
where you live** (profile, addresses), **what you may do** (roles), and
**what you do in the business** (type-specific profiles).

- One `users` table for every human who logs in: customers, partners,
  employees, drivers. One login mechanism for all.
- Roles live in `roles` and are linked by `user_roles` (many-to-many), so a
  user can hold several roles.
- Personal details live in `user_details`. Addresses live in `addresses`
  (one user, many addresses).
- Type-specific data lives in its own table: `employee_details`,
  `driver_details`.
- Businesses (partner sellers and wholesale buyers) are `business_accounts`.
  People are linked to them through `business_members`.
- Staff accounts are created by an ADMIN only. A hidden login URL is not a
  security measure. Real protection is roles, strong authentication
  (e.g. extra verification for staff) and server-side checks on every call.
- Orders store a **copy** of the delivery address at order time, so later edits
  to a saved address do not change past orders.

Release 1 builds: `users`, `roles`, `user_roles`, `user_details`, `addresses`
and `business_accounts` (wholesale buyers only). The rest arrive with their
releases.

Full table and column documentation for all modules: see
`docs/design/schema/DATABASE.md` and the `.sql` files in that folder.

---

*Still to design: product, inventory and order tables, API design,
authentication flow, design patterns.*
