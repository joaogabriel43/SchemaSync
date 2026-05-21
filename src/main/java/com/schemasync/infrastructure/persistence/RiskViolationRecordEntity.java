package com.schemasync.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "risk_violation_records")
public class RiskViolationRecordEntity {
    @Id
    private UUID id;
    private int statementIndex;
    private String originalSql;
    private String severity;
    private String description;
    private long estimatedLockTimeMs;
    private Instant createdAt;

    protected RiskViolationRecordEntity() {}

    public RiskViolationRecordEntity(UUID id, int statementIndex, String originalSql, String severity, String description, long estimatedLockTimeMs, Instant createdAt) {
        this.id = id;
        this.statementIndex = statementIndex;
        this.originalSql = originalSql;
        this.severity = severity;
        this.description = description;
        this.estimatedLockTimeMs = estimatedLockTimeMs;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public int getStatementIndex() { return statementIndex; }
    public void setStatementIndex(int statementIndex) { this.statementIndex = statementIndex; }
    public String getOriginalSql() { return originalSql; }
    public void setOriginalSql(String originalSql) { this.originalSql = originalSql; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public long getEstimatedLockTimeMs() { return estimatedLockTimeMs; }
    public void setEstimatedLockTimeMs(long estimatedLockTimeMs) { this.estimatedLockTimeMs = estimatedLockTimeMs; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
