package com.schemasync.domain.model;

import java.util.Objects;

/**
 * Represents a single risk violation found in a SQL migration statement.
 * <p>
 * This is an immutable value object. Two violations are equal if all their fields are equal.
 * The domain is intentionally framework-free — no Spring, no JSQLParser, no JPA annotations.
 *
 * @param statementIndex Zero-based index of the offending SQL statement in the migration script.
 * @param originalSql    The raw SQL text of the offending statement.
 * @param severity       Risk level of the violation ({@link Severity}).
 * @param description    Human-readable explanation of why this is a violation.
 */
public record RiskViolation(
        int statementIndex,
        String originalSql,
        Severity severity,
        String description,
        long estimatedLockTimeMs
) {

    /**
     * Compact canonical constructor — validates non-null fields.
     */
    public RiskViolation {
        Objects.requireNonNull(originalSql, "originalSql must not be null");
        Objects.requireNonNull(severity, "severity must not be null");
        Objects.requireNonNull(description, "description must not be null");
        if (statementIndex < 0) {
            throw new IllegalArgumentException("statementIndex must be >= 0, got: " + statementIndex);
        }
    }

    /**
     * Returns {@code true} if this violation is classified as {@link Severity#BREAKING}.
     */
    public boolean isBreaking() {
        return Severity.BREAKING == severity;
    }

    /**
     * Returns {@code true} if this violation is classified as {@link Severity#WARNING}.
     */
    public boolean isWarning() {
        return Severity.WARNING == severity;
    }
}
