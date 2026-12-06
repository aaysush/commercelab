# CommerceLab — Low-Level Design (LLD)

Status: DESIGN DRAFT v1. Covers Release 1 in detail. Release 2 and 3 modules
(partner, returns, trips, reports, audit) get their classes when those releases
start. Nothing here is code yet. Names are the plan, and you may rename them
when you implement.

Related: HLD.md (the big picture), UML.md (diagrams), API.md (endpoints),
STATE_MACHINES.md (status rules), PRINCIPLES.md and PATTERNS.md (why).

---

## 1. Package layout

```text
com.commercelab
├── CommerceLabApplication
├── common            shared helpers with NO business rules
├── config            application-wide configuration beans
├── security          JWT, security filter chain, current-user helper
│
├── user              accounts, login, addresses, admin user management
├── product           categories, brands, products, variants, search
├── inventory         locations, stock, reservations, stock ledger
├── cart              the shopping cart
├── order             checkout, orders, statuses, cancellation
├── payment           simulated gateway, OTP, refunds
├── shipping          shipments (trips and drivers arrive in Release 2)
└── notification      sends OTPs and messages (a leaf module)
```

Inside every business module:

```text
<module>/
├── api/          PUBLIC. The only package other modules may import.
│                 Holds the contract interface, small data objects, and events.
├── controller/   HTTP endpoints          (internal)
├── service/      business rules          (internal)
├── repository/   database access         (internal)
├── entity/       database-mapped classes (internal)
├── dto/          request/response objects for the REST API (internal)
├── mapper/       entity <-> DTO conversion (internal)
├── listener/     event listeners         (internal)
├── job/          scheduled jobs          (internal)
└── exception/    module-specific errors  (internal)
```

Create a folder only when the module has something to put in it.

**The `api` package is how boundaries become real.** Earlier rule: "a module is
used only through its public interface". In Java terms, the `api` package is that
interface. Everything else is internal, and other modules must not import it. Later
(Phase 13) an architecture test (ArchUnit) will fail the build if someone breaks
the rule. Alternatives: Spring Modulith (a library that checks module boundaries)
or separate Maven modules (strongest, but heavy). We start with plain packages.

Two deliberate differences from the first package sketch in the steering file:
1. **No top-level `scheduler` package.** A job belongs to the module whose rules it
   uses (`order.job.UnpaidOrderExpiryJob`). That keeps cohesion high.
2. **`category` lives inside `product`**, as decided earlier. `wishlist`, `coupon`,
   `review` are added when those features arrive. `messaging` (Kafka) arrives in
   Phase 10.

---

## 2. Shared packages

### common
| Class | Job |
|---|---|
| `ErrorCode` (enum) | All error codes from API.md (`OUT_OF_STOCK`, `INVALID_OTP`, ...) with their HTTP status |
| `BusinessException` | Base class for every expected business error. Carries an `ErrorCode` and a message |
| `NotFoundException`, `ConflictException`, `ForbiddenException`, `BadRequestException` | Subtypes so most errors need no new class |
| `GlobalExceptionHandler` | One place that turns exceptions into the `ProblemDetail` JSON shape (`@RestControllerAdvice`) |
| `PagedResponse<T>` | The paging envelope from API.md |
| `AuditableEntity` | Base class giving entities `createdAt` and `updatedAt` |
| `MoneyUtils` | Rounds and formats `BigDecimal` money consistently (2 decimals) |

### config
| Class | Job |
|---|---|
| `ClockConfig` | Provides a `Clock` bean. Code asks the `Clock` for "now" instead of calling `Instant.now()`, so expiry logic can be tested with a fake time |
| `SchedulingConfig` | Turns on `@Scheduled` jobs |
| `OpenApiConfig` | Swagger/OpenAPI setup (Phase 6) |
| `AppProperties` | Typed settings from `application.yml` (order expiry minutes, OTP lifetime, lockout limits) |

### security
| Class | Job |
|---|---|
| `SecurityConfig` | The `SecurityFilterChain`: which URLs are public, which need roles |
| `JwtProperties` | Secret, lifetimes (from configuration) |
| `JwtService` | Creates and verifies access tokens |
| `JwtAuthenticationFilter` | Reads the `Authorization` header, validates it, puts the caller into the `SecurityContext` |
| `AuthenticatedUser` (record) | `userId`, `publicId`, `roles`: who is calling |
| `CurrentUser` | Helper that returns the `AuthenticatedUser` of the current request |

---

## 3. Business modules (Release 1)

### user
| Layer | Classes |
|---|---|
| controller | `AuthController` (`/auth/**`), `MeController` (`/users/me`), `AddressController`, `AdminUserController` |
| service | `AuthService` (register, login, refresh, logout, email verify, password reset), `UserService`, `AddressService`, `AdminUserService`, `RefreshTokenService`, `VerificationTokenService` |
| repository | `UserRepository`, `RoleRepository`, `AddressRepository`, `RefreshTokenRepository`, `VerificationTokenRepository`, `BusinessAccountRepository`, `BusinessMemberRepository` |
| entity | `User`, `Role`, `UserPersonalDetails` (table `user_details`), `Address`, `BusinessAccount`, `BusinessMember`, `RefreshToken`, `VerificationToken` (`EmployeeDetails`, `DriverDetails` in Release 2) |
| dto | `RegisterRequest`, `RegisterResponse`, `LoginRequest`, `TokenResponse`, `RefreshRequest`, `UserMeResponse`, `UpdateProfileRequest`, `AddressRequest`, `AddressResponse`, `CreateStaffRequest` |
| exception | `EmailAlreadyRegisteredException`, `InvalidCredentialsException`, `AccountLockedException`, `AccountNotActiveException` (all extend `BusinessException`) |
| api | `UserApi` (`getOwnedAddress`, `getContact`), `AddressSnapshot`, `UserContact` |

### product
| Layer | Classes |
|---|---|
| controller | `ProductController` (public browse), `ProductAdminController`, `CategoryController`, `BrandController` |
| service | `ProductQueryService` (search and detail), `ProductCommandService`, `CategoryService`, `BrandService` |
| repository | `ProductRepository`, `ProductVariantRepository`, `CategoryRepository`, `BrandRepository`, `ProductImageRepository`, plus search conditions (Specification pattern, Phase 5/12) |
| entity | `Product`, `ProductVariant`, `Category`, `Brand`, `ProductImage` |
| dto | `ProductSearchCriteria`, `ProductListItem`, `ProductDetail`, `VariantDetail`, `CreateProductRequest`, `UpdateProductRequest`, `CreateVariantRequest`, `CategoryNode` |
| mapper | `ProductMapper` |
| api | `ProductCatalogApi` (`getVariants(ids)`), `VariantSnapshot` (name, sku, attributes, prices, GST, seller) |

### inventory
| Layer | Classes |
|---|---|
| controller | `LocationController`, `InventoryController` |
| service | `InventoryService` (receive, adjust), `StockReservationService` (reserve, confirm, release, restore), `InventoryQueryService`, `FulfilmentLocationSelector` (interface; Strategy: chooses which location serves a line. Release 1 picks the first warehouse with enough stock) |
| repository | `LocationRepository`, `InventoryRepository`, `StockReservationRepository`, `StockMovementRepository` |
| entity | `Location`, `InventoryItem` (with embedded `InventoryItemId` for the two-part key), `StockReservation`, `StockMovement` |
| dto | `ReceiveStockRequest`, `AdjustStockRequest`, `InventoryResponse`, `LocationRequest`, `MovementResponse` |
| job | `StaleReservationCleanupJob` (safety net: expires ACTIVE reservations long past `expires_at`) |
| api | `InventoryApi`, `StockLine`, `Allocation`, `Availability` |

### cart
| Layer | Classes |
|---|---|
| controller | `CartController` |
| service | `CartService` |
| repository | `CartRepository`, `CartItemRepository` |
| entity | `Cart`, `CartItem` |
| dto | `AddCartItemRequest`, `UpdateCartItemRequest`, `CartResponse`, `CartItemResponse` |
| api | `CartApi` (`getCart(userId)`, `clear(userId)`), `CartSnapshot` |

### order
| Layer | Classes |
|---|---|
| controller | `CheckoutController`, `OrderController` (list, detail, cancel, reorder, shipments), `SupportOrderController` |
| service | `CheckoutService` (the Facade over the checkout steps), `OrderQueryService`, `OrderStatusService` (the only class allowed to change order statuses; writes history), `OrderCancellationService`, `OrderPricingCalculator`, `OrderNumberGenerator` |
| strategy | `ShippingFeeStrategy` (interface), `StandardShipping`, `ExpressShipping` |
| repository | `OrderRepository`, `OrderItemRepository`, `OrderStatusHistoryRepository` |
| entity | `Order`, `OrderItem`, `OrderStatusHistory`; enums `OrderPaymentStatus`, `FulfilmentStatus` (each with `canMoveTo`) |
| dto | `CheckoutRequest`, `CheckoutResponse`, `OrderSummary`, `OrderDetail`, `OrderItemView`, `ReorderItem`, `CancelOrderRequest` |
| listener | `PaymentEventListener` (`PaymentSucceeded`, `PaymentFailed`, `RefundCompleted`), `ShipmentEventListener` (`ShipmentStatusChanged`) |
| job | `UnpaidOrderExpiryJob` |
| exception | `OrderNotFoundException`, `OrderNotCancellableException`, `IllegalStatusTransitionException` (shared from common) |
| api | `OrderCancelled` event (published; nobody listens in Release 1) |

`OrderPaymentStatus` is named that way on purpose: `payment` has its own
`PaymentStatus`. Two classes with the same name in different modules cause
confusing imports.

### payment
| Layer | Classes |
|---|---|
| controller | `PaymentController` |
| service | `PaymentService` (initiate, verify OTP, resend OTP, refund), `OtpService` (create, hash, check, attempts) |
| gateway | `PaymentGateway` (interface), `SimulatedPaymentGateway` (the Adapter target for a real gateway later), `GatewaySignatureVerifier` |
| repository | `PaymentRepository`, `PaymentOtpRepository`, `PaymentCallbackRepository`, `PaymentRefundRepository` |
| entity | `Payment`, `PaymentOtp`, `PaymentCallback`, `PaymentRefund`; enum `PaymentStatus` (with `canMoveTo`) |
| dto | `VerifyOtpRequest`, `PaymentResponse`, `NewPaymentRequest` |
| exception | `InvalidOtpException`, `OtpExpiredException`, `OtpAttemptsExceededException`, `PaymentAlreadyCompletedException` |
| api | `PaymentApi`, `InitiatePayment`, `PaymentInitiated`; events `PaymentSucceeded`, `PaymentFailed`, `RefundCompleted` |

### shipping (Release 1: staff-driven)
| Layer | Classes |
|---|---|
| controller | `StaffShipmentController` |
| service | `ShipmentService` (create, change status), `TrackingNumberGenerator` |
| repository | `ShipmentRepository`, `ShipmentItemRepository`, `ShipmentStatusHistoryRepository` |
| entity | `Shipment`, `ShipmentItem`, `ShipmentStatusHistory`; enums `ShipmentStatus` (with `canMoveTo`), `ShipmentItemStatus` (`Vehicle`, `Trip` in Release 2) |
| dto | `ShipmentView`, `UpdateShipmentStatusRequest` |
| api | `ShippingApi` (`createShipments`, `cancelShipments`, `hasPickedUp`, `shipmentsOf`), `ShipmentLine`, `ShipmentView`; event `ShipmentStatusChanged` |

### notification (a leaf module)
See section 8.

---

## 4. Who may call whom

See the dependency map in UML.md section 1.

| Rule | Why |
|---|---|
| **Order is the coordinator.** It calls cart, product, inventory, payment, shipping, user and notification directly | One place knows the checkout and cancellation steps |
| Payment and shipping reach order **only through events** | Avoids dependency cycles |
| **Notification is a leaf.** Others call it. It calls only `user.api` for contact details and listens to nothing | If it listened to events from payment or shipping, it would form a cycle (payment calls notification for OTPs) |
| Modules pass **ids and small data objects**, never entities | Entities belong to their module's database mapping |
| No cycles anywhere | A cycle means two modules cannot be understood, tested or split apart alone |

**A refinement of an earlier statement:** earlier we said `inventory` and
`shipping` would each listen to `PaymentSucceeded`. In this design only `order`
listens, then calls `inventory.confirm(...)` and `shipping.createShipments(...)`
itself. Reason: `shipping` needs the order lines, which belong to `order`. If
`shipping` listened, it would have to call back into `order`. Calling forward from
`order` removes that cycle. `STATE_MACHINES.md` section 8 and `HLD.md` were
updated to match.

---

## 5. Contracts between modules (the `api` packages)

Method names are the plan. Parameters use ids and small data objects.

| Contract | Methods | Used by |
|---|---|---|
| `UserApi` | `AddressSnapshot getOwnedAddress(userId, addressId)`; `UserContact getContact(userId)` | order, notification |
| `ProductCatalogApi` | `Map<Long, VariantSnapshot> getVariants(variantIds)` | cart, order |
| `InventoryApi` | `Availability availability(variantIds)`; `List<Allocation> reserve(orderId, lines, expiresAt)`; `void confirm(orderId)`; `void release(orderId)`; `void restore(orderId)` (after a paid order is cancelled) | cart (availability), order |
| `CartApi` | `CartSnapshot getCart(userId)`; `void clear(userId)` | order |
| `PaymentApi` | `PaymentInitiated initiate(InitiatePayment)`; `void refund(orderId, amount, reason)` | order |
| `ShippingApi` | `void createShipments(orderId, lines)`; `void cancelShipments(orderId)`; `boolean hasPickedUp(orderId)`; `List<ShipmentView> shipmentsOf(orderId)` | order |
| `NotificationApi` | `void send(NotificationRequest)` | order, payment, shipping |

Events (published in the publisher's `api` package):

| Event | Published by | Listened to by |
|---|---|---|
| `PaymentSucceeded(orderId, paymentId)` | payment | order |
| `PaymentFailed(orderId, paymentId)` | payment | order |
| `RefundCompleted(orderId, refundId, amount)` | payment | order |
| `ShipmentStatusChanged(shipmentId, orderId)` | shipping | order |
| `OrderCancelled(orderId)` | order | nobody in Release 1 |

---

## 6. Scheduled jobs

| Job | Module | Runs | What it does |
|---|---|---|---|
| `UnpaidOrderExpiryJob` | order | every minute | Finds UNPAID, UNFULFILLED orders past `expires_at`; for each one, in its own transaction: cancels it and calls `inventory.release(orderId)` |
| `StaleReservationCleanupJob` | inventory | every 5 minutes | Safety net: ACTIVE reservations expired for a while are marked EXPIRED and their quantity released |
| `PaymentReconciliationJob` | payment | Release 3 | Resolves payments stuck in INITIATED or OTP_PENDING |
| `LocationHistoryCleanupJob` | shipping | Release 3 | Deletes location history older than 30 days |

Each job processes one order per transaction, so one bad row cannot block the rest.

---

## 7. Errors

1. A business rule is broken: the service throws a `BusinessException` subtype
   with an `ErrorCode`.
2. `GlobalExceptionHandler` catches it and writes the `ProblemDetail` JSON
   (`code`, `title`, `status`, `detail`, `instance`, `timestamp`).
3. Validation errors (`@Valid`) become 400 with an `errors` list.
4. Anything unexpected becomes a 500 with a generic message. The real stack trace
   goes to the log, never to the client.
5. Controllers never catch exceptions to hide them.

---

## 8. Notification module (Release 1 design)

**Purpose:** deliver messages (OTPs, order updates) so other modules do not know
about email or SMS.

**Contract:**
```text
NotificationApi.send(NotificationRequest)
NotificationRequest: userId, type, parameters (for example the OTP code)
```

**Types in Release 1:** `EMAIL_VERIFICATION`, `PASSWORD_RESET`, `PAYMENT_OTP`,
`ORDER_CONFIRMED`, `ORDER_CANCELLED`, `SHIPMENT_UPDATE`, `DELIVERY_OTP`
(`DELIVERY_OTP` is used from Release 2).

**Internal classes:**
| Class | Job |
|---|---|
| `NotificationService` | Implements `NotificationApi`: looks up the user's contact through `UserApi`, picks the channel, builds the text |
| `NotificationChannel` (interface) | A way to deliver: `send(contact, subject, body)` (Strategy pattern) |
| `LoggingEmailChannel`, `LoggingSmsChannel` | Release 1 versions that write the message to the application log instead of sending it |
| `MessageTemplates` | The text for each type |

**Decisions:**
1. In Release 1 nothing is really sent. The OTP appears in the log so you can test.
   **OTPs must never be logged in a production profile.** Logging is allowed only
   in the `dev` profile (Phase 2 teaches profiles).
2. A notification failure must not fail checkout or payment. `send` catches its own
   errors and logs them.
3. Real email (SMTP or a provider) replaces the logging channels later, with no
   change in callers.
4. Release 2 adds a `notifications` table (history, retries), and the Kafka phase
   makes sending asynchronous.

---

## 9. Naming and style conventions

| Topic | Rule |
|---|---|
| Entity vs DTO | Entities are never returned by controllers. Requests end in `Request`, responses in `Response`, views in `View` or `Summary`/`Detail` |
| Classes | `UpperCamelCase`. Services end in `Service`, repositories in `Repository`, controllers in `Controller` |
| Clash to avoid | An entity named `UserDetails` would clash with Spring Security's `UserDetails`. The entity is `UserPersonalDetails` (still mapped to the table `user_details`) |
| Clash to avoid | Order and payment each have a status enum. Names: `OrderPaymentStatus`, `FulfilmentStatus`, `PaymentStatus`, `ShipmentStatus` |
| Constructor injection | Dependencies come through the constructor and are `final` |
| Time | Always inject `Clock`, never call `Instant.now()` in business code |
| Money | `BigDecimal`, scale 2, `RoundingMode.HALF_UP`. Never `double` |
| Ids across modules | `Long` ids, not entity objects |
| Status changes | Only through the status service / enum `canMoveTo`, never by setting a field directly |

---

## 10. Transaction boundaries (preview, taught in Phase 7)

| Operation | Boundary |
|---|---|
| `CheckoutService.checkout` | One transaction: order, items, reservation, payment row, cart clear |
| `PaymentService.verifyOtp` | One transaction that includes the order's reaction (mark paid, confirm stock, create shipments) because the listener runs inside `publishEvent` |
| `UnpaidOrderExpiryJob` | One transaction per order |
| Sending messages | After the transaction commits (so a rolled-back checkout sends nothing) |

---

## 11. Suggested build order (used from Phase 3)

1. `common`, `config`, `security` skeleton, health endpoint
2. `user`: register, login, `/users/me`, addresses
3. `product`: categories, brands, products, variants, search
4. `inventory`: locations, receive stock, availability
5. `cart`
6. `payment` (simulated gateway, OTP) and `order` (checkout, statuses) together
7. `shipping` (staff status changes) and `notification` (logging channels)
8. Scheduled jobs, then hardening (Phase 7 and 8)

---

## 12. Gaps and decisions found while designing

1. `orders` needed `request_fingerprint` so the API can detect "same key, different
   request". Added to `order.sql` and `DATABASE.md`.
2. The JWT needs the internal `uid` claim so ownership checks do not need a
   database lookup on every request. Added to `AUTH.md`.
3. Dependency cycle around `shipping` and `notification` resolved: `order`
   coordinates, `notification` is a leaf (section 4).
4. Open: which location serves a partner product in Release 2. Likely the partner's
   own location, through the same `FulfilmentLocationSelector`.
5. Open: the checkout facade grows large. If `CheckoutService` passes about 150
   lines, split it into steps (Chain of Responsibility, Phase 12).
