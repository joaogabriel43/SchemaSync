package com.schemasync.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing the complete result of analysing a single {@link Migration}.
 * <p>
 * Contains the migration's identity and all {@link RiskViolation}s found during parsing.
 * This class is intentionally immutable and framework-free.
 *
 * @param migrationId Identifier of the {@link Migration} that was analysed.
 * @param violations  Unmodifiable list of violations found. Empty means the migration is safe.
 */
public record MigrationAnalysis(
        UUID migrationId,
        List<RiskViolation> violations
) {

    /**
     * Compact canonical constructor — defensive copy + validation.
     */
    public MigrationAnalysis {
        Objects.requireNonNull(migrationId, "migrationId must not be null");
        Objects.requireNonNull(violations, "violations must not be null");
        violations = List.copyOf(violations); // immutable defensive copy
    }

    /**
     * Returns {@code true} if at least one violation is classified as {@link Severity#BREAKING}.
     * A migration with breaking changes should NOT be applied without explicit review.
     */
    public boolean hasBreakingChanges() {
        return violations.stream().anyMatch(RiskViolation::isBreaking);
    }

    /**
     * Returns {@code true} if at least one violation is {@link Severity#BREAKING}
     * or {@link Severity#WARNING}.
     */
    public boolean hasCriticalViolations() {
        return violations.stream()
                .anyMatch(v -> v.isBreaking() || v.isWarning());
    }

    /**
     * Returns {@code true} if no violations were found — the migration is considered safe.
     */
    public boolean isSafe() {
        return violations.isEmpty();
    }

    /**
     * Returns the count of violations with the given severity.
     */
    public long countBySeverity(Severity severity) {
        Objects.requireNonNull(severity, "severity must not be null");
        return violations.stream()
                .filter(v -> v.severity() == severity)
                .count();
    }

    /**
     * Returns the highest severity among all violations, or INFO if none.
     */
    public Severity overallSeverity() {
        if (hasBreakingChanges()) {
            return Severity.BREAKING;
        }
        if (countBySeverity(Severity.WARNING) > 0) {
            return Severity.WARNING;
        }
        return Severity.INFO;
    }
}
