package com.schemasync.infrastructure.persistence;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for persisting {@link com.schemasync.domain.model.Migration} aggregates.
 * <p>
 * This entity is intentionally separate from the domain model ({@code Migration.java}).
 * The infrastructure layer is responsible for mapping between domain and persistence concerns.
 */
@Entity
@Table(name = "migrations")
public class MigrationEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "version", nullable = false, length = 50)
    private String version;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "script", nullable = false, columnDefinition = "TEXT")
    private String script;

    @Column(name = "checksum", nullable = false, length = 64)
    private String checksum;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "applied_at")
    private Instant appliedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "migration", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<RiskViolationEntity> riskViolations = new ArrayList<>();

    protected MigrationEntity() {}

    public MigrationEntity(
            UUID id, String version, String description, String script,
            String checksum, String status, Instant appliedAt, Instant createdAt
    ) {
        this.id = id;
        this.version = version;
        this.description = description;
        this.script = script;
        this.checksum = checksum;
        this.status = status;
        this.appliedAt = appliedAt;
        this.createdAt = createdAt;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────

    public UUID getId() { return id; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public String getScript() { return script; }
    public String getChecksum() { return checksum; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getAppliedAt() { return appliedAt; }
    public void setAppliedAt(Instant appliedAt) { this.appliedAt = appliedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public List<RiskViolationEntity> getRiskViolations() { return riskViolations; }
}
