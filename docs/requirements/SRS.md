# CommerceLab — Software Requirements Specification (SRS)

Status: DRAFT v1, complete for review (Phase 0)

---

## 1. Project Overview

CommerceLab is a hybrid e-commerce platform. Customers buy products online.
Store staff, delivery drivers and analysts use it to run the business behind
the orders: stock, deliveries and sales reporting.

"Hybrid" means two kinds of products exist on the platform:

- **First-party products:** owned by CommerceLab, shipped from a CommerceLab
  warehouse.
- **Third-party products:** owned by partner stores, shipped from the
  partner store's own location.

A partner store can also buy stock from CommerceLab. One organisation can
therefore be both a buyer and a seller.

## 2. Objectives

### Business objectives
1. Let customers browse, search, buy and track products.
2. Let CommerceLab and partner stores manage their products and stock.
3. Let drivers deliver shipments and report progress.
4. Let analysts query sales and profit by region.

### Learning objective
CommerceLab is a **learning project**. It is intentionally broad so that the
developer practises many parts of enterprise Java and Spring development
through one realistic application. This is why we start as a modular
monolith and add technologies phase by phase.

## 3. User Roles (Actors)

A user may hold **more than one role** (for example, a partner store owner
who also buys stock from CommerceLab). Each role gets only the permissions
it needs (principle of least privilege). Roles are separate and equal; there
is no role hierarchy where one role inherits another.

| Role | Description |
|---|---|
| CUSTOMER | Browses, orders, pays, tracks and reorders products. |
| STORE_BUYER | A store that orders stock from CommerceLab's own products. |
| PARTNER_SELLER | A partner store that lists and sells its own products on CommerceLab. |
| WAREHOUSE_STAFF | Manages stock and packing at a CommerceLab warehouse. (to be confirmed) |
| DRIVER | Sees assigned shipments and route, sees truck load, updates item status, sends live location. |
| ANALYST | Runs sales and profit reports, region-wise. |
| SUPPORT_AGENT | Helps customers: views orders and shipments, handles cancellations, returns and complaints. |
| ADMIN | Manages users, roles and system settings. |

### How each role is obtained

| Role | How it is obtained |
|---|---|
| CUSTOMER | Self-signup (default). |
| STORE_BUYER | Self-signup, choosing "wholesale buyer" during onboarding. |
| PARTNER_SELLER | Self-signup, choosing "list my products"; becomes active only after admin approval. |
| WAREHOUSE_STAFF, DRIVER, SUPPORT_AGENT, ANALYST, ADMIN | Created by an ADMIN only. Never selectable at signup. |

> Open question: is the earlier "shopkeeper" the same as PARTNER_SELLER, or
> do we also need a staff role for CommerceLab's own stores?

## 4. Scope Decisions Made So Far

### In scope
- Customer, partner store and driver workflows through backend REST APIs.
- Orders that can split into several shipments (different sources).
- A simulated payment gateway that behaves like a real one: OTP step,
  payment states, idempotency, secure transaction handling.
- Live shipment location through an API (driver sends coordinates, customer
  fetches the latest ones by polling).
- Analyst reports delivered as SQL-backed API endpoints (no charts).

### Out of scope (for now)
- Any frontend, including maps and chart visuals.
- Real money, real card data, or a real payment provider account.
- Push-based live tracking (WebSockets). We start with polling.
- Mobile apps.

## 5. Main Workflow: Customer Happy Path

1. Browse products.
2. Search and filter products.
3. Add products to the cart.
4. Pay (simulated gateway with OTP).
5. Track the shipment location.
6. Find the purchased product again in the "reorder" section.

(Unhappy paths such as payment failure, out-of-stock and delivery delay will
be added later.)


---

## 6. Functional Requirements (Batch 1: Accounts and Orders)

### 6.1 Registration and onboarding

**FR-1.** Anyone can create an account with an email and password.

**FR-2.** During onboarding, a new user chooses one of three account types:
1. Individual buyer -> gets CUSTOMER.
2. Store owner who buys at wholesale -> gets STORE_BUYER.
3. Business that wants its products listed -> gets PARTNER_SELLER with status
   PENDING_APPROVAL.

**FR-3.** A PARTNER_SELLER cannot list products until an ADMIN approves them.

**FR-4.** Staff roles (WAREHOUSE_STAFF, DRIVER, ANALYST, ADMIN) can only be
created by an ADMIN. Signup must never allow choosing them.

**User story:** As a new visitor, I want to choose how I will use CommerceLab,
so that I get the right features.

Acceptance criteria:
- Signing up with a valid, unused email creates an account.
- Signing up with an email that already exists is rejected with a clear error.
- A signup request that asks for the ADMIN role is rejected.
- A new partner seller cannot create a product until approved.

### 6.2 Order history and order states

**FR-5.** Every order has two separate statuses at any time: a **payment status**
(has it been paid?) and a **fulfilment status** (where is the parcel?).

**FR-6.** Payment statuses are: UNPAID, PAID, PARTIALLY_REFUNDED, REFUNDED.
Fulfilment statuses are: UNFULFILLED, PACKED, IN_TRANSIT, DELIVERED, CANCELLED.
An order awaiting payment is UNPAID and UNFULFILLED. Return and replacement
progress is tracked per item on return requests, not on these statuses. See
docs/design/STATE_MACHINES.md.

**FR-7.** An order may only move between statuses in allowed ways. For
example, a CANCELLED order can never become DELIVERED.

**FR-8.** A customer can view their orders grouped by: in transit, completed,
cancelled, and return/replacement.

**FR-9.** A customer can view a "reorder" list: every distinct product they
have ever ordered.

**FR-10.** A customer can request a return or replacement only for a DELIVERED
order.

**User story:** As a customer, I want to see my past orders by status, so that
I can track, repeat or return what I bought.

Acceptance criteria:
- The in-transit list shows only orders with fulfilment status IN_TRANSIT.
- The reorder list shows each product once, even if bought several times.
- A return request on an order that is not DELIVERED is rejected.
- A customer can only see their own orders, never another customer's.

### 6.3 Product catalogue and variants

**FR-11.** A **product** holds shared information: name, description, brand,
category and owner (CommerceLab or a partner seller).

**FR-12.** A product has one or more **variants (SKUs)**. A variant has a unique
SKU code, a price, and attributes such as size or colour. Price and stock
belong to the variant, not the product.

**FR-13.** Categories form a tree (a category may have a parent category).

**FR-14.** Prices are stored with exact decimal precision, never as floating
point numbers.

**FR-15.** Only the owner of a product (or an ADMIN) can change it. A
PARTNER_SELLER can only manage their own products.

Acceptance criteria:
- A product cannot be saved without at least one variant.
- Two variants cannot share the same SKU code.
- A partner seller who edits another seller's product is rejected.

### 6.4 Inventory

**FR-16.** Stock is tracked per variant per location (warehouse or partner
store) as `on_hand` and `reserved`. `available = on_hand - reserved`.

**FR-17.** Adding to the cart does **not** reserve stock.

**FR-18.** Stock is reserved when checkout starts and is held for a limited
time. If payment fails or the time runs out, the reservation is released.

**FR-19.** The system must never sell stock it does not have, including when
many customers buy the last item at the same time.

Acceptance criteria:
- A variant with `available = 0` cannot be checked out.
- If two customers check out the last unit at the same moment, exactly one
  succeeds and the other receives a clear "out of stock" error.
- An expired reservation returns its quantity to `available`.

### 6.5 Search and filters

**FR-20.** Customers can search by text across product name, description and
brand.

**FR-21.** Results can be filtered by category, price range, brand, seller,
in-stock only, and variant attributes (such as size and colour).

**FR-22.** Results can be sorted by price, newest and rating.

**FR-23.** Results are returned in pages, not all at once.

Acceptance criteria:
- Searching "shirt" with price 300-600 returns only matching products in that
  range.
- Requesting page 2 with page size 20 returns results 21-40.
- A search with no matches returns an empty list, not an error.

### 6.6 Cart

**FR-24.** A customer has one active cart containing variants (SKUs) and
quantities.

**FR-25.** Adding the same SKU again increases its quantity instead of creating
a second line.

**FR-26.** The cart shows current price and availability but does not reserve
stock.

Acceptance criteria:
- Adding SKU `TSH-BLU-M` twice results in one line with quantity 2.
- Adding a quantity larger than available stock is rejected or capped, with a
  clear message.
- A customer can only see and change their own cart.

### 6.7 Checkout and payment (simulated gateway)

**FR-27.** Checkout is one transaction: create the order and order items,
convert reservations into committed stock changes, and record the payment.
Either all of it is saved or none of it is.

**FR-28.** A payment goes through these states: INITIATED, OTP_PENDING, SUCCESS,
FAILED. Allowed moves are fixed (for example SUCCESS can never become FAILED).

**FR-29.** Payment requires OTP verification before it can succeed.

**FR-30.** Every payment request carries an **idempotency key**. Repeating a
request with the same key returns the original result and never charges twice.

**FR-31.** A payment record is saved with status INITIATED before the gateway
is called, so a crash never loses the payment.

**FR-32.** The gateway confirms the result through a callback. The callback
must be verified (signed) before the order is updated.

**FR-33.** A scheduled job finds payments stuck in a non-final state for too
long and resolves them with the gateway.

**FR-34.** No real card numbers or real money are handled.

Acceptance criteria:
- Sending the same payment request twice with the same key creates one payment.
- A wrong OTP leaves the payment unpaid and the order unconfirmed.
- If payment fails, reserved stock is released.
- A callback with an invalid signature is rejected.
- If the server stops after INITIATED, the payment can still be found and
  resolved later.

### 6.8 Shipments, trips and drivers

**FR-35.** An order is split into one or more **shipments**, one per fulfilment
source (a CommerceLab warehouse or a partner store).

**FR-36.** Shipment statuses are: CREATED, PACKED, ASSIGNED, PICKED_UP,
IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, FAILED_DELIVERY. Only allowed
status changes are accepted.

**FR-37.** An ADMIN or WAREHOUSE_STAFF can group shipments into a **trip**
assigned to one DRIVER and one vehicle.

**FR-38.** A driver can see the shipments and items on their trip (the truck
load) and update the status of each item (for example LOADED, DELIVERED,
FAILED_DELIVERY).

**FR-39.** The order's fulfilment status is derived from its shipments. For
example, an order is DELIVERED only when all its shipments are DELIVERED.

**FR-40.** A shipment can only become DELIVERED after the driver enters the
delivery OTP given to the customer.

Acceptance criteria:
- A driver sees only their own trips, never another driver's.
- Entering a wrong delivery OTP does not mark the shipment DELIVERED.
- An order with one delivered and one in-transit shipment is not DELIVERED.

### 6.9 Live location tracking

**FR-41.** The driver's device sends its coordinates for a trip through an API
(about every 15 seconds while on a trip).

**FR-42.** A customer can fetch the latest coordinates of a shipment through an
API. The location returned is the location of the trip carrying it.

**FR-43.** The latest location and the location history are stored
separately. History is kept for a limited time (default 30 days) and then
deleted by a scheduled cleanup job, so the table does not grow without limit.

**FR-44.** Only the assigned driver can post location for a trip. A customer
can only fetch location for their own shipments.

Acceptance criteria:
- Posting a new location replaces the "latest" and adds a history record.
- A customer requesting another customer's shipment location is rejected.
- A shipment not yet on a trip returns a clear "no location yet" response.

### 6.10 Partner seller tools

**FR-45.** An approved PARTNER_SELLER can create, edit and deactivate their own
products and variants.

**FR-46.** A partner seller manages stock only for their own location(s).

**FR-47.** A partner seller can view orders and shipments that contain their
products, and mark their shipments as PACKED when ready.

**FR-48.** Partner shipments are collected by a CommerceLab driver as part of a
trip (partners do not run their own delivery in the first version).

**FR-49.** CommerceLab keeps a commission rate per partner. The commission and
the seller's earnings are recorded for every sold item.

Acceptance criteria:
- A partner seller sees only orders that contain their own products.
- A partner seller cannot change stock of another seller or of a CommerceLab
  warehouse.
- Each sold partner item stores the sale price, commission and seller earning.

### 6.11 Administration

**FR-50.** An ADMIN can approve or reject partner seller applications.

**FR-51.** An ADMIN can create staff accounts (WAREHOUSE_STAFF, DRIVER,
ANALYST, ADMIN) and deactivate any account.

**FR-52.** Important actions (role changes, approvals, status overrides) are
written to an audit log with who did it and when.

Acceptance criteria:
- A deactivated user cannot log in.
- Every approval and role change creates an audit record.

### 6.12 Analyst reports

**FR-53.** An ANALYST can run read-only reports through API endpoints. Each
report accepts a date range and, where relevant, a region.

**FR-54.** A **region** is the Indian state. For a sale it is the state of the
delivery address. For a store or warehouse it is the state of its location.

**FR-55.** Reports in the first version:
1. Sales total by region and by period.
2. Profit by region and by period (sale price minus product cost).
3. Top selling products.
4. Order counts by status.
5. Low-stock items by location.
6. Sales and commission by partner seller.

**FR-56.** To calculate profit, each variant may store a cost price. For
CommerceLab's own items, profit is sale price minus cost price. For partner
items, profit is the commission amount. Both are copied onto each order item
at purchase time.

**FR-57.** Reports show aggregated figures only. They do not expose customer
personal data.

Acceptance criteria:
- A sales report for one state and one month includes only orders delivered
  to that state in that month.
- Profit equals total sale price minus total cost for the same orders.
- An ANALYST cannot create, edit or delete any business data.

---

## 7. Non-Functional Requirements

These describe **how well** the system works. The numbers are targets for a
learning project, not production guarantees.

| Area | Requirement |
|---|---|
| Security | Passwords are stored only as salted hashes (BCrypt), never plain text. |
| Security | All APIs require authentication except signup, login and public product browsing. |
| Security | Each role can call only the endpoints it is allowed to (least privilege). |
| Security | OTPs expire (for example after 5 minutes) and allow a limited number of attempts. |
| Security | All input is validated. Database access uses parameters, never string concatenation. |
| Privacy | No real card numbers are stored. Personal data is shown only to the person it belongs to and to authorised staff. |
| Performance | Product listing and search normally respond in under 1 second on a development dataset. |
| Performance | Large lists are always paginated. |
| Reliability | Multi-step business operations (checkout) are transactional. |
| Reliability | Payments are idempotent. Stock is never oversold. |
| Auditability | Status changes of orders, payments and shipments record who changed them and when. |
| Maintainability | Code is organised in business modules with clear boundaries. Important business rules have automated tests. |
| Observability | Errors and key business events are logged. (Metrics and tracing come in a later phase.) |
| Portability | The system can run locally with Docker (later phase). |

---

## 8. MVP Scope

The **MVP** is the smallest version that is still a working shop. We build it
first and add the rest in later releases.

### Release 1 (MVP)
- Signup, login, onboarding choice (customer or wholesale buyer). Roles and
  access control.
- Categories, products and variants (CommerceLab's own products, created by
  ADMIN or WAREHOUSE_STAFF).
- Inventory per variant at CommerceLab warehouses.
- Search, filters, sorting and pagination.
- Cart.
- Checkout with simulated payment (OTP, idempotency, states).
- Orders with statuses, order history views and reorder list.
- Basic shipment status updated by staff (no trips or live tracking yet).

### Release 2
- Partner seller onboarding, approval and seller tools.
- Orders splitting into multiple shipments.
- Returns and replacements.
- Driver trips, truck load and delivery OTP.

### Release 3
- Live location tracking.
- Analyst reports.
- Audit log, scheduled cleanup and reconciliation jobs.

### Later
- See the backlog below.

**Definition of done for a feature:** its acceptance criteria are met, it has
automated tests for the important rules, and the developer can explain how it
works.

---

## 9. Open Questions

1. Final list of order and shipment statuses (to confirm in the design phase).
2. Whether CommerceLab also has its own staff-run stores or only warehouses
   and partners.
3. Return and replacement rules (time limit, who pays shipping).
4. Wholesale pricing for STORE_BUYER (quantity tiers, minimum order).

---

## 10. Future Features / Backlog

This SRS is a living document. New features will be added as the project
grows. Process for adding a feature:

1. Write the idea here first.
2. Decide which release it belongs to (MVP, later version, or parked).
3. Update the relevant sections of this SRS before writing code.
4. Finish the current feature before starting a new one.

| Idea | Source | Status |
|---|---|---|
| Live shipment tracking via polling API | Phase 0 discussion | Planned (after MVP) |
| Analyst region-wise sales and profit queries | Phase 0 discussion | Planned (after MVP) |
| Map of stores and regional sales (frontend) | Phase 0 discussion | Parked (needs a frontend) |
| Push-based live tracking (WebSockets) | Phase 0 discussion | Parked |
| Wishlist, coupons, reviews, notifications | Steering file feature list | Planned (later phases) |
| Real payment provider test mode (Razorpay/Stripe) | Phase 0 discussion | Parked |
| Wholesale pricing tiers for STORE_BUYER | Phase 0 discussion | Parked (open question) |
| Partner stores running their own delivery | Phase 0 discussion | Parked |
