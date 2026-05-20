-- Fixture: safe_add_column.sql
-- Tests ADD COLUMN — should produce ZERO violations (safe operation)

ALTER TABLE users ADD COLUMN phone VARCHAR(20);
