# CommerceLab — API Specification (Release 1 in detail)

Status: DESIGN DRAFT v1. No code exists yet.
Based on: SRS.md, HLD.md, schema/DATABASE.md.
Release 2 and 3 endpoints are listed at the end as outlines only.

---

## 1. API conventions (apply to every endpoint)

| Topic | Rule |
|---|---|
| Base path | `/api/v1`. The version is in the URL so a future breaking change can be `/api/v2`. |
| Format | JSON in and out (`Content-Type: application/json`). Field names are `camelCase`. |
| URLs | Nouns, plural, lowercase (`/orders`, `/products`). The action is the HTTP method, not the URL. Exceptions are real actions that are not CRUD (`/checkout`, `/cancel`, `/verify-otp`). |
| Authentication | Header `Authorization: Bearer <accessToken>` (JWT, Phase 8). Endpoints marked Public need no token. |
| Authorization | Role check on every endpoint (column "Who"). Failing it returns 403. |
| Ownership | A user can only touch their own data. Another user's order or cart returns **404** (not 403), so the existence of the record is not revealed. |
| Ids in URLs | Users: `publicId` (UUID). Orders: `orderNumber`. Others: numeric ids. Internal `user_id` is never exposed. |
| Money | JSON **string** with 2 decimals plus a currency: `"amount": "1499.00", "currency": "INR"`. Strings avoid floating-point rounding in clients. |
| Time | ISO-8601 in UTC: `"2026-11-17T10:30:00Z"`. |
| Pagination | Query `page` (starts at 0) and `size` (default 20, max 100). Response envelope below. |
| Sorting | Query `sort=field,direction`, e.g. `sort=sellingPrice,asc`. Only whitelisted fields are accepted. |
| Idempotency | `POST /checkout` and payment creation require header `Idempotency-Key: <unique string>`. Repeating the same key returns the original result. |
| DTOs | Requests and responses are separate DTO classes. Database entities are never returned directly. |
| Validation | Every request body is validated. Failures return 400 with a list of field errors. |

### Paged response envelope
```json
{
  "content": [ ... ],
  "page": 0,
  "size": 20,
  "totalElements": 134,
  "totalPages": 7
}
```

### Error response (RFC 7807 "problem details")
Every error has the same shape, so clients handle all errors the same way.
```json
{
  "type": "https://commercelab.dev/errors/out-of-stock",
  "title": "Out of stock",
  "status": 409,
  "code": "OUT_OF_STOCK",
  "detail": "Only 2 units of SKU TSH-BLU-M are available.",
  "instance": "/api/v1/checkout",
  "timestamp": "2026-11-17T10:30:00Z",
  "errors": [ { "field": "quantity", "message": "must be at most 2" } ]
}
```
`errors` appears only for validation failures.

### Status codes used

| Code | Meaning in CommerceLab |
|---|---|
| 200 OK | Success, with a body |
| 201 Created | New record created. `Location` header points to it |
| 204 No Content | Success, nothing to return (deletes) |
| 400 Bad Request | Invalid input or validation failure |
| 401 Unauthorized | Missing, expired or invalid token (or wrong password at login) |
| 403 Forbidden | Logged in, but this role may not do this |
| 404 Not Found | Does not exist, or is not yours |
| 409 Conflict | Valid request that clashes with current state: duplicate email, out of stock, illegal status change, payment already done |
| 429 Too Many Requests | Rate limit hit (login, OTP) |
| 500 | Our bug. The body never exposes internals |

### Error codes (the `code` field)

| Code | When |
|---|---|
| VALIDATION_FAILED | 400, bad fields |
| EMAIL_ALREADY_REGISTERED | 409 |
| INVALID_CREDENTIALS | 401 |
| ACCOUNT_LOCKED | 403 |
| ACCOUNT_NOT_ACTIVE | 403 |
| OUT_OF_STOCK | 409 |
| CART_EMPTY | 409 |
| ADDRESS_NOT_FOUND | 404 |
| ILLEGAL_STATUS_TRANSITION | 409 |
| ORDER_EXPIRED | 409 |
| ORDER_NOT_CANCELLABLE | 409 |
| PAYMENT_ALREADY_COMPLETED | 409 |
| INVALID_OTP | 400 |
| OTP_EXPIRED | 400 |
| OTP_ATTEMPTS_EXCEEDED | 429 |
| IDEMPOTENCY_KEY_REUSED_WITH_DIFFERENT_REQUEST | 409 |
| RETURN_NOT_ALLOWED | 409 |

---

## 2. Roles used in the "Who" column

PUBLIC (no login), AUTH (any logged-in user), CUSTOMER, STORE_BUYER,
PARTNER_SELLER, WAREHOUSE_STAFF, DRIVER, SUPPORT_AGENT, ANALYST, ADMIN.
"BUYER" means CUSTOMER or STORE_BUYER.

---

## 3. Release 1 endpoints

### 3.1 Authentication (user module)

| Method | Path | Who | What it does | Success | Errors |
|---|---|---|---|---|---|
| POST | `/auth/register` | PUBLIC | Create an account | 201 | 400, 409 EMAIL_ALREADY_REGISTERED |
| POST | `/auth/verify-email` | PUBLIC | Confirm email with a token or OTP | 200 | 400 |
| POST | `/auth/login` | PUBLIC | Get tokens | 200 | 401, 403 ACCOUNT_LOCKED, 429 |
| POST | `/auth/refresh` | PUBLIC | Swap a refresh token for a new access token | 200 | 401 |
| POST | `/auth/logout` | AUTH | Invalidate the refresh token | 204 | 401 |

**Register request**
```json
{
  "email": "priya@example.com",
  "password": "S3cure#Pass",
  "phone": "+919876543210",
  "fullName": "Priya Sharma",
  "accountType": "INDIVIDUAL_BUYER",
  "business": null
}
```
- `accountType` is one of `INDIVIDUAL_BUYER`, `WHOLESALE_BUYER`, `PARTNER_SELLER`.
- `business` is required for the last two: `{ "businessName", "gstin", "pan", "contactPhone" }`.
- There is **no `roles` field**. The server decides roles from `accountType`. Any attempt to send staff roles is ignored or rejected.
- Partner seller accounts are created with `approvalStatus = PENDING`.

**Register response (201)**
```json
{
  "userId": "7c1e4a52-9d0a-4d6e-8c43-2f1f0d3b9a10",
  "email": "priya@example.com",
  "status": "PENDING_VERIFICATION",
  "roles": ["CUSTOMER"]
}
```

**Login request / response**
```json
{ "email": "priya@example.com", "password": "S3cure#Pass" }
```
```json
{
  "accessToken": "eyJhbGciOi...",
  "refreshToken": "d1b6c0...",
  "tokenType": "Bearer",
  "expiresIn": 900,
  "roles": ["CUSTOMER"]
}
```
`expiresIn` is in seconds. The access token is short-lived (15 minutes). The
refresh token lives longer (7 days) and is stored hashed on the server. The
wrong-password message is always the same, so an attacker cannot tell whether
an email exists.

### 3.2 My account (user module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/users/me` | AUTH | My account, details and roles | 200 |
| PUT | `/users/me` | AUTH | Update name, gender, date of birth, language | 200 |
| PUT | `/users/me/password` | AUTH | Change password (needs old password) | 204 |
| GET | `/users/me/addresses` | AUTH | My saved addresses | 200 |
| POST | `/users/me/addresses` | AUTH | Add an address | 201 |
| PUT | `/users/me/addresses/{addressId}` | AUTH | Edit an address | 200 |
| DELETE | `/users/me/addresses/{addressId}` | AUTH | Remove (soft delete) | 204 |
| POST | `/users/me/addresses/{addressId}/default` | AUTH | Make it my default | 204 |

Using `/users/me` means the user id is never in the URL and a user can never
ask for someone else's profile by changing a number.

**Address request**
```json
{
  "label": "HOME",
  "recipientName": "Priya Sharma",
  "recipientPhone": "+919876543210",
  "line1": "12 MG Road",
  "line2": "Flat 4B",
  "landmark": "Near City Mall",
  "city": "Pune",
  "state": "Maharashtra",
  "pincode": "411001",
  "isDefault": true
}
```

### 3.3 Administration (user module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| POST | `/admin/users` | ADMIN | Create a staff account (employee/driver/analyst/support/warehouse) | 201 |
| GET | `/admin/users` | ADMIN | Search users (`role`, `status`, `q`, paged) | 200 |
| GET | `/admin/users/{userId}` | ADMIN | One user, with roles | 200 |
| PATCH | `/admin/users/{userId}/status` | ADMIN | Suspend, reactivate or deactivate | 200 |
| PUT | `/admin/users/{userId}/roles` | ADMIN | Replace a user's roles | 200 |

Every call in this section writes an audit record (Release 3 adds the audit
module; until then it is logged).

### 3.4 Catalogue: browsing (product module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/categories` | PUBLIC | Whole category tree | 200 |
| GET | `/categories/{categoryId}` | PUBLIC | One category with its children | 200 |
| GET | `/brands` | PUBLIC | List brands | 200 |
| GET | `/products` | PUBLIC | Search, filter, sort, page | 200 |
| GET | `/products/{productId}` | PUBLIC | One product with variants and images | 200 |

**Search and filter query parameters for `GET /products`**

| Param | Example | Meaning |
|---|---|---|
| `q` | `q=cotton shirt` | Text match on name, description, brand |
| `categoryId` | `categoryId=12` | In this category **and its sub-categories** |
| `brandId` | `brandId=5` | Brand filter (repeatable) |
| `minPrice`, `maxPrice` | `minPrice=300&maxPrice=600` | Selling-price range |
| `sellerId` | `sellerId=9` | A partner seller; omit for all |
| `owner` | `owner=COMMERCELAB` | `COMMERCELAB` or `PARTNER` |
| `inStock` | `inStock=true` | Only items with stock available |
| `attr.<name>` | `attr.size=M&attr.color=Blue` | Variant attributes |
| `sort` | `sort=sellingPrice,asc` | `sellingPrice`, `createdAt`, `name` (rating later) |
| `page`, `size` | `page=0&size=20` | Paging |

A search with no matches returns 200 and an empty `content` list, not an error.

**Product list item (inside `content`)**
```json
{
  "productId": 101,
  "name": "Cotton T-shirt",
  "brand": "BrandX",
  "categoryId": 12,
  "primaryImageUrl": "https://cdn.../tshirt.jpg",
  "minPrice": "499.00",
  "maxPrice": "549.00",
  "currency": "INR",
  "inStock": true,
  "seller": { "type": "COMMERCELAB" }
}
```

**Product detail**
```json
{
  "productId": 101,
  "name": "Cotton T-shirt",
  "description": "100% cotton...",
  "brand": "BrandX",
  "categoryPath": ["Clothing", "T-shirts"],
  "seller": { "type": "PARTNER", "businessId": 9, "name": "Style Hub" },
  "images": [ { "url": "https://cdn.../1.jpg", "altText": "Front", "isPrimary": true } ],
  "variants": [
    {
      "variantId": 5001,
      "skuCode": "TSH-BLU-M",
      "attributes": { "size": "M", "color": "Blue" },
      "mrp": "699.00",
      "sellingPrice": "499.00",
      "currency": "INR",
      "inStock": true,
      "availableQuantity": 3
    }
  ]
}
```
`availableQuantity` is capped (for example shown only when 10 or fewer) so
competitors cannot read exact stock levels. `costPrice` is never returned.

### 3.5 Catalogue: management (product module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| POST | `/products` | ADMIN, WAREHOUSE_STAFF | Create a product with at least one variant | 201 |
| PUT | `/products/{productId}` | ADMIN, WAREHOUSE_STAFF | Update shared fields | 200 |
| PATCH | `/products/{productId}/status` | ADMIN, WAREHOUSE_STAFF | Activate, deactivate, archive | 200 |
| POST | `/products/{productId}/variants` | ADMIN, WAREHOUSE_STAFF | Add a variant | 201 |
| PUT | `/variants/{variantId}` | ADMIN, WAREHOUSE_STAFF | Update price, attributes, status | 200 |
| POST | `/products/{productId}/images` | ADMIN, WAREHOUSE_STAFF | Add an image record | 201 |
| POST | `/categories` | ADMIN | Create a category | 201 |
| PUT | `/categories/{categoryId}` | ADMIN | Update a category | 200 |
| POST | `/brands` | ADMIN | Create a brand | 201 |

In Release 2 these same endpoints also accept PARTNER_SELLER, limited to their
own products (FR-15).

### 3.6 Inventory (inventory module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/locations` | ADMIN, WAREHOUSE_STAFF | List locations | 200 |
| POST | `/locations` | ADMIN | Add a warehouse | 201 |
| PUT | `/locations/{locationId}` | ADMIN | Update a location | 200 |
| GET | `/inventory` | ADMIN, WAREHOUSE_STAFF | Stock levels (`variantId`, `locationId`, `lowStock=true`, paged) | 200 |
| POST | `/inventory/receive` | ADMIN, WAREHOUSE_STAFF | Add received stock | 200 |
| POST | `/inventory/adjust` | ADMIN, WAREHOUSE_STAFF | Correct stock with a reason (damage, count fix) | 200 |
| GET | `/inventory/movements` | ADMIN, WAREHOUSE_STAFF | The stock ledger (`variantId`, `locationId`, date range, paged) | 200 |

**Receive request**
```json
{ "variantId": 5001, "locationId": 1, "quantity": 50, "note": "Supplier delivery #884" }
```
Stock is never set directly to a number. Every change is a `receive` or
`adjust` that writes a row to `stock_movements`.

### 3.7 Cart (cart module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/cart` | BUYER | My cart with current prices and availability | 200 |
| POST | `/cart/items` | BUYER | Add an item (same variant again adds to quantity) | 200 |
| PUT | `/cart/items/{cartItemId}` | BUYER | Set the quantity | 200 |
| DELETE | `/cart/items/{cartItemId}` | BUYER | Remove one line | 204 |
| DELETE | `/cart` | BUYER | Empty the cart | 204 |

**Add item request**
```json
{ "variantId": 5001, "quantity": 2 }
```

**Cart response**
```json
{
  "cartId": 33,
  "items": [
    {
      "cartItemId": 901,
      "variantId": 5001,
      "productName": "Cotton T-shirt",
      "skuCode": "TSH-BLU-M",
      "attributes": { "size": "M", "color": "Blue" },
      "unitPrice": "499.00",
      "quantity": 2,
      "lineTotal": "998.00",
      "available": true,
      "warning": null
    }
  ],
  "subtotal": "998.00",
  "currency": "INR"
}
```
`warning` is filled when something changed since the item was added, for
example `"PRICE_CHANGED"` or `"ONLY_1_LEFT"`. The cart never reserves stock.

### 3.8 Checkout and orders (order module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| POST | `/checkout` | BUYER | Turn my cart into an order and start payment | 201 |
| GET | `/orders` | BUYER | My orders (filters `paymentStatus`, `fulfilmentStatus`; paged, newest first) | 200 |
| GET | `/orders/{orderNumber}` | BUYER | One of my orders in detail | 200 |
| POST | `/orders/{orderNumber}/cancel` | BUYER | Cancel (only before it ships) | 200 |
| GET | `/orders/reorder` | BUYER | Distinct products I have ever bought (paged) | 200 |
| GET | `/orders/{orderNumber}/shipments` | BUYER | Shipments of my order | 200 |

`GET /orders` sections map to the `status` filter:
in transit = `fulfilmentStatus=IN_TRANSIT`, completed = `fulfilmentStatus=DELIVERED`,
cancelled = `fulfilmentStatus=CANCELLED`, awaiting payment =
`paymentStatus=UNPAID&fulfilmentStatus=UNFULFILLED`, return/replacement = orders
with return requests (served by `GET /returns`, Release 2; fulfilment status
itself stays DELIVERED).

**Checkout request** (header `Idempotency-Key: 5f1c...` is required)
```json
{ "addressId": 77, "paymentMethod": "UPI" }
```

**What the server does** (in one transaction): reads the cart, checks and
reserves stock, copies the address and prices onto the order, creates the order
with `paymentStatus = UNPAID`, `fulfilmentStatus = UNFULFILLED` and a deadline,
creates the payment as `INITIATED`, sends the OTP. It returns immediately and does not wait for payment.

**Checkout response (201)**
```json
{
  "orderNumber": "CL-20261117-000123",
  "paymentStatus": "UNPAID",
  "fulfilmentStatus": "UNFULFILLED",
  "expiresAt": "2026-11-17T10:40:00Z",
  "totalAmount": "1178.00",
  "currency": "INR",
  "payment": {
    "paymentId": 55,
    "status": "OTP_PENDING",
    "method": "UPI"
  }
}
```
Errors: 409 CART_EMPTY, 409 OUT_OF_STOCK (names the SKU), 404 ADDRESS_NOT_FOUND,
409 IDEMPOTENCY_KEY_REUSED_WITH_DIFFERENT_REQUEST.

**Order detail response (shape)**
```json
{
  "orderNumber": "CL-20261117-000123",
  "paymentStatus": "PAID",
  "fulfilmentStatus": "UNFULFILLED",
  "placedAt": "2026-11-17T10:30:00Z",
  "deliveryAddress": { "recipientName": "Priya Sharma", "line1": "...", "city": "Pune", "state": "Maharashtra", "pincode": "411001" },
  "items": [ { "orderItemId": 4001, "productName": "Cotton T-shirt", "skuCode": "TSH-BLU-M", "attributes": {"size":"M"}, "unitPrice": "499.00", "quantity": 2, "lineTotal": "998.00" } ],
  "subtotal": "998.00",
  "discount": "0.00",
  "tax": "180.00",
  "shipping": "0.00",
  "total": "1178.00",
  "currency": "INR"
}
```

### 3.9 Payments (payment module, simulated gateway)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| POST | `/payments/{paymentId}/verify-otp` | BUYER (owner) | Submit the OTP; payment succeeds or fails | 200 |
| POST | `/payments/{paymentId}/resend-otp` | BUYER (owner) | Send a new OTP (limited) | 204 |
| POST | `/orders/{orderNumber}/payments` | BUYER (owner) | Start a new payment attempt for an order that is still UNPAID and not cancelled (needs `Idempotency-Key`) | 201 |
| GET | `/payments/{paymentId}` | BUYER (owner) | Payment status | 200 |
| POST | `/payments/gateway-callback` | Gateway (signed) | Result sent by the gateway | 200 |

**Verify request / response**
```json
{ "otp": "482913" }
```
```json
{ "paymentId": 55, "status": "SUCCESS", "orderNumber": "CL-20261117-000123" }
```
Behaviour:
- Correct OTP: payment becomes SUCCESS and the `PaymentSucceeded` event is published.
- Wrong OTP: 400 INVALID_OTP (attempt counted). After 3 wrong attempts: 429 OTP_ATTEMPTS_EXCEEDED and the payment becomes FAILED.
- Expired OTP: 400 OTP_EXPIRED. Order past its deadline: 409 ORDER_EXPIRED.
- Verifying a payment that is already SUCCESS returns 200 with the same result and publishes **nothing** (idempotent).

The gateway callback requires a signature header (`X-Signature`). A bad
signature returns 401 and is recorded in `payment_callbacks`.

### 3.10 Shipments, basic staff view (shipping module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/staff/shipments` | WAREHOUSE_STAFF, ADMIN, SUPPORT_AGENT | List shipments (`status`, paged) | 200 |
| GET | `/staff/shipments/{shipmentId}` | same | One shipment | 200 |
| PATCH | `/staff/shipments/{shipmentId}/status` | WAREHOUSE_STAFF, ADMIN | Move to the next allowed status | 200 |

Illegal moves return 409 ILLEGAL_STATUS_TRANSITION. Changing the last
shipment's status updates the order's fulfilment status (FR-39).

### 3.11 Support (order module)

| Method | Path | Who | What it does | Success |
|---|---|---|---|---|
| GET | `/support/orders` | SUPPORT_AGENT, ADMIN | Search any order (`orderNumber`, `email`, `status`) | 200 |
| GET | `/support/orders/{orderNumber}` | SUPPORT_AGENT, ADMIN | Any order in detail | 200 |

---

## 4. Authorization matrix (Release 1)

| Area | PUBLIC | CUSTOMER / STORE_BUYER | WAREHOUSE_STAFF | SUPPORT_AGENT | ANALYST | ADMIN |
|---|---|---|---|---|---|---|
| Register, login | yes | yes | yes | yes | yes | yes |
| Browse and search products | yes | yes | yes | yes | yes | yes |
| Own account and addresses | | yes | yes | yes | yes | yes |
| Cart, checkout, own orders | | yes | | | | |
| Pay (own payments) | | yes | | | | |
| Manage products, variants | | | yes | | | yes |
| Manage categories, brands, locations | | | | | | yes |
| Inventory receive/adjust/view | | | yes | | | yes |
| Staff shipments | | | yes | view | | yes |
| Any order (support) | | | | yes | | yes |
| Create staff, change roles | | | | | | yes |

---

## 5. Release 2 and 3 outline (not detailed yet)

| Release | Area | Endpoints (outline) |
|---|---|---|
| 2 | Partner onboarding | `GET/PATCH /admin/business-accounts` (approve, reject, suspend) |
| 2 | Partner seller tools | `/seller/products`, `/seller/inventory`, `/seller/orders`, `/seller/shipments/{id}/pack` |
| 2 | Returns | `POST /orders/{orderNumber}/items/{orderItemId}/returns`, `GET /returns`, staff approve/reject |
| 2 | Trips and drivers | `/admin/vehicles`, `/admin/trips`, `GET /driver/trips`, `GET /driver/trips/{id}/load`, `PATCH /driver/shipment-items/{id}/status`, `POST /driver/shipments/{id}/deliver` (delivery OTP) |
| 3 | Live location | `POST /driver/trips/{tripId}/location`, `GET /orders/{orderNumber}/shipments/{shipmentId}/location` |
| 3 | Analyst reports | `GET /reports/sales-by-region`, `/reports/profit-by-region`, `/reports/top-products`, `/reports/order-status-counts`, `/reports/low-stock`, `/reports/partner-sales` |

---

## 6. Design decisions and why

1. **URL version (`/api/v1`) over header versioning.** Easier to see, test and cache, and simplest for a beginner. The alternative (a version header) keeps URLs clean but hides the version.
2. **`/users/me` instead of `/users/{id}`.** Removes a whole class of "change the number in the URL" attacks.
3. **404 for other people's records**, so the API does not confirm that a record exists.
4. **Checkout returns before payment finishes** (201 with the order UNPAID), matching the HLD's "never wait" rule. The client then calls verify-otp.
5. **Idempotency key on checkout and payment** so retries and double clicks are safe.
6. **Stock is only changed by `receive` and `adjust`**, so the ledger always explains the numbers.
7. **No roles in the register request.** Roles are decided by the server; the client cannot ask for privileges.
8. **Money as strings.** Avoids floating-point errors in JavaScript and similar clients.
9. **A single error shape** for everything, built on Spring's built-in ProblemDetail support.
10. **Staff endpoints under their own prefixes** (`/admin`, `/staff`, `/support`, `/seller`, `/driver`). Role rules are then easy to apply per prefix, and customer endpoints stay clean.

## 7. Known gaps (to settle later)

- Refresh-token and verification-token tables are now in `schema/identity.sql`
  (see AUTH.md). Delivery of verification messages belongs to the notification module.
- Two endpoints from AUTH.md are not in section 3.1 yet: `POST /auth/forgot-password`
  and `POST /auth/reset-password`.
- Rate limiting rules (Phase 9 or 12).
- OpenAPI/Swagger file: generated from code in Phase 6.
- Wishlist, coupons and reviews endpoints: later phases.
