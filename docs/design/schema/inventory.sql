-- =====================================================================
-- CommerceLab: Inventory schema (PostgreSQL)
-- Module: inventory
-- Status: DESIGN DRAFT. Will become Flyway migrations in Phase 5.
-- Depends on: identity.sql (users, business_accounts), product.sql (variants)
-- =====================================================================

-- ---------------------------------------------------------------------
-- locations: a physical place that holds stock
--   WAREHOUSE     -> CommerceLab's own warehouse (business_id must be NULL)
--   PARTNER_STORE -> a partner's store (business_id must be set)
-- ---------------------------------------------------------------------
CREATE TABLE locations (
    location_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    location_type VARCHAR(20)  NOT NULL
        CHECK (location_type IN ('WAREHOUSE', 'PARTNER_STORE')),
    business_id   BIGINT       REFERENCES business_accounts (business_id),
    name          VARCHAR(150) NOT NULL,
    line1         VARCHAR(200) NOT NULL,
    line2         VARCHAR(200),
    city          VARCHAR(100) NOT NULL,
    state         VARCHAR(100) NOT NULL,
    pincode       CHAR(6)      NOT NULL,
    country       CHAR(2)      NOT NULL DEFAULT 'IN',
    latitude      NUMERIC(9, 6),
    longitude     NUMERIC(9, 6),
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_locations_owner CHECK (
        (location_type = 'WAREHOUSE'     AND business_id IS NULL)
        OR (location_type = 'PARTNER_STORE' AND business_id IS NOT NULL)
    )
);
CREATE INDEX ix_locations_state ON locations (state);

-- ---------------------------------------------------------------------
-- inventory: how much of one variant sits at one location.
-- One row per (variant, location) pair.
-- quantity_available is calculated by the database: on_hand - reserved.
-- The CHECKs are the last line of defence against overselling.
-- "version" is for optimistic locking (Phase 7).
-- ---------------------------------------------------------------------
CREATE TABLE inventory (
    variant_id         BIGINT      NOT NULL REFERENCES product_variants (variant_id),
    location_id        BIGINT      NOT NULL REFERENCES locations (location_id),
    quantity_on_hand   INT         NOT NULL DEFAULT 0,
    quantity_reserved  INT         NOT NULL DEFAULT 0,
    quantity_available INT GENERATED ALWAYS AS (quantity_on_hand - quantity_reserved) STORED,
    reorder_level      INT         NOT NULL DEFAULT 0,
    version            BIGINT      NOT NULL DEFAULT 0,
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (variant_id, location_id),
    CONSTRAINT ck_inventory_on_hand  CHECK (quantity_on_hand  >= 0),
    CONSTRAINT ck_inventory_reserved CHECK (quantity_reserved >= 0),
    CONSTRAINT ck_inventory_not_over CHECK (quantity_reserved <= quantity_on_hand)
);
CREATE INDEX ix_inventory_location ON inventory (location_id);

-- ---------------------------------------------------------------------
-- inventory_reservations: stock held for a checkout while payment happens.
-- order_id points at the order module (orders table is designed later,
-- so no foreign key is declared yet).
-- ---------------------------------------------------------------------
CREATE TABLE inventory_reservations (
    reservation_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id       BIGINT      NOT NULL,
    variant_id     BIGINT      NOT NULL,
    location_id    BIGINT      NOT NULL,
    quantity       INT         NOT NULL CHECK (quantity > 0),
    status         VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'CONFIRMED', 'RELEASED', 'EXPIRED')),
    expires_at     TIMESTAMPTZ NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (variant_id, location_id)
        REFERENCES inventory (variant_id, location_id)
);
CREATE INDEX ix_reservations_order ON inventory_reservations (order_id);
-- Lets the cleanup job find expired holds quickly
CREATE INDEX ix_reservations_expiry ON inventory_reservations (expires_at)
    WHERE status = 'ACTIVE';

-- ---------------------------------------------------------------------
-- stock_movements: an append-only ledger. Every change to stock adds a row.
-- We never just overwrite a number without recording why.
-- quantity_change is positive (stock in) or negative (stock out).
-- ---------------------------------------------------------------------
CREATE TABLE stock_movements (
    movement_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    variant_id          BIGINT      NOT NULL,
    location_id         BIGINT      NOT NULL,
    quantity_change     INT         NOT NULL CHECK (quantity_change <> 0),
    reason              VARCHAR(30) NOT NULL
        CHECK (reason IN ('STOCK_RECEIVED', 'SALE', 'RETURN', 'ADJUSTMENT', 'DAMAGED', 'TRANSFER')),
    reference_type      VARCHAR(30),
    reference_id        BIGINT,
    created_by_user_id  BIGINT      REFERENCES users (user_id),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    FOREIGN KEY (variant_id, location_id)
        REFERENCES inventory (variant_id, location_id)
);
CREATE INDEX ix_movements_variant_location ON stock_movements (variant_id, location_id);
