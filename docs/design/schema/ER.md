# CommerceLab — Entity-Relationship Diagrams

Status: DESIGN DRAFT v1. Matches `DATABASE.md` and the `.sql` files.
Diagrams use Mermaid. Open this file in a Markdown preview that renders Mermaid.

## How to read the symbols

| Symbol | Meaning |
|---|---|
| `\|\|` | exactly one |
| `o\|` | zero or one |
| `o{` | zero or many |
| `\|{` | one or many |

`users ||--o{ orders` means: one user has zero or many orders, and each order
belongs to exactly one user.

## 1. Overview (all tables, relationships only)

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : grants
  users ||--|| user_details : describes
  users ||--o{ addresses : saves
  users ||--o| employee_details : "if staff"
  employee_details ||--o| driver_details : "if driver"
  users ||--o{ business_members : "works for"
  business_accounts ||--o{ business_members : employs
  users ||--o{ refresh_tokens : holds
  users ||--o{ verification_tokens : receives

  categories ||--o{ categories : "parent of"
  categories ||--o{ products : contains
  brands |o--o{ products : labels
  business_accounts |o--o{ products : sells
  products ||--o{ product_variants : "comes in"
  products ||--o{ product_images : shows
  product_variants |o--o{ product_images : "pictured by"

  business_accounts |o--o{ locations : owns
  product_variants ||--o{ inventory : "stocked as"
  locations ||--o{ inventory : holds
  inventory ||--o{ inventory_reservations : "held by"
  inventory ||--o{ stock_movements : "logged in"

  users ||--o| carts : owns
  carts ||--o{ cart_items : contains
  product_variants ||--o{ cart_items : "added as"

  users ||--o{ orders : places
  orders ||--o{ order_items : contains
  product_variants ||--o{ order_items : "bought as"
  locations ||--o{ order_items : "ships from"
  business_accounts |o--o{ order_items : "earns from"
  orders ||--o{ order_status_history : "logged in"
  orders ||--o{ inventory_reservations : reserves
  order_items ||--o{ return_requests : "returned via"
  users ||--o{ return_requests : requests

  orders ||--o{ payments : "paid by"
  users ||--o{ payments : makes
  payments ||--o{ payment_otps : verifies
  payments ||--o{ payment_callbacks : receives
  payments ||--o{ payment_refunds : refunds

  orders ||--o{ shipments : "split into"
  locations ||--o{ shipments : "sends"
  trips |o--o{ shipments : carries
  shipments ||--o{ shipment_items : contains
  order_items ||--o{ shipment_items : "shipped as"
  shipments ||--o{ shipment_status_history : "logged in"
  driver_details ||--o{ trips : drives
  vehicles ||--o{ trips : "used in"
```

## 2. Identity and accounts

```mermaid
erDiagram
  users ||--o{ user_roles : has
  roles ||--o{ user_roles : grants
  users ||--|| user_details : describes
  users ||--o{ addresses : saves
  users ||--o| employee_details : "if staff"
  employee_details ||--o| driver_details : "if driver"
  users ||--o{ business_members : "works for"
  business_accounts ||--o{ business_members : employs
  users ||--o{ refresh_tokens : holds
  users ||--o{ verification_tokens : receives

  users {
    bigint user_id PK
    uuid public_id UK
    varchar email UK
    varchar phone UK
    varchar password_hash
    varchar status
    boolean must_change_password
  }
  roles {
    smallint role_id PK
    varchar name UK
  }
  user_roles {
    bigint user_id PK, FK
    smallint role_id PK, FK
    bigint assigned_by_user_id FK
  }
  user_details {
    bigint user_id PK, FK
    varchar full_name
    varchar gender
    date date_of_birth
  }
  addresses {
    bigint address_id PK
    bigint user_id FK
    varchar state
    char pincode
    boolean is_default
  }
  employee_details {
    bigint user_id PK, FK
    varchar employee_code UK
    varchar department
    bigint reports_to_user_id FK
  }
  driver_details {
    bigint user_id PK, FK
    varchar license_number UK
    varchar availability
  }
  business_accounts {
    bigint business_id PK
    varchar business_type
    varchar gstin UK
    varchar approval_status
    numeric commission_rate
  }
  business_members {
    bigint business_id PK, FK
    bigint user_id PK, FK
    varchar member_role
  }
  refresh_tokens {
    bigint refresh_token_id PK
    bigint user_id FK
    varchar token_hash UK
    uuid family_id
  }
  verification_tokens {
    bigint verification_token_id PK
    bigint user_id FK
    varchar purpose
    varchar token_hash UK
  }
```

## 3. Catalogue and inventory

```mermaid
erDiagram
  categories ||--o{ categories : "parent of"
  categories ||--o{ products : contains
  brands |o--o{ products : labels
  business_accounts |o--o{ products : sells
  products ||--o{ product_variants : "comes in"
  products ||--o{ product_images : shows
  product_variants |o--o{ product_images : "pictured by"
  business_accounts |o--o{ locations : owns
  product_variants ||--o{ inventory : "stocked as"
  locations ||--o{ inventory : holds
  inventory ||--o{ inventory_reservations : "held by"
  inventory ||--o{ stock_movements : "logged in"
  orders ||--o{ inventory_reservations : reserves

  categories {
    bigint category_id PK
    bigint parent_category_id FK
    varchar name
    varchar slug UK
  }
  brands {
    bigint brand_id PK
    varchar name UK
  }
  products {
    bigint product_id PK
    bigint category_id FK
    bigint brand_id FK
    bigint seller_business_id FK
    varchar owner_type
    varchar status
  }
  product_variants {
    bigint variant_id PK
    bigint product_id FK
    varchar sku_code UK
    jsonb attributes
    numeric mrp
    numeric selling_price
    numeric cost_price
  }
  product_images {
    bigint image_id PK
    bigint product_id FK
    bigint variant_id FK
    varchar image_url
  }
  locations {
    bigint location_id PK
    bigint business_id FK
    varchar location_type
    varchar state
  }
  inventory {
    bigint variant_id PK, FK
    bigint location_id PK, FK
    int quantity_on_hand
    int quantity_reserved
    int quantity_available
    bigint version
  }
  inventory_reservations {
    bigint reservation_id PK
    bigint order_id FK
    bigint variant_id FK
    bigint location_id FK
    varchar status
    timestamptz expires_at
  }
  stock_movements {
    bigint movement_id PK
    bigint variant_id FK
    bigint location_id FK
    int quantity_change
    varchar reason
  }
  business_accounts {
    bigint business_id PK
  }
  orders {
    bigint order_id PK
  }
```

## 4. Cart, orders, payments and shipping

```mermaid
erDiagram
  users ||--o| carts : owns
  carts ||--o{ cart_items : contains
  product_variants ||--o{ cart_items : "added as"
  users ||--o{ orders : places
  orders ||--o{ order_items : contains
  product_variants ||--o{ order_items : "bought as"
  locations ||--o{ order_items : "ships from"
  orders ||--o{ order_status_history : "logged in"
  order_items ||--o{ return_requests : "returned via"
  orders ||--o{ payments : "paid by"
  payments ||--o{ payment_otps : verifies
  payments ||--o{ payment_callbacks : receives
  payments ||--o{ payment_refunds : refunds
  orders ||--o{ shipments : "split into"
  locations ||--o{ shipments : sends
  trips |o--o{ shipments : carries
  shipments ||--o{ shipment_items : contains
  order_items ||--o{ shipment_items : "shipped as"
  shipments ||--o{ shipment_status_history : "logged in"
  driver_details ||--o{ trips : drives
  vehicles ||--o{ trips : "used in"

  carts {
    bigint cart_id PK
    bigint user_id FK
  }
  cart_items {
    bigint cart_item_id PK
    bigint cart_id FK
    bigint variant_id FK
    int quantity
  }
  orders {
    bigint order_id PK
    varchar order_number UK
    bigint user_id FK
    varchar payment_status
    varchar fulfilment_status
    numeric total_amount
    varchar delivery_state
    varchar idempotency_key
    timestamptz expires_at
  }
  order_items {
    bigint order_item_id PK
    bigint order_id FK
    bigint variant_id FK
    bigint fulfilment_location_id FK
    bigint seller_business_id FK
    numeric unit_price
    int quantity
    numeric commission_amount
  }
  order_status_history {
    bigint history_id PK
    bigint order_id FK
    varchar from_status
    varchar to_status
  }
  return_requests {
    bigint return_id PK
    bigint order_item_id FK
    bigint user_id FK
    varchar request_type
    varchar status
  }
  payments {
    bigint payment_id PK
    bigint order_id FK
    bigint user_id FK
    numeric amount
    varchar status
    varchar idempotency_key UK
  }
  payment_otps {
    bigint otp_id PK
    bigint payment_id FK
    varchar otp_hash
    int attempts
  }
  payment_callbacks {
    bigint callback_id PK
    bigint payment_id FK
    boolean signature_valid
  }
  payment_refunds {
    bigint refund_id PK
    bigint payment_id FK
    numeric amount
  }
  shipments {
    bigint shipment_id PK
    bigint order_id FK
    bigint source_location_id FK
    bigint trip_id FK
    varchar tracking_number UK
    varchar status
  }
  shipment_items {
    bigint shipment_item_id PK
    bigint shipment_id FK
    bigint order_item_id FK
    varchar item_status
  }
  shipment_status_history {
    bigint history_id PK
    bigint shipment_id FK
    varchar to_status
  }
  trips {
    bigint trip_id PK
    bigint driver_user_id FK
    bigint vehicle_id FK
    varchar status
  }
  vehicles {
    bigint vehicle_id PK
    varchar registration_number UK
  }
  users {
    bigint user_id PK
  }
  product_variants {
    bigint variant_id PK
  }
  locations {
    bigint location_id PK
  }
  driver_details {
    bigint user_id PK
  }
```

## 5. Gaps noticed while drawing

1. **Returns have no shipment.** `return_requests` links to an order item, but a
   returned item needs a pickup and a trip back. A return shipment (or a
   `direction` column on `shipments`) must be designed in Release 2.
2. **No link from `payment_refunds` to `return_requests`.** A refund caused by a
   return cannot say which return it belongs to. Add `return_id` (nullable)
   when returns are built.
3. **No coupon or discount tables.** `orders.discount_amount` exists, but
   nothing records which coupon produced it. Comes with the coupons feature.
4. **Reporting views** are not drawn because they are not tables (see HLD).
