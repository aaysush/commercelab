-- =====================================================================
-- CommerceLab: Cart schema (PostgreSQL)
-- Module: cart
-- Status: DESIGN DRAFT (not executed). Becomes Flyway migrations in Phase 5.
-- Depends on: identity.sql (users), product.sql (product_variants)
-- Note: the cart stores NO prices. Current price is read from the variant.
-- =====================================================================

-- ---------------------------------------------------------------------
-- carts: one active cart per user
-- ---------------------------------------------------------------------
CREATE TABLE carts (
    cart_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    BIGINT      NOT NULL UNIQUE REFERENCES users (user_id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- cart_items: the variants in a cart.
-- The same variant cannot appear twice in one cart (quantity is increased
-- instead).
-- ---------------------------------------------------------------------
CREATE TABLE cart_items (
    cart_item_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cart_id      BIGINT      NOT NULL REFERENCES carts (cart_id) ON DELETE CASCADE,
    variant_id   BIGINT      NOT NULL REFERENCES product_variants (variant_id),
    quantity     INT         NOT NULL CHECK (quantity > 0),
    added_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_cart_items_cart_variant UNIQUE (cart_id, variant_id)
);
