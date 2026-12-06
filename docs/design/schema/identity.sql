-- =====================================================================
-- CommerceLab: Identity and accounts schema (PostgreSQL)
-- Module: user
-- Status: DESIGN DRAFT. Will become a Flyway migration in Phase 5.
-- Naming rule: every primary key is named <table>_id (user_id, role_id...)
-- and a foreign key keeps the same name as the column it points to.
-- =====================================================================

-- ---------------------------------------------------------------------
-- users: one row per human who can log in (customer, partner, staff...)
-- Holds ONLY login/account data.
-- ---------------------------------------------------------------------
CREATE TABLE users (
    user_id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id           UUID         NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    email               VARCHAR(255) NOT NULL,
    phone               VARCHAR(20)  UNIQUE,
    password_hash       VARCHAR(255) NOT NULL,
    status              VARCHAR(30)  NOT NULL DEFAULT 'PENDING_VERIFICATION'
        CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'SUSPENDED', 'DEACTIVATED')),
    email_verified_at   TIMESTAMPTZ,
    phone_verified_at   TIMESTAMPTZ,
    must_change_password BOOLEAN     NOT NULL DEFAULT FALSE,
    failed_login_count  INT          NOT NULL DEFAULT 0,
    locked_until        TIMESTAMPTZ,
    last_login_at       TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);
-- Email must be unique ignoring upper/lower case (Priya@x.com = priya@x.com)
CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

-- ---------------------------------------------------------------------
-- roles: the fixed list of roles
-- ---------------------------------------------------------------------
CREATE TABLE roles (
    role_id     SMALLINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(255)
);

INSERT INTO roles (name, description) VALUES
    ('CUSTOMER',        'Buys products'),
    ('STORE_BUYER',     'Wholesale buyer'),
    ('PARTNER_SELLER',  'Sells own products on CommerceLab'),
    ('WAREHOUSE_STAFF', 'Manages warehouse stock and packing'),
    ('DRIVER',          'Delivers shipments'),
    ('SUPPORT_AGENT',   'Helps customers'),
    ('ANALYST',         'Runs read-only reports'),
    ('ADMIN',           'Manages users and system settings');

-- ---------------------------------------------------------------------
-- user_roles: join table (many-to-many). One row = "this user has this role"
-- ---------------------------------------------------------------------
CREATE TABLE user_roles (
    user_id             BIGINT      NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    role_id             SMALLINT    NOT NULL REFERENCES roles (role_id),
    assigned_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    assigned_by_user_id BIGINT      REFERENCES users (user_id),
    PRIMARY KEY (user_id, role_id)
);

-- ---------------------------------------------------------------------
-- user_details: personal details, 1 row per user (same user_id as users)
-- ---------------------------------------------------------------------
CREATE TABLE user_details (
    user_id            BIGINT PRIMARY KEY REFERENCES users (user_id) ON DELETE CASCADE,
    full_name          VARCHAR(150) NOT NULL,
    gender             VARCHAR(20)
        CHECK (gender IN ('MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY')),
    date_of_birth      DATE,
    profile_image_url  VARCHAR(500),
    preferred_language VARCHAR(10) NOT NULL DEFAULT 'en',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- addresses: one user, many saved addresses
-- (Orders will store their OWN copy of the address at order time.)
-- ---------------------------------------------------------------------
CREATE TABLE addresses (
    address_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id         BIGINT       NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    label           VARCHAR(30)  NOT NULL DEFAULT 'HOME',
    recipient_name  VARCHAR(150) NOT NULL,
    recipient_phone VARCHAR(20)  NOT NULL,
    line1           VARCHAR(200) NOT NULL,
    line2           VARCHAR(200),
    landmark        VARCHAR(200),
    city            VARCHAR(100) NOT NULL,
    state           VARCHAR(100) NOT NULL,
    pincode         CHAR(6)      NOT NULL,
    country         CHAR(2)      NOT NULL DEFAULT 'IN',
    latitude        NUMERIC(9, 6),
    longitude       NUMERIC(9, 6),
    is_default      BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted_at      TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_addresses_user ON addresses (user_id);
-- At most ONE default address per user
CREATE UNIQUE INDEX ux_addresses_one_default
    ON addresses (user_id) WHERE is_default AND deleted_at IS NULL;

-- ---------------------------------------------------------------------
-- employee_details: only for CommerceLab staff
-- ---------------------------------------------------------------------
CREATE TABLE employee_details (
    user_id             BIGINT PRIMARY KEY REFERENCES users (user_id) ON DELETE CASCADE,
    employee_code       VARCHAR(30)  NOT NULL UNIQUE,
    department          VARCHAR(50)  NOT NULL,
    designation         VARCHAR(100),
    joined_on           DATE         NOT NULL,
    reports_to_user_id  BIGINT       REFERENCES users (user_id),
    employment_status   VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
        CHECK (employment_status IN ('ACTIVE', 'ON_LEAVE', 'LEFT')),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- driver_details: only for drivers. A driver MUST also be an employee,
-- so this table points at employee_details, not users.
-- ---------------------------------------------------------------------
CREATE TABLE driver_details (
    user_id         BIGINT PRIMARY KEY REFERENCES employee_details (user_id) ON DELETE CASCADE,
    license_number  VARCHAR(30) NOT NULL UNIQUE,
    license_class   VARCHAR(20),
    license_expiry  DATE        NOT NULL,
    availability    VARCHAR(20) NOT NULL DEFAULT 'OFF_DUTY'
        CHECK (availability IN ('AVAILABLE', 'ON_TRIP', 'OFF_DUTY')),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------------
-- business_accounts: a shop/company (wholesale buyer or partner seller)
-- ---------------------------------------------------------------------
CREATE TABLE business_accounts (
    business_id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    business_name       VARCHAR(200) NOT NULL,
    legal_name          VARCHAR(200),
    business_type       VARCHAR(30)  NOT NULL
        CHECK (business_type IN ('WHOLESALE_BUYER', 'PARTNER_SELLER')),
    gstin               VARCHAR(15)  UNIQUE,
    pan                 VARCHAR(10),
    contact_email       VARCHAR(255),
    contact_phone       VARCHAR(20),
    approval_status     VARCHAR(20)  NOT NULL DEFAULT 'PENDING'
        CHECK (approval_status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED')),
    approved_by_user_id BIGINT       REFERENCES users (user_id),
    approved_at         TIMESTAMPTZ,
    rejection_reason    VARCHAR(500),
    commission_rate     NUMERIC(5, 2),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- Only partner sellers have a commission rate
    CONSTRAINT ck_commission_only_sellers
        CHECK (business_type = 'PARTNER_SELLER' OR commission_rate IS NULL),
    CONSTRAINT ck_commission_range
        CHECK (commission_rate IS NULL OR commission_rate BETWEEN 0 AND 100)
);

-- ---------------------------------------------------------------------
-- business_members: which people work for which business
-- ---------------------------------------------------------------------
CREATE TABLE business_members (
    business_id BIGINT      NOT NULL REFERENCES business_accounts (business_id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    member_role VARCHAR(20) NOT NULL DEFAULT 'STAFF'
        CHECK (member_role IN ('OWNER', 'MANAGER', 'STAFF')),
    joined_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (business_id, user_id)
);
CREATE INDEX ix_business_members_user ON business_members (user_id);

-- ---------------------------------------------------------------------
-- refresh_tokens: long-lived login tokens. Only the HASH is stored.
-- family_id groups all tokens issued from one login. If an already-used
-- token appears again (theft), the whole family is revoked.
-- ---------------------------------------------------------------------
CREATE TABLE refresh_tokens (
    refresh_token_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id          BIGINT       NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    token_hash       VARCHAR(255) NOT NULL UNIQUE,
    family_id        UUID         NOT NULL,
    expires_at       TIMESTAMPTZ  NOT NULL,
    used_at          TIMESTAMPTZ,
    revoked_at       TIMESTAMPTZ,
    ip_address       VARCHAR(45),
    user_agent       VARCHAR(300),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_refresh_tokens_user   ON refresh_tokens (user_id);
CREATE INDEX ix_refresh_tokens_family ON refresh_tokens (family_id);

-- ---------------------------------------------------------------------
-- verification_tokens: one-time tokens for email verification and
-- password reset. Only the HASH is stored. Each token is used once.
-- ---------------------------------------------------------------------
CREATE TABLE verification_tokens (
    verification_token_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id               BIGINT       NOT NULL REFERENCES users (user_id) ON DELETE CASCADE,
    purpose               VARCHAR(30)  NOT NULL
        CHECK (purpose IN ('EMAIL_VERIFICATION', 'PASSWORD_RESET')),
    token_hash            VARCHAR(255) NOT NULL UNIQUE,
    expires_at            TIMESTAMPTZ  NOT NULL,
    used_at               TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX ix_verification_tokens_user ON verification_tokens (user_id, purpose);
