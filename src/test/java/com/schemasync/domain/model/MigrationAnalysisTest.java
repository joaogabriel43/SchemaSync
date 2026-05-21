package com.schemasync.domain.model;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link MigrationAnalysis} — pure domain value object.
 * Combines JUnit 5 specific tests with jqwik property-based tests.
 */
@DisplayName("MigrationAnalysis")
class MigrationAnalysisTest {

    private static final UUID MIGRATION_ID = UUID.randomUUID();

    private static RiskViolation violation(Severity severity) {
        return new RiskViolation(0, "SOME SQL", severity, "Test violation", 10L);
    }

    // ── Constructor validation ─────────────────────────────────────────────

    @Test
    @DisplayName("Constructor rejects null migrationId")
    void constructor_nullMigrationId_shouldThrow() {
        assertThatNullPointerException()
                .isThrownBy(() -> new MigrationAnalysis(null, List.of()))
                .withMessageContaining("migrationId");
    }

    @Test
    @DisplayName("Constructor rejects null violations list")
    void constructor_nullViolations_shouldThrow() {
        assertThatNullPointerException()
                .isThrownBy(() -> new MigrationAnalysis(MIGRATION_ID, null))
                .withMessageContaining("violations");
    }

    @Test
    @DisplayName("Constructor makes defensive copy of violations list")
    void constructor_makesCopyOfViolations() {
        List<RiskViolation> mutableList = new ArrayList<>();
        mutableList.add(violation(Severity.BREAKING));

        MigrationAnalysis analysis = new MigrationAnalysis(MIGRATION_ID, mutableList);

        // Mutating original list should not affect the analysis
        mutableList.add(violation(Severity.WARNING));

        assertThat(analysis.violations()).hasSize(1);
    }

    @Test
    @DisplayName("violations() list is immutable")
    void violations_shouldReturnImmutableList() {
        MigrationAnalysis analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.WARNING)));

        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> analysis.violations().add(violation(Severity.INFO)));
    }

    // ── hasBreakingChanges ─────────────────────────────────────────────────

    @Test
    @DisplayName("hasBreakingChanges() is true when BREAKING violation present")
    void hasBreakingChanges_withBreaking_shouldBeTrue() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.BREAKING)));
        assertThat(analysis.hasBreakingChanges()).isTrue();
    }

    @Test
    @DisplayName("hasBreakingChanges() is false when only WARNING present")
    void hasBreakingChanges_withOnlyWarning_shouldBeFalse() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.WARNING)));
        assertThat(analysis.hasBreakingChanges()).isFalse();
    }

    @Test
    @DisplayName("hasBreakingChanges() is false with empty violations")
    void hasBreakingChanges_empty_shouldBeFalse() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of());
        assertThat(analysis.hasBreakingChanges()).isFalse();
    }

    // ── hasCriticalViolations ──────────────────────────────────────────────

    @Test
    @DisplayName("hasCriticalViolations() is true when BREAKING present")
    void hasCriticalViolations_withBreaking_shouldBeTrue() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.BREAKING)));
        assertThat(analysis.hasCriticalViolations()).isTrue();
    }

    @Test
    @DisplayName("hasCriticalViolations() is true when WARNING present")
    void hasCriticalViolations_withWarning_shouldBeTrue() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.WARNING)));
        assertThat(analysis.hasCriticalViolations()).isTrue();
    }

    @Test
    @DisplayName("hasCriticalViolations() is false when only INFO present")
    void hasCriticalViolations_withOnlyInfo_shouldBeFalse() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.INFO)));
        assertThat(analysis.hasCriticalViolations()).isFalse();
    }

    // ── isSafe ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("isSafe() returns true when violations are empty")
    void isSafe_emptyViolations_shouldBeTrue() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of());
        assertThat(analysis.isSafe()).isTrue();
    }

    @Test
    @DisplayName("isSafe() returns false when violations present")
    void isSafe_withViolations_shouldBeFalse() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(violation(Severity.INFO)));
        assertThat(analysis.isSafe()).isFalse();
    }

    // ── countBySeverity ────────────────────────────────────────────────────

    @Test
    @DisplayName("countBySeverity() returns correct counts per severity")
    void countBySeverity_shouldCountCorrectly() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of(
                violation(Severity.BREAKING),
                violation(Severity.BREAKING),
                violation(Severity.WARNING),
                violation(Severity.INFO)
        ));

        assertThat(analysis.countBySeverity(Severity.BREAKING)).isEqualTo(2);
        assertThat(analysis.countBySeverity(Severity.WARNING)).isEqualTo(1);
        assertThat(analysis.countBySeverity(Severity.INFO)).isEqualTo(1);
    }

    @Test
    @DisplayName("countBySeverity() with null → throws NullPointerException")
    void countBySeverity_null_shouldThrow() {
        var analysis = new MigrationAnalysis(MIGRATION_ID, List.of());
        assertThatNullPointerException()
                .isThrownBy(() -> analysis.countBySeverity(null));
    }

    // ── jqwik properties ───────────────────────────────────────────────────

    /**
     * Property: isSafe() and hasCriticalViolations() are mutually exclusive
     * when violations contain BREAKING or WARNING.
     */
    @Property
    @Label("isSafe is false whenever any BREAKING or WARNING violation exists")
    void property_isSafeFalseWhenCriticalExists(@ForAll Severity severity) {
        if (severity == Severity.INFO) return; // INFO alone → safe is debatable, skip

        var analysis = new MigrationAnalysis(UUID.randomUUID(), List.of(
                new RiskViolation(0, "SQL", severity, "desc", 10L)
        ));

        assertThat(analysis.isSafe()).isFalse();
        assertThat(analysis.hasCriticalViolations()).isTrue();
    }

    /**
     * Property: countBySeverity sums across all severities equal total violations.
     */
    @Property
    @Label("Sum of countBySeverity across all severities equals total violation count")
    void property_countBySeveritySumsToTotal(
            @ForAll @IntRange(min = 0, max = 10) int breakingCount,
            @ForAll @IntRange(min = 0, max = 10) int warningCount,
            @ForAll @IntRange(min = 0, max = 10) int infoCount
    ) {
        List<RiskViolation> allViolations = new ArrayList<>();
        for (int i = 0; i < breakingCount; i++) allViolations.add(violation(Severity.BREAKING));
        for (int i = 0; i < warningCount;  i++) allViolations.add(violation(Severity.WARNING));
        for (int i = 0; i < infoCount;     i++) allViolations.add(violation(Severity.INFO));

        var analysis = new MigrationAnalysis(UUID.randomUUID(), allViolations);

        long total = analysis.countBySeverity(Severity.BREAKING)
                + analysis.countBySeverity(Severity.WARNING)
                + analysis.countBySeverity(Severity.INFO);

        assertThat(total).isEqualTo(breakingCount + warningCount + infoCount);
    }
}
