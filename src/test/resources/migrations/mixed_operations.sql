-- Fixture: mixed_operations.sql
-- Tests a realistic migration with SAFE and DESTRUCTIVE operations mixed together.
-- Expected violations:
--   statement 1 → DROP TABLE (BREAKING)
--   statement 2 → TRUNCATE (WARNING)
--   statement 3 → ALTER DROP COLUMN (BREAKING)
-- Statements 0, 3, 4 are safe (CREATE TABLE, ALTER ADD COLUMN, CREATE INDEX)

CREATE TABLE categories
(
    id   UUID         NOT NULL,
    name VARCHAR(255) NOT NULL,
    CONSTRAINT pk_categories PRIMARY KEY (id)
);

DROP TABLE legacy_products;

TRUNCATE TABLE temp_import_data;

ALTER TABLE users DROP COLUMN legacy_field;

ALTER TABLE orders ADD COLUMN discount_amount NUMERIC(10, 2) DEFAULT 0.00;

CREATE INDEX idx_categories_name ON categories (name);
