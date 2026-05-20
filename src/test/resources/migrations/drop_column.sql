-- Fixture: drop_column.sql
-- Tests DROP COLUMN detection → expects BREAKING violation

ALTER TABLE users DROP COLUMN email;
