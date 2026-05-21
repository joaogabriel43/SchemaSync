package com.schemasync.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "migration_analysis_records")
public class MigrationAnalysisRecordEntity {
    @Id
    private UUID id;
    private UUID projectId;
    private String version;
    private String description;
    private String script;
    private String overallSeverity;
    private Instant createdAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "migration_analysis_record_id")
    private List<RiskViolationRecordEntity> violations;

    protected MigrationAnalysisRecordEntity() {}

    public MigrationAnalysisRecordEntity(UUID id, UUID projectId, String version, String description, String script, String overallSeverity, List<RiskViolationRecordEntity> violations, Instant createdAt) {
        this.id = id;
        this.projectId = projectId;
        this.version = version;
        this.description = description;
        this.script = script;
        this.overallSeverity = overallSeverity;
        this.violations = violations;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getScript() { return script; }
    public void setScript(String script) { this.script = script; }
    public String getOverallSeverity() { return overallSeverity; }
    public void setOverallSeverity(String overallSeverity) { this.overallSeverity = overallSeverity; }
    public List<RiskViolationRecordEntity> getViolations() { return violations; }
    public void setViolations(List<RiskViolationRecordEntity> violations) { this.violations = violations; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
