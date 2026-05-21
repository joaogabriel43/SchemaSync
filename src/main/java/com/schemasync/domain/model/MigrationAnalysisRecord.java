package com.schemasync.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class MigrationAnalysisRecord {
    private final UUID id;
    private final UUID projectId;
    private final String version;
    private final String description;
    private final String script;
    private final Severity overallSeverity;
    private final List<RiskViolation> violations;
    private final Instant createdAt;

    public MigrationAnalysisRecord(
            UUID id,
            UUID projectId,
            String version,
            String description,
            String script,
            Severity overallSeverity,
            List<RiskViolation> violations,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id);
        this.projectId = Objects.requireNonNull(projectId);
        this.version = Objects.requireNonNull(version);
        this.description = Objects.requireNonNull(description);
        this.script = Objects.requireNonNull(script);
        this.overallSeverity = Objects.requireNonNull(overallSeverity);
        this.violations = List.copyOf(Objects.requireNonNull(violations));
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public static MigrationAnalysisRecord create(UUID projectId, Migration migration, MigrationAnalysis analysis) {
        return new MigrationAnalysisRecord(
                UUID.randomUUID(),
                projectId,
                migration.getVersion(),
                migration.getDescription(),
                migration.getScript(),
                analysis.overallSeverity(),
                analysis.violations(),
                Instant.now()
        );
    }

    public UUID getId() { return id; }
    public UUID getProjectId() { return projectId; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public String getScript() { return script; }
    public Severity getOverallSeverity() { return overallSeverity; }
    public List<RiskViolation> getViolations() { return violations; }
    public Instant getCreatedAt() { return createdAt; }
}
