# CommerceLab — State Machines

Status: DESIGN DRAFT v1. Enforced by Java code (Phase 3, enums and the State
pattern). The database only restricts values with `CHECK`; it does not know
which moves are legal.

## 0. How to read these tables

- **From -> To:** the move.
- **Trigger:** what causes it.
- **By:** who or what may cause it.
- **Effects:** what else must happen in the same step.
- Any move not listed is **illegal** and returns `409 ILLEGAL_STATUS_TRANSITION`.
- **Terminal** states have no way out.
- Every real move writes a row to the matching history table.

---

## 1. Payment (`payments.status`)

States: INITIATED, OTP_PENDING, SUCCESS, FAILED. Terminal: SUCCESS, FAILED.

| From -> To | Trigger | By | Effects |
|---|---|---|---|
| (new) -> INITIATED | Checkout starts a payment | order module | Row saved before any gateway call |
| INITIATED -> OTP_PENDING | OTP created and sent | payment | Row in `payment_otps` |
| INITIATED -> FAILED | OTP could not be sent, or stuck too long (reconciliation) | payment, scheduled job | Publish `PaymentFailed` |
| OTP_PENDING -> SUCCESS | Correct OTP, or a valid signed gateway callback says success | customer, gateway | Publish `PaymentSucceeded` |
| OTP_PENDING -> FAILED | 3 wrong OTPs, or gateway callback says failed, or reconciliation | payment, gateway, job | Publish `PaymentFailed` |

Rules:
1. **Resending an OTP** is not a state change. The payment stays OTP_PENDING and
   a new `payment_otps` row is created (old OTPs are no longer valid).
2. **An expired OTP** does not fail the payment. The customer can request a new
   one until the order itself expires.
3. **Verifying a payment that is already SUCCESS** returns the same success
   result and publishes **no** event (idempotent).
4. **Verifying a FAILED payment** returns 409. A failed payment never recovers.
   The customer starts a **new payment attempt** instead (a new `payments` row
   for the same order).
5. **A refund is not a payment state.** It lives in `payment_refunds`
   (PENDING -> COMPLETED or FAILED).

## 2. Inventory reservation (`inventory_reservations.status`)

States: ACTIVE, CONFIRMED, RELEASED, EXPIRED. Terminal: all except ACTIVE.

| From -> To | Trigger | By | Effect on stock numbers |
|---|---|---|---|
| (new) -> ACTIVE | Checkout reserves stock | inventory | `reserved += qty` (available goes down) |
| ACTIVE -> CONFIRMED | `PaymentSucceeded` | inventory (listener) | `on_hand -= qty` and `reserved -= qty`; ledger row SALE with negative quantity |
| ACTIVE -> RELEASED | Order cancelled before payment finishes | inventory (listener) | `reserved -= qty` |
| ACTIVE -> EXPIRED | Deadline passed (`expires_at`) | scheduled job | `reserved -= qty` |

If an order is cancelled **after** payment (reservation already CONFIRMED), the
stock is put back with a new ledger row (reason RETURN) and
`on_hand += qty`. The reservation row is not reopened.

## 3. Order: two separate statuses

An order carries **two** statuses, because "has the customer paid?" and "where is
the parcel?" are different questions that change for different reasons. There is
no single `orders.status` column.

- `orders.payment_status`: UNPAID, PAID, PARTIALLY_REFUNDED, REFUNDED.
- `orders.fulfilment_status`: UNFULFILLED, PACKED, IN_TRANSIT, DELIVERED, CANCELLED.

An order awaiting payment is simply UNPAID + UNFULFILLED. Each change writes a row
to `order_status_history` with `status_type` set to PAYMENT or FULFILMENT.

### 3a. Payment status

Terminal: REFUNDED (and UNPAID when the order was cancelled before any payment).

| From -> To | Trigger | By | Effects |
|---|---|---|---|
| (new) -> UNPAID | Checkout | order | `expires_at` set (10 minutes), stock reserved |
| UNPAID -> PAID | `PaymentSucceeded` | order (listener) | `paid_at` set, shipments created |
| PAID -> PARTIALLY_REFUNDED | A refund smaller than the total completes (for example one item returned) | order (listener of `RefundCompleted`) | |
| PAID -> REFUNDED | A refund of the full amount completes (for example a paid order is cancelled) | order (listener of `RefundCompleted`) | |
| PARTIALLY_REFUNDED -> PARTIALLY_REFUNDED | Another partial refund completes | order (listener) | |
| PARTIALLY_REFUNDED -> REFUNDED | Refunds now add up to the full amount | order (listener) | |

An UNPAID order that is cancelled stays UNPAID. Nothing was paid, so nothing is
refunded.

### 3b. Fulfilment status

Terminal: DELIVERED, CANCELLED.

| From -> To | Trigger | By | Effects |
|---|---|---|---|
| (new) -> UNFULFILLED | Checkout | order | |
| UNFULFILLED -> PACKED | All shipments packed | derived from shipments | Needs payment_status not UNPAID |
| UNFULFILLED or PACKED -> IN_TRANSIT | Any shipment picked up | derived from shipments | |
| IN_TRANSIT -> DELIVERED | **All** shipments delivered | derived from shipments | The return window starts |
| UNFULFILLED -> CANCELLED | Deadline passed unpaid, or customer or staff cancels | scheduled job, customer, SUPPORT_AGENT, ADMIN | See "Cancelling" below |
| PACKED -> CANCELLED | Same, before any shipment is picked up | same | Same |

**Fulfilment status is derived, never set by hand.** The order module listens for
shipment changes and recomputes:

| Condition on the order's shipments | fulfilment_status |
|---|---|
| All DELIVERED | DELIVERED |
| Otherwise, any one at PICKED_UP or later | IN_TRANSIT |
| Otherwise, all at PACKED or later | PACKED |
| Otherwise (including: no shipments exist yet) | UNFULFILLED |

Example: an order has 2 shipments. A is DELIVERED, B is OUT_FOR_DELIVERY. Some
shipment is past PICKED_UP and not all are delivered, so the order is IN_TRANSIT.
When B is DELIVERED, the order becomes DELIVERED.

### 3c. Combinations (what the customer sees)

| payment_status | fulfilment_status | Meaning |
|---|---|---|
| UNPAID | UNFULFILLED | Awaiting payment (until `expires_at`) |
| UNPAID | CANCELLED | Cancelled before payment (expired or cancelled) |
| PAID | UNFULFILLED | Paid, being prepared |
| PAID | PACKED | Packed |
| PAID | IN_TRANSIT | On its way |
| PAID | DELIVERED | Delivered |
| PAID | CANCELLED | Cancelled, refund in progress |
| REFUNDED | CANCELLED | Cancelled and refunded |
| PARTIALLY_REFUNDED or REFUNDED | DELIVERED | Delivered, then some or all items returned and refunded |

**Impossible combination:** UNPAID with PACKED, IN_TRANSIT or DELIVERED. Nothing
ships before payment. The database refuses it with a `CHECK` constraint.

### 3d. Rules

**Cancelling** is allowed only while **no** shipment has been picked up. Then, in
this order:
1. `fulfilment_status` -> CANCELLED (and `cancelled_at` is set).
2. Shipments in CREATED, PACKED or ASSIGNED -> CANCELLED.
3. Stock is put back (reservations released, or stock restored if already sold).
4. If the order was paid, a refund row (PENDING) is created. When it completes,
   `payment_status` becomes REFUNDED.
After pickup the customer cannot cancel. They wait for delivery and use a return.

**A failed payment does not cancel the order.** `payment_status` stays UNPAID and
the order stays UNFULFILLED until its deadline, so the customer can try a new
payment. If the deadline passes, the job cancels it.

**Returns do not change `fulfilment_status`.** It stays DELIVERED. Returns are
tracked item by item (section 6). A completed refund moves `payment_status` to
PARTIALLY_REFUNDED or REFUNDED.

### 3e. How the customer's sections are queries

| Section | Query |
|---|---|
| Awaiting payment | `payment_status = UNPAID` and `fulfilment_status = UNFULFILLED` |
| In transit | `fulfilment_status = IN_TRANSIT` |
| Completed | `fulfilment_status = DELIVERED` |
| Cancelled | `fulfilment_status = CANCELLED` |
| Return / replacement | rows in `return_requests` for the user |

## 4. Shipment (`shipments.status`)

States: CREATED, PACKED, ASSIGNED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY,
DELIVERED, FAILED_DELIVERY, RETURNED_TO_SENDER, CANCELLED.
Terminal: DELIVERED, RETURNED_TO_SENDER, CANCELLED.

| From -> To | Trigger | By | Effects |
|---|---|---|---|
| (new) -> CREATED | Order's payment_status became PAID | shipping (listener) | One shipment per fulfilment location; tracking number created |
| CREATED -> PACKED | Items packed | WAREHOUSE_STAFF, or the partner seller | |
| PACKED -> ASSIGNED | Put on a trip | ADMIN, WAREHOUSE_STAFF | `trip_id` set |
| ASSIGNED -> PACKED | Removed from a trip (trip cancelled) | ADMIN, WAREHOUSE_STAFF | `trip_id` cleared |
| ASSIGNED -> PICKED_UP | Driver collects it | DRIVER | `shipped_at` set |
| PICKED_UP -> IN_TRANSIT | Truck leaves | DRIVER | |
| IN_TRANSIT -> OUT_FOR_DELIVERY | Last leg started, delivery OTP sent to customer | DRIVER | OTP hash and expiry saved |
| OUT_FOR_DELIVERY -> DELIVERED | Driver enters the correct delivery OTP | DRIVER | `delivered_at` set |
| OUT_FOR_DELIVERY -> FAILED_DELIVERY | Customer absent, refused, address wrong | DRIVER | Reason recorded |
| FAILED_DELIVERY -> OUT_FOR_DELIVERY | Another attempt (up to 3 total) | DRIVER, ADMIN | New delivery OTP |
| FAILED_DELIVERY -> RETURNED_TO_SENDER | Attempts used up | ADMIN | Stock goes back, refund process starts |
| CREATED, PACKED, ASSIGNED -> CANCELLED | Order cancelled | shipping (listener) | Stock put back |

Rules:
1. **No cancelling after PICKED_UP.** Past that point the parcel is on the move.
2. **DELIVERED needs the OTP.** Without the correct OTP, the move is refused.
3. **Release 1** has no trips or drivers. Staff set the status by hand
   (CREATED -> PACKED -> ... -> DELIVERED) through `/staff/shipments`, and the same
   legality rules apply.

Shipment item status (`shipment_items.item_status`) is simpler: PENDING, LOADED,
DELIVERED, FAILED_DELIVERY, RETURNED. When a shipment is DELIVERED all its items
are DELIVERED; if a delivery is partial, the driver marks items one by one.

## 5. Trip (`trips.status`)

States: PLANNED, IN_PROGRESS, COMPLETED, CANCELLED. Terminal: COMPLETED, CANCELLED.

| From -> To | Trigger | By |
|---|---|---|
| (new) -> PLANNED | Trip created | ADMIN, WAREHOUSE_STAFF |
| PLANNED -> IN_PROGRESS | Driver starts | DRIVER |
| IN_PROGRESS -> COMPLETED | All shipments delivered or failed | DRIVER |
| PLANNED -> CANCELLED | Trip dropped | ADMIN |
| IN_PROGRESS -> CANCELLED | Breakdown, emergency | ADMIN |

Effects: a driver's `availability` becomes ON_TRIP while a trip is IN_PROGRESS,
and AVAILABLE when it ends. Live location can only be posted for an
IN_PROGRESS trip.

## 6. Return request (`return_requests.status`)

States: REQUESTED, APPROVED, REJECTED, PICKED_UP, REFUNDED, REPLACED, CLOSED.
Terminal: REJECTED, REFUNDED, REPLACED, CLOSED.

| From -> To | Trigger | By |
|---|---|---|
| (new) -> REQUESTED | Customer asks (item must be DELIVERED, inside the return window) | customer |
| REQUESTED -> APPROVED | Checked and accepted | SUPPORT_AGENT, ADMIN |
| REQUESTED -> REJECTED | Not eligible | SUPPORT_AGENT, ADMIN |
| REQUESTED -> CLOSED | Customer withdraws | customer |
| APPROVED -> CLOSED | Customer withdraws before pickup | customer |
| APPROVED -> PICKED_UP | Item collected | DRIVER |
| PICKED_UP -> REFUNDED | Request type is RETURN; refund created | system |
| PICKED_UP -> REPLACED | Request type is REPLACEMENT; new item shipped | system |

Rules: a RETURN request can only end in REFUNDED, and a REPLACEMENT request only
in REPLACED. Return window length is an open question (SRS section 9);
7 days is a placeholder.

## 7. Accounts and approvals

`users.status`:

| From -> To | Trigger |
|---|---|
| (new) -> PENDING_VERIFICATION | Registered |
| PENDING_VERIFICATION -> ACTIVE | Email verified (staff accounts start ACTIVE with `must_change_password`) |
| ACTIVE -> SUSPENDED | Admin suspends |
| SUSPENDED -> ACTIVE | Admin reactivates |
| ACTIVE or SUSPENDED -> DEACTIVATED | Admin deactivates (permanent) |

`business_accounts.approval_status`:

| From -> To | Trigger |
|---|---|
| (new) -> PENDING | Applied |
| PENDING -> APPROVED | Admin approves (`approved_by_user_id`, `approved_at`) |
| PENDING -> REJECTED | Admin rejects (reason required) |
| APPROVED -> SUSPENDED | Admin suspends |
| SUSPENDED -> APPROVED | Admin reinstates |

A REJECTED business is final. A new application creates a new row.

## 8. Events that connect the machines

| Event | Published by | Listeners | What they do |
|---|---|---|---|
| PaymentSucceeded(orderId, paymentId) | payment | order | Order payment status PAID. Then `order` itself calls `inventory.confirm`, `shipping.createShipments` and `notification` directly. |
| PaymentFailed(orderId, paymentId) | payment | order | Order stays UNPAID and UNFULFILLED; `order` tells the customer through `notification` |
| RefundCompleted(orderId, refundId, amount) | payment | order | Order payment status becomes PARTIALLY_REFUNDED or REFUNDED |
| ShipmentStatusChanged(shipmentId, orderId) | shipping | order | Order fulfilment status recomputed from all its shipments; customer notified |
| OrderCancelled(orderId) | order | none in Release 1 | Published for later use (audit, reports). The cancellation itself uses direct calls to `inventory`, `shipping` and `payment`. |

Returns: `order` calls `payment.refund(...)` directly, so no event is needed.

Direction check: `order` is the coordinator. It calls `inventory`, `shipping`,
`payment` and `notification` directly. Those modules reach `order` only through
the events above, so no dependency cycle forms. `notification` is a leaf: it
listens to nothing. See `LLD.md` section 4.

## 9. Gaps this exercise exposed (design changes made)

1. Shipments needed two more states, **CANCELLED** and **RETURNED_TO_SENDER**
   (updated in `shipping.sql` and `DATABASE.md`).
2. Order no longer uses RETURN_REQUESTED, RETURNED, REPLACED. Returns are
   item-level (updated in SRS FR-6, `order.sql`, `DATABASE.md`, `API.md`).
3. A failed payment does not cancel the order. The customer needs a way to start
   a new payment: `POST /orders/{orderNumber}/payments` (added to `API.md`).
4. Return pickup and return shipment are still undesigned (see `ER.md` gaps).
5. Return window length and who pays return shipping are still open questions.
