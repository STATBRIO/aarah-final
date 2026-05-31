-- Reference migration for checkout/payment refactor (additive only).
-- Production may use JPA ddl-auto=update; apply manually on managed DBs.

-- Orders: idempotency + session link (nullable for legacy rows)
ALTER TABLE orders ADD COLUMN IF NOT EXISTS cart_fingerprint VARCHAR(64);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(64);
ALTER TABLE orders ADD COLUMN IF NOT EXISTS checkout_session_id VARCHAR(36);

CREATE INDEX IF NOT EXISTS idx_orders_user_idempotency
    ON orders (user_id, idempotency_key, created_at);

CREATE INDEX IF NOT EXISTS idx_orders_user_fingerprint_pending
    ON orders (user_id, cart_fingerprint, status, payment_status, created_at);

-- Checkout sessions
CREATE TABLE IF NOT EXISTS checkout_sessions (
    id BIGSERIAL PRIMARY KEY,
    session_id VARCHAR(36) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    address_id BIGINT NOT NULL,
    cart_fingerprint VARCHAR(64),
    idempotency_key VARCHAR(64),
    applied_discount_id BIGINT,
    merchandise_total NUMERIC(12,2) NOT NULL,
    shipping_amount NUMERIC(12,2) NOT NULL,
    total_amount NUMERIC(12,2) NOT NULL,
    shipping_first_name VARCHAR(255) NOT NULL,
    shipping_last_name VARCHAR(255) NOT NULL,
    shipping_phone VARCHAR(32) NOT NULL,
    shipping_address_line1 VARCHAR(512) NOT NULL,
    shipping_address_line2 VARCHAR(512),
    shipping_city VARCHAR(128) NOT NULL,
    shipping_state VARCHAR(128) NOT NULL,
    shipping_postal_code VARCHAR(32) NOT NULL,
    shipping_country VARCHAR(64) NOT NULL,
    order_id BIGINT,
    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_checkout_session_user ON checkout_sessions (user_id);
CREATE INDEX IF NOT EXISTS idx_checkout_session_status ON checkout_sessions (status);

CREATE TABLE IF NOT EXISTS checkout_session_items (
    id BIGSERIAL PRIMARY KEY,
    checkout_session_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_size_id BIGINT NOT NULL,
    product_name VARCHAR(512) NOT NULL,
    size VARCHAR(64),
    color VARCHAR(64),
    quantity INT NOT NULL,
    unit_price NUMERIC(12,2) NOT NULL,
    line_subtotal NUMERIC(12,2) NOT NULL
);

-- Payment transactions: optional order, checkout session link
ALTER TABLE payment_transactions ALTER COLUMN order_id DROP NOT NULL;
ALTER TABLE payment_transactions ADD COLUMN IF NOT EXISTS checkout_session_id VARCHAR(36);

-- Webhook idempotency
CREATE TABLE IF NOT EXISTS payment_webhook_events (
    id BIGSERIAL PRIMARY KEY,
    gateway VARCHAR(32) NOT NULL,
    event_id VARCHAR(128) NOT NULL,
    merchant_txn_id VARCHAR(64),
    payment_status VARCHAR(32),
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    raw_payload TEXT,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT uq_webhook_gateway_event UNIQUE (gateway, event_id)
);
