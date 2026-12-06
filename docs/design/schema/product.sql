-- =====================================================================
-- CommerceLab: Product catalogue schema (PostgreSQL)
-- Module: product
-- Status: DESIGN DRAFT. Will become Flyway migrations in Phase 5.
-- Naming rule: primary keys are <table>_id; foreign keys keep that name.
-- Depends on: identity.sql (users, business_accounts)
-- =====================================================================

-- ---------------------------------------------------------------------
-- categories: a tree (Electronics > Mobiles > Smartphones)
-- parent_category_id is NULL for top-level categories.
-- ---------------------------------------------------------------------
CREATE TABLE categories (
    category_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    parent_category_id BIGINT       REFERENCES categories (category_id),
    name               VARCHAR(100) NOT NULL,
    slug               VARCHAR(120) NOT NULL UNIQUE,
    description        VARCHAR(500),
    display_order      INT          NOT NULL DEFAULT 0,
    is_active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_categories_parent ON categories (parent_category_id);

-- ---------------------------------------------------------------------
-- brands: Nike, Samsung, CommerceLab Basics...
-- ---------------------------------------------------------------------
CREATE TABLE brands (
    brand_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    slug       VARCHAR(120) NOT NULL UNIQUE,
    logo_url   VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- products: the shared "listing" a customer thinks of (e.g. "Cotton T-shirt")
-- Price and stock do NOT live here; they live on variants.
-- owner_type says who sells it:
--   COMMERCELAB -> our own product, seller_business_id must be NULL
--   PARTNER     -> a partner's product, seller_business_id must be set
-- ---------------------------------------------------------------------
CREATE TABLE products (
    product_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name               VARCHAR(200) NOT NULL,
    slug               VARCHAR(220) NOT NULL UNIQUE,
    description        TEXT,
    brand_id           BIGINT       REFERENCES brands (brand_id),
    category_id        BIGINT       NOT NULL REFERENCES categories (category_id),
    owner_type         VARCHAR(20)  NOT NULL
        CHECK (owner_type IN ('COMMERCELAB', 'PARTNER')),
    seller_business_id BIGINT       REFERENCES business_accounts (business_id),
    status             VARCHAR(20)  NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE', 'ARCHIVED')),
    created_by_user_id BIGINT       NOT NULL REFERENCES users (user_id),
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_products_owner CHECK (
        (owner_type = 'COMMERCELAB' AND seller_business_id IS NULL)
        OR (owner_type = 'PARTNER'  AND seller_business_id IS NOT NULL)
    )
);
CREATE INDEX ix_products_category ON products (category_id);
CREATE INDEX ix_products_brand    ON products (brand_id);
CREATE INDEX ix_products_seller   ON products (seller_business_id);

-- ---------------------------------------------------------------------
-- product_variants: one exact buyable item (a SKU).
-- Price and stock belong here. "attributes" holds size/colour/etc as JSON,
-- e.g. {"size": "M", "color": "Blue"}.
-- mrp          = printed maximum retail price
-- selling_price = what the customer pays (must not exceed mrp)
-- cost_price    = what it costs us (needed for profit reports); may be NULL
-- ---------------------------------------------------------------------
CREATE TABLE product_variants (
    variant_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id    BIGINT         NOT NULL REFERENCES products (product_id) ON DELETE CASCADE,
    sku_code      VARCHAR(50)    NOT NULL UNIQUE,
    attributes    JSONB          NOT NULL DEFAULT '{}'::jsonb,
    mrp           NUMERIC(12, 2) NOT NULL CHECK (mrp >= 0),
    selling_price NUMERIC(12, 2) NOT NULL CHECK (selling_price >= 0),
    cost_price    NUMERIC(12, 2) CHECK (cost_price >= 0),
    currency      CHAR(3)        NOT NULL DEFAULT 'INR',
    gst_rate      NUMERIC(5, 2)  NOT NULL DEFAULT 18.00
        CHECK (gst_rate BETWEEN 0 AND 100),
    weight_grams  INT            CHECK (weight_grams > 0),
    status        VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'DISCONTINUED')),
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT ck_variants_price CHECK (selling_price <= mrp)
);
CREATE INDEX ix_variants_product    ON product_variants (product_id);
-- Lets us filter quickly by size/colour inside the JSON
CREATE INDEX ix_variants_attributes ON product_variants USING GIN (attributes);

-- ---------------------------------------------------------------------
-- product_images: pictures of a product, optionally of one variant
-- ---------------------------------------------------------------------
CREATE TABLE product_images (
    image_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id  BIGINT       NOT NULL REFERENCES products (product_id) ON DELETE CASCADE,
    variant_id  BIGINT       REFERENCES product_variants (variant_id) ON DELETE CASCADE,
    image_url   VARCHAR(500) NOT NULL,
    alt_text    VARCHAR(200),
    sort_order  INT          NOT NULL DEFAULT 0,
    is_primary  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_images_product ON product_images (product_id);
