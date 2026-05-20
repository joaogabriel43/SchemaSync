package com.schemasync.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for persisting {@link com.schemasync.domain.model.RiskViolation} value objects.
 * <p>
 * Each {@code RiskViolationEntity} is owned by a {@link MigrationEntity}.
 */
@Entity
@Table(name = "risk_violations")
public class RiskViolationEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "migration_id", nullable = false)
    private MigrationEntity migration;

    @Column(name = "statement_index", nullable = false)
    private int statementIndex;

    @Column(name = "original_sql", nullable = false, columnDefinition = "TEXT")
    private String originalSql;

    @Column(name = "severity", nullable = false, length = 20)
    private String severity;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RiskViolationEntity() {}

    public RiskViolationEntity(
            UUID id,
            MigrationEntity migration,
            int statementIndex,
            String originalSql,
            String severity,
            String description,
            Instant createdAt
    ) {
        this.id = id;
        this.migration = migration;
        this.statementIndex = statementIndex;
        this.originalSql = originalSql;
        this.severity = severity;
        this.description = description;
        this.createdAt = createdAt;
    }

    // ── Getters ───────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public MigrationEntity getMigration() { return migration; }
    public int getStatementIndex() { return statementIndex; }
    public String getOriginalSql() { return originalSql; }
    public String getSeverity() { return severity; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
