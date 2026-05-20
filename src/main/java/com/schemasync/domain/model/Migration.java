package com.schemasync.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate root representing a SQL database migration script.
 * <p>
 * A Migration encapsulates a versioned SQL script that can be analysed for risk violations.
 * This is a pure domain object — no framework annotations, no JSQLParser knowledge.
 */
public final class Migration {

    /**
     * Lifecycle status of a migration.
     */
    public enum Status {
        PENDING,
        APPLIED,
        FAILED,
        ROLLED_BACK
    }

    private final UUID id;
    private final String version;
    private final String description;
    private final String script;
    private final String checksum;
    private Status status;
    private Instant appliedAt;
    private final Instant createdAt;

    /**
     * Full constructor for reconstituting an existing migration from persistence.
     */
    public Migration(
            UUID id,
            String version,
            String description,
            String script,
            String checksum,
            Status status,
            Instant appliedAt,
            Instant createdAt
    ) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.version = Objects.requireNonNull(version, "version must not be null");
        this.description = Objects.requireNonNull(description, "description must not be null");
        this.script = Objects.requireNonNull(script, "script must not be null");
        this.checksum = Objects.requireNonNull(checksum, "checksum must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.appliedAt = appliedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    /**
     * Factory for creating a brand-new migration (not yet persisted).
     * Status defaults to {@link Status#PENDING}.
     */
    public static Migration create(String version, String description, String script, String checksum) {
        return new Migration(
                UUID.randomUUID(),
                version,
                description,
                script,
                checksum,
                Status.PENDING,
                null,
                Instant.now()
        );
    }

    public void markApplied() {
        this.status = Status.APPLIED;
        this.appliedAt = Instant.now();
    }

    public void markFailed() {
        this.status = Status.FAILED;
    }

    // ── Getters ────────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public String getVersion() { return version; }
    public String getDescription() { return description; }
    public String getScript() { return script; }
    public String getChecksum() { return checksum; }
    public Status getStatus() { return status; }
    public Instant getAppliedAt() { return appliedAt; }
    public Instant getCreatedAt() { return createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Migration m)) return false;
        return id.equals(m.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Migration{id=%s, version='%s', status=%s}".formatted(id, version, status);
    }
}
