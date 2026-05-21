CREATE TABLE migration_analysis_records (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id) ON DELETE CASCADE,
    version VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    script TEXT NOT NULL,
    overall_severity VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE risk_violation_records (
    id UUID PRIMARY KEY,
    migration_analysis_record_id UUID NOT NULL REFERENCES migration_analysis_records(id) ON DELETE CASCADE,
    statement_index INT NOT NULL,
    original_sql TEXT NOT NULL,
    severity VARCHAR(20) NOT NULL,
    description TEXT NOT NULL,
    estimated_lock_time_ms BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
