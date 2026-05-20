-- V2: Create the risk_violations table
-- Each migration can have zero or more risk violations discovered during analysis

CREATE TABLE risk_violations
(
    id               UUID         NOT NULL,
    migration_id     UUID         NOT NULL,
    statement_index  INT          NOT NULL,
    original_sql     TEXT         NOT NULL,
    severity         VARCHAR(20)  NOT NULL,
    description      TEXT         NOT NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_risk_violations PRIMARY KEY (id),
    CONSTRAINT fk_risk_violations_migration
        FOREIGN KEY (migration_id)
        REFERENCES migrations (id)
        ON DELETE CASCADE,
    CONSTRAINT chk_risk_violations_severity CHECK (severity IN ('BREAKING', 'WARNING', 'INFO')),
    CONSTRAINT chk_risk_violations_stmt_index CHECK (statement_index >= 0)
);

CREATE INDEX idx_risk_violations_migration_id ON risk_violations (migration_id);
CREATE INDEX idx_risk_violations_severity ON risk_violations (severity);
CREATE INDEX idx_risk_violations_created_at ON risk_violations (created_at);
