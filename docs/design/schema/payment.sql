-- =====================================================================
-- CommerceLab: Payment schema (PostgreSQL)
-- Module: payment (simulated gateway: OTP, states, idempotency)
-- Status: DESIGN DRAFT (not executed). Becomes Flyway migrations in Phase 5.
-- Depends on: identity.sql (users), order.sql (orders)
-- No real card numbers are ever stored.
-- =====================================================================

-- ---------------------------------------------------------------------
-- payments: one payment attempt for an order.
-- The row is created as INITIATED BEFORE the gateway is called, so a crash
-- never loses the payment.
-- idempotency_key is UNIQUE: repeating a request cannot create a second
-- payment.
-- ---------------------------------------------------------------------
CREATE TABLE payments (
    payment_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id          BIGINT         NOT NULL REFERENCES orders (order_id),
    user_id           BIGINT         NOT NULL REFERENCES users (user_id),
    amount            NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    currency          CHAR(3)        NOT NULL DEFAULT 'INR',
    method            VARCHAR(20)    NOT NULL
        CHECK (method IN ('UPI', 'CARD', 'NETBANKING', 'WALLET')),
    status            VARCHAR(20)    NOT NULL DEFAULT 'INITIATED'
        CHECK (status IN ('INITIATED', 'OTP_PENDING', 'SUCCESS', 'FAILED')),
    idempotency_key   VARCHAR(100)   NOT NULL UNIQUE,
    gateway_reference VARCHAR(100),
    failure_reason    VARCHAR(500),
    initiated_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    completed_at      TIMESTAMPTZ,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX ix_payments_order ON payments (order_id);
CREATE INDEX ix_payments_user  ON payments (user_id);
-- Lets the reconciliation job find payments stuck in a non-final state
CREATE INDEX ix_payments_stuck ON payments (initiated_at)
    WHERE status IN ('INITIATED', 'OTP_PENDING');

-- ---------------------------------------------------------------------
-- payment_otps: OTPs for payments. Only the HASH is stored.
-- ---------------------------------------------------------------------
CREATE TABLE payment_otps (
    otp_id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id   BIGINT       NOT NULL REFERENCES payments (payment_id) ON DELETE CASCADE,
    otp_hash     VARCHAR(255) NOT NULL,
    expires_at   TIMESTAMPTZ  NOT NULL,
    attempts     INT          NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    max_attempts INT          NOT NULL DEFAULT 3 CHECK (max_attempts > 0),
    verified_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_payment_otps_attempts CHECK (attempts <= max_attempts)
);
CREATE INDEX ix_payment_otps_payment ON payment_otps (payment_id);

-- ---------------------------------------------------------------------
-- payment_callbacks: a record of every gateway callback received
-- ---------------------------------------------------------------------
CREATE TABLE payment_callbacks (
    callback_id     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id      BIGINT      NOT NULL REFERENCES payments (payment_id) ON DELETE CASCADE,
    payload         JSONB       NOT NULL,
    signature_valid BOOLEAN     NOT NULL,
    received_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX ix_payment_callbacks_payment ON payment_callbacks (payment_id);

-- ---------------------------------------------------------------------
-- payment_refunds: money returned to the customer
-- ---------------------------------------------------------------------
CREATE TABLE payment_refunds (
    refund_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_id   BIGINT         NOT NULL REFERENCES payments (payment_id),
    amount       NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    status       VARCHAR(15)    NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    reason       VARCHAR(500),
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ
);
CREATE INDEX ix_payment_refunds_payment ON payment_refunds (payment_id);
