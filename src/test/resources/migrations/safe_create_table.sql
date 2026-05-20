-- Fixture: safe_create_table.sql
-- Tests CREATE TABLE — should produce ZERO violations (additive operation)

CREATE TABLE products
(
    id          UUID         NOT NULL,
    name        VARCHAR(255) NOT NULL,
    price       NUMERIC(10, 2) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_products PRIMARY KEY (id)
);

CREATE INDEX idx_products_name ON products (name);
