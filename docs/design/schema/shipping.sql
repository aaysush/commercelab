-- =====================================================================
-- CommerceLab: Shipping schema (PostgreSQL)
-- Module: shipping
-- Status: DESIGN DRAFT (not executed). Becomes Flyway migrations in Phase 5.
-- Depends on: identity.sql (users, driver_details), inventory.sql (locations),
--             order.sql (orders, order_items)
-- Live location tables (latest position and history) are NOT here yet.
-- They are Release 3, and their data store is still undecided.
-- =====================================================================

-- ---------------------------------------------------------------------
-- vehicles: trucks and vans
-- ---------------------------------------------------------------------
CREATE TABLE vehicles (
    vehicle_id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    registration_number VARCHAR(20) NOT NULL UNIQUE,
    vehicle_type        VARCHAR(20) NOT NULL
        CHECK (vehicle_type IN ('BIKE', 'VAN', 'TRUCK')),
    capacity_kg         INT         CHECK (capacity_kg > 0),
    status              VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
        CHECK (status IN ('AVAILABLE', 'IN_USE', 'MAINTENANCE', 'RETIRED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- trips: one driver, one vehicle, one run carrying several shipments
-- ---------------------------------------------------------------------
CREATE TABLE trips (
    trip_id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    driver_user_id   BIGINT      NOT NULL REFERENCES driver_details (user_id),
    vehicle_id       BIGINT      NOT NULL REFERENCES vehicles (vehicle_id),
    status           VARCHAR(20) NOT NULL DEFAULT 'PLANNED'
        CHECK (status IN ('PLANNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    planned_start_at TIMESTAMPTZ,
    started_at       TIMESTAMPTZ,
    ended_at         TIMESTAMPTZ,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_trips_driver  ON trips (driver_user_id);
CREATE INDEX ix_trips_vehicle ON trips (vehicle_id);

-- ---------------------------------------------------------------------
-- shipments: one package from one location for one order.
-- trip_id is NULL until the shipment is assigned to a trip.
-- Only the HASH of the delivery OTP is stored.
-- ---------------------------------------------------------------------
CREATE TABLE shipments (
    shipment_id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id                BIGINT       NOT NULL REFERENCES orders (order_id),
    source_location_id      BIGINT       NOT NULL REFERENCES locations (location_id),
    trip_id                 BIGINT       REFERENCES trips (trip_id),
    tracking_number         VARCHAR(40)  NOT NULL UNIQUE,
    status                  VARCHAR(25)  NOT NULL DEFAULT 'CREATED'
        CHECK (status IN ('CREATED', 'PACKED', 'ASSIGNED', 'PICKED_UP', 'IN_TRANSIT',
                          'OUT_FOR_DELIVERY', 'DELIVERED', 'FAILED_DELIVERY',
                          'RETURNED_TO_SENDER', 'CANCELLED')),
    delivery_otp_hash       VARCHAR(255),
    delivery_otp_expires_at TIMESTAMPTZ,
    shipped_at              TIMESTAMPTZ,
    delivered_at            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_shipments_order  ON shipments (order_id);
CREATE INDEX ix_shipments_trip   ON shipments (trip_id);
CREATE INDEX ix_shipments_source ON shipments (source_location_id);

-- ---------------------------------------------------------------------
-- shipment_items: which order items are in a shipment, and each item's
-- delivery status (the driver's "truck load" with item status).
-- ---------------------------------------------------------------------
CREATE TABLE shipment_items (
    shipment_item_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    shipment_id      BIGINT      NOT NULL REFERENCES shipments (shipment_id) ON DELETE CASCADE,
    order_item_id    BIGINT      NOT NULL REFERENCES order_items (order_item_id),
    quantity         INT         NOT NULL CHECK (quantity > 0),
    item_status      VARCHAR(20) NOT NULL DEFAULT 'PENDING'
        CHECK (item_status IN ('PENDING', 'LOADED', 'DELIVERED', 'FAILED_DELIVERY', 'RETURNED')),
    CONSTRAINT ux_shipment_items UNIQUE (shipment_id, order_item_id)
);
CREATE INDEX ix_shipment_items_order_item ON shipment_items (order_item_id);

-- ---------------------------------------------------------------------
-- shipment_status_history: append-only log of every status change
-- ---------------------------------------------------------------------
CREATE TABLE shipment_status_history (
    history_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    shipment_id        BIGINT      NOT NULL REFERENCES shipments (shipment_id) ON DELETE CASCADE,
    from_status        VARCHAR(25),
    to_status          VARCHAR(25) NOT NULL,
    changed_by_user_id BIGINT      REFERENCES users (user_id),
    changed_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_shipment_history_shipment ON shipment_status_history (shipment_id);
