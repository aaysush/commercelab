-- =====================================================================
-- CommerceLab: Order schema (PostgreSQL)
-- Module: order
-- Status: DESIGN DRAFT (not executed). Becomes Flyway migrations in Phase 5.
-- Depends on: identity.sql, product.sql, inventory.sql
-- Key idea: orders and order_items store COPIES (snapshots) of the address,
-- product name, SKU and prices at the moment of purchase.
-- =====================================================================

-- ---------------------------------------------------------------------
-- orders: one purchase by one customer
-- ---------------------------------------------------------------------
CREATE TABLE orders (
    order_id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_number            VARCHAR(30)    NOT NULL UNIQUE,
    user_id                 BIGINT         NOT NULL REFERENCES users (user_id),
    -- Two separate statuses: "has it been paid?" and "where is the parcel?"
    payment_status          VARCHAR(25)    NOT NULL DEFAULT 'UNPAID'
        CHECK (payment_status IN ('UNPAID', 'PAID', 'PARTIALLY_REFUNDED', 'REFUNDED')),
    fulfilment_status       VARCHAR(25)    NOT NULL DEFAULT 'UNFULFILLED'
        CHECK (fulfilment_status IN ('UNFULFILLED', 'PACKED', 'IN_TRANSIT', 'DELIVERED',
                                     'CANCELLED')),

    -- Money (all amounts in the order currency)
    subtotal_amount         NUMERIC(12, 2) NOT NULL CHECK (subtotal_amount >= 0),
    discount_amount         NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0),
    tax_amount              NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (tax_amount >= 0),
    shipping_amount         NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (shipping_amount >= 0),
    total_amount            NUMERIC(12, 2) NOT NULL CHECK (total_amount >= 0),
    currency                CHAR(3)        NOT NULL DEFAULT 'INR',

    -- Delivery address SNAPSHOT (copied from addresses at order time)
    delivery_recipient_name VARCHAR(150)   NOT NULL,
    delivery_phone          VARCHAR(20)    NOT NULL,
    delivery_line1          VARCHAR(200)   NOT NULL,
    delivery_line2          VARCHAR(200),
    delivery_city           VARCHAR(100)   NOT NULL,
    delivery_state          VARCHAR(100)   NOT NULL,
    delivery_pincode        CHAR(6)        NOT NULL,
    delivery_country        CHAR(2)        NOT NULL DEFAULT 'IN',
    delivery_latitude       NUMERIC(9, 6),
    delivery_longitude      NUMERIC(9, 6),

    -- Protection against double submission, and the payment deadline
    idempotency_key         VARCHAR(100)   NOT NULL,
    -- Hash of the checkout request body (addressId, paymentMethod). Same key with
    -- a different fingerprint is IDEMPOTENCY_KEY_REUSED_WITH_DIFFERENT_REQUEST.
    request_fingerprint     VARCHAR(64)    NOT NULL,
    placed_at               TIMESTAMPTZ    NOT NULL DEFAULT now(),
    expires_at              TIMESTAMPTZ,
    paid_at                 TIMESTAMPTZ,
    cancelled_at            TIMESTAMPTZ,
    cancel_reason           VARCHAR(500),
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT now(),

    CONSTRAINT ux_orders_user_idempotency UNIQUE (user_id, idempotency_key),
    -- The database double-checks the arithmetic
    CONSTRAINT ck_orders_total CHECK (
        total_amount = subtotal_amount - discount_amount + tax_amount + shipping_amount
    ),
    -- Nothing can be packed or shipped before it is paid
    CONSTRAINT ck_orders_paid_before_fulfilment CHECK (
        fulfilment_status NOT IN ('PACKED', 'IN_TRANSIT', 'DELIVERED')
        OR payment_status <> 'UNPAID'
    ),
    -- cancelled_at is set exactly when the order is cancelled
    CONSTRAINT ck_orders_cancelled_at CHECK (
        (fulfilment_status = 'CANCELLED') = (cancelled_at IS NOT NULL)
    )
);
CREATE INDEX ix_orders_user_placed ON orders (user_id, placed_at DESC);
CREATE INDEX ix_orders_state       ON orders (delivery_state);
-- Lets the deadline job find expired unpaid orders quickly
CREATE INDEX ix_orders_pending_expiry ON orders (expires_at)
    WHERE payment_status = 'UNPAID' AND fulfilment_status = 'UNFULFILLED';
-- Lets "my in-transit / delivered / cancelled orders" be found quickly
CREATE INDEX ix_orders_user_fulfilment ON orders (user_id, fulfilment_status);

-- ---------------------------------------------------------------------
-- order_items: the lines of an order, with price/name SNAPSHOTS.
-- fulfilment_location_id says which warehouse/store ships this line,
-- which is how one order splits into several shipments.
-- ---------------------------------------------------------------------
CREATE TABLE order_items (
    order_item_id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id               BIGINT         NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    variant_id             BIGINT         NOT NULL REFERENCES product_variants (variant_id),
    fulfilment_location_id BIGINT         NOT NULL REFERENCES locations (location_id),
    seller_business_id     BIGINT         REFERENCES business_accounts (business_id),

    -- Snapshots
    product_name           VARCHAR(200)   NOT NULL,
    sku_code               VARCHAR(50)    NOT NULL,
    attributes             JSONB          NOT NULL DEFAULT '{}'::jsonb,
    unit_price             NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    mrp                    NUMERIC(12, 2) NOT NULL CHECK (mrp >= 0),
    cost_price             NUMERIC(12, 2) CHECK (cost_price >= 0),
    gst_rate               NUMERIC(5, 2)  NOT NULL CHECK (gst_rate BETWEEN 0 AND 100),

    quantity               INT            NOT NULL CHECK (quantity > 0),
    line_total             NUMERIC(12, 2) NOT NULL CHECK (line_total >= 0),

    -- Partner items only
    commission_rate        NUMERIC(5, 2)  CHECK (commission_rate BETWEEN 0 AND 100),
    commission_amount      NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (commission_amount >= 0),
    seller_earning         NUMERIC(12, 2) CHECK (seller_earning >= 0),

    CONSTRAINT ck_order_items_line_total CHECK (line_total = unit_price * quantity)
);
CREATE INDEX ix_order_items_order    ON order_items (order_id);
CREATE INDEX ix_order_items_variant  ON order_items (variant_id);
CREATE INDEX ix_order_items_seller   ON order_items (seller_business_id);
CREATE INDEX ix_order_items_location ON order_items (fulfilment_location_id);

-- ---------------------------------------------------------------------
-- order_status_history: append-only log of every status change
-- ---------------------------------------------------------------------
CREATE TABLE order_status_history (
    history_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id           BIGINT      NOT NULL REFERENCES orders (order_id) ON DELETE CASCADE,
    -- Which of the two statuses changed
    status_type        VARCHAR(15) NOT NULL
        CHECK (status_type IN ('PAYMENT', 'FULFILMENT')),
    from_status        VARCHAR(25),
    to_status          VARCHAR(25) NOT NULL,
    changed_by_user_id BIGINT      REFERENCES users (user_id),
    note               VARCHAR(500),
    changed_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_order_history_order ON order_status_history (order_id);

-- ---------------------------------------------------------------------
-- return_requests: a customer asks to return or replace an item
-- ---------------------------------------------------------------------
CREATE TABLE return_requests (
    return_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT       NOT NULL REFERENCES order_items (order_item_id),
    user_id       BIGINT       NOT NULL REFERENCES users (user_id),
    request_type  VARCHAR(15)  NOT NULL
        CHECK (request_type IN ('RETURN', 'REPLACEMENT')),
    quantity      INT          NOT NULL CHECK (quantity > 0),
    reason        VARCHAR(500) NOT NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'REQUESTED'
        CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'PICKED_UP',
                          'REFUNDED', 'REPLACED', 'CLOSED')),
    requested_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    resolved_at   TIMESTAMPTZ
);
CREATE INDEX ix_returns_order_item ON return_requests (order_item_id);
CREATE INDEX ix_returns_user       ON return_requests (user_id);

-- ---------------------------------------------------------------------
-- Now that orders exists, connect inventory reservations to it.
-- (Run this after inventory.sql and the statements above.)
-- ---------------------------------------------------------------------
ALTER TABLE inventory_reservations
    ADD CONSTRAINT fk_reservations_order
    FOREIGN KEY (order_id) REFERENCES orders (order_id);
