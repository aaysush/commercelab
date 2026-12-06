# CommerceLab — UML Diagrams

Status: DESIGN DRAFT v1. Mermaid diagrams. Open in a Markdown preview that
renders Mermaid. Matches `LLD.md`.

## How to read UML

UML is a standard way to draw software so everyone reads the same symbols.
We use two kinds:

**Class diagram** (structure: what exists and how it relates)

| Symbol | Meaning |
|---|---|
| Box with name, fields, methods | A class (`-` private, `+` public) |
| `<<interface>>` | A contract: a list of promises |
| `<<enumeration>>` | A fixed list of named values |
| `A --> B` | A uses B (association) |
| `A ..> B` | A depends on B (calls it) |
| `A ..\|> B` | A implements the contract B |
| `A *-- B` | A is made of B (B cannot exist without A) |

**Sequence diagram** (behaviour over time: who calls whom, in order)

- Each column is a participant (a person, a class or a module).
- Arrows go top to bottom in the order they happen.
- Solid arrow `->>` is a call. Dashed `-->>` is the answer returning.
- `alt / else` shows a branch (an `if / else`).

## 1. Module dependency map

Solid arrows are "calls" (code dependency). Dotted arrows are events flowing to
`order`. `order` depends on the publisher's public `api` package to receive
them, so no cycle exists.

```mermaid
flowchart LR
  order["order (coordinator)"]
  cart["cart"]
  product["product"]
  inventory["inventory"]
  payment["payment"]
  shipping["shipping"]
  notification["notification (leaf)"]
  user["user"]

  order --> cart
  order --> product
  order --> inventory
  order --> payment
  order --> shipping
  order --> user
  order --> notification
  cart --> product
  cart --> inventory
  payment --> notification
  shipping --> notification
  notification --> user

  payment -.->|event: PaymentSucceeded, PaymentFailed, RefundCompleted| order
  shipping -.->|event: ShipmentStatusChanged| order
```

## 2. Class diagram: order module with the payment contract

```mermaid
classDiagram
  class CheckoutController
  class CheckoutService {
    +checkout(userId, request, key) CheckoutResponse
  }
  class OrderPricingCalculator {
    +calculate(lines, deliveryType) PriceBreakdown
  }
  class ShippingFeeStrategy {
    <<interface>>
    +feeFor(orderTotal) BigDecimal
  }
  class StandardShipping
  class ExpressShipping
  class OrderStatusService {
    +markPaid(orderId)
    +recomputeFulfilment(orderId)
    +cancel(orderId, reason)
  }
  class OrderRepository {
    <<interface>>
  }
  class Order {
    -Long orderId
    -String orderNumber
    -Long userId
    -OrderPaymentStatus paymentStatus
    -FulfilmentStatus fulfilmentStatus
    -BigDecimal totalAmount
    -Instant expiresAt
  }
  class OrderItem {
    -Long orderItemId
    -Long variantId
    -String productName
    -BigDecimal unitPrice
    -int quantity
  }
  class OrderPaymentStatus {
    <<enumeration>>
    UNPAID
    PAID
    PARTIALLY_REFUNDED
    REFUNDED
  }
  class FulfilmentStatus {
    <<enumeration>>
    UNFULFILLED
    PACKED
    IN_TRANSIT
    DELIVERED
    CANCELLED
  }
  class PaymentApi {
    <<interface>>
    +initiate(command) PaymentInitiated
    +refund(orderId, amount, reason)
  }
  class PaymentService
  class PaymentGateway {
    <<interface>>
    +initiate(request) GatewayResult
  }
  class SimulatedPaymentGateway

  CheckoutController --> CheckoutService
  CheckoutService --> OrderPricingCalculator
  CheckoutService --> OrderRepository
  CheckoutService ..> PaymentApi : calls
  OrderPricingCalculator --> ShippingFeeStrategy
  StandardShipping ..|> ShippingFeeStrategy
  ExpressShipping ..|> ShippingFeeStrategy
  OrderStatusService --> OrderRepository
  Order "1" *-- "many" OrderItem
  Order --> OrderPaymentStatus
  Order --> FulfilmentStatus
  PaymentService ..|> PaymentApi
  PaymentService --> PaymentGateway
  SimulatedPaymentGateway ..|> PaymentGateway
```

What it shows: the order module calls payment only through the `PaymentApi`
contract. Payment itself depends on a `PaymentGateway` contract, so the
simulated gateway can later be replaced by a real one. Shipping fee rules are
interchangeable strategies.

## 3. Sequence: checkout

```mermaid
sequenceDiagram
  autonumber
  actor App as Customer app
  participant CC as CheckoutController
  participant CS as CheckoutService
  participant OR as OrderRepository
  participant UA as UserApi
  participant CA as CartApi
  participant PA as ProductCatalogApi
  participant IA as InventoryApi
  participant PY as PaymentApi
  participant NA as NotificationApi

  App->>CC: POST /checkout (Idempotency-Key, addressId, method)
  CC->>CS: checkout(callerUserId, request, key)
  CS->>OR: find order by user and key
  alt same key seen before
    OR-->>CS: existing order
    CS-->>CC: original response, no new order
  else first time
    OR-->>CS: nothing found
    CS->>UA: getOwnedAddress(userId, addressId)
    UA-->>CS: address snapshot (or ADDRESS_NOT_FOUND)
    CS->>CA: getCart(userId)
    CA-->>CS: cart lines (or CART_EMPTY)
    CS->>PA: getVariants(variantIds)
    PA-->>CS: names, prices, GST, seller
    CS->>CS: calculate subtotal, tax, shipping fee, total
    CS->>OR: save order UNPAID and UNFULFILLED with expiresAt, plus items
    CS->>IA: reserve(orderId, lines, expiresAt)
    IA-->>CS: allocations (or OUT_OF_STOCK, which rolls everything back)
    CS->>PY: initiate(orderId, userId, total, method, key)
    PY->>NA: sendOtp(userId, code)
    PY-->>CS: paymentId and status OTP_PENDING
    CS->>CA: clear(userId)
    CS-->>CC: checkout result
  end
  CC-->>App: 201 Created (order UNPAID, payment OTP_PENDING)
```

## 4. Sequence: payment succeeds

```mermaid
sequenceDiagram
  autonumber
  actor App as Customer app
  participant PC as PaymentController
  participant PS as PaymentService
  participant EV as Spring events
  participant OL as OrderPaymentListener
  participant OS as OrderStatusService
  participant IA as InventoryApi
  participant SA as ShippingApi
  participant NA as NotificationApi

  App->>PC: POST /payments/55/verify-otp (otp)
  PC->>PS: verifyOtp(callerUserId, 55, otp)
  PS->>PS: load payment 55, check owner, status and OTP
  alt payment already SUCCESS
    PS-->>PC: same success result, no event published
  else OTP correct
    PS->>PS: save payment as SUCCESS
    PS->>EV: publish PaymentSucceeded(orderId 101, paymentId 55)
    EV->>OL: onPaymentSucceeded(event)
    OL->>OS: markPaid(101)
    OS->>IA: confirm(101)
    OS->>SA: createShipments(101, lines)
    OS->>NA: send order confirmed
    OL-->>EV: done
    PS-->>PC: SUCCESS
  end
  PC-->>App: 200 OK
```

Notes:
1. In a plain Spring event the listener runs inside `publishEvent`, on the same
   thread. Phase 7 decides which parts must share one database transaction
   (`@Transactional`, `@TransactionalEventListener`).
2. Sending the OTP inside `payment.initiate` can send a message even if the
   checkout later rolls back. Phase 7 moves sending to "after the transaction
   commits".
