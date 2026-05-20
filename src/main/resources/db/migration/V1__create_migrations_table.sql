-- V1: Create the migrations table for SchemaSync's own schema management
-- Flyway runs this migration on startup (dogfooding: SchemaSync manages its own schema)

CREATE TABLE migrations
(
    id          UUID         NOT NULL,
    version     VARCHAR(50)  NOT NULL,
    description TEXT         NOT NULL,
    script      TEXT         NOT NULL,
    checksum    VARCHAR(64)  NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    applied_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_migrations PRIMARY KEY (id),
    CONSTRAINT uq_migrations_version UNIQUE (version),
    CONSTRAINT chk_migrations_status CHECK (status IN ('PENDING', 'APPLIED', 'FAILED', 'ROLLED_BACK'))
);

CREATE INDEX idx_migrations_version ON migrations (version);
CREATE INDEX idx_migrations_status ON migrations (status);
CREATE INDEX idx_migrations_created_at ON migrations (created_at);
