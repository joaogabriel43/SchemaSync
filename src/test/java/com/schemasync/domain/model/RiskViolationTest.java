package com.schemasync.domain.model;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link RiskViolation} — pure domain value object.
 * <p>
 * Combines JUnit 5 tests for specific scenarios with jqwik property-based tests
 * for edge case discovery.
 */
@DisplayName("RiskViolation")
class RiskViolationTest {

    // ── JUnit 5 — specific cases ───────────────────────────────────────────

    @Test
    @DisplayName("Constructor validates non-null fields")
    void constructor_nullOriginalSql_shouldThrow() {
        assertThatNullPointerException()
                .isThrownBy(() -> new RiskViolation(0, null, Severity.BREAKING, "desc", 10L))
                .withMessageContaining("originalSql");
    }

    @Test
    @DisplayName("Constructor validates non-null severity")
    void constructor_nullSeverity_shouldThrow() {
        assertThatNullPointerException()
                .isThrownBy(() -> new RiskViolation(0, "DROP TABLE t", null, "desc", 10L))
                .withMessageContaining("severity");
    }

    @Test
    @DisplayName("Constructor validates non-null description")
    void constructor_nullDescription_shouldThrow() {
        assertThatNullPointerException()
                .isThrownBy(() -> new RiskViolation(0, "DROP TABLE t", Severity.BREAKING, null, 10L))
                .withMessageContaining("description");
    }

    @Test
    @DisplayName("Constructor rejects negative statementIndex")
    void constructor_negativeIndex_shouldThrow() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new RiskViolation(-1, "DROP TABLE t", Severity.BREAKING, "desc", 10L))
                .withMessageContaining("statementIndex must be >= 0");
    }

    @Test
    @DisplayName("isBreaking() returns true only for BREAKING severity")
    void isBreaking_shouldReturnTrueOnlyForBreaking() {
        var breaking = new RiskViolation(0, "DROP TABLE t", Severity.BREAKING, "desc", 10L);
        var warning  = new RiskViolation(0, "TRUNCATE t",   Severity.WARNING,  "desc", 10L);
        var info     = new RiskViolation(0, "SELECT 1",     Severity.INFO,     "desc", 10L);

        assertThat(breaking.isBreaking()).isTrue();
        assertThat(warning.isBreaking()).isFalse();
        assertThat(info.isBreaking()).isFalse();
    }

    @Test
    @DisplayName("isWarning() returns true only for WARNING severity")
    void isWarning_shouldReturnTrueOnlyForWarning() {
        var breaking = new RiskViolation(0, "DROP TABLE t", Severity.BREAKING, "desc", 10L);
        var warning  = new RiskViolation(0, "TRUNCATE t",   Severity.WARNING,  "desc", 10L);

        assertThat(warning.isWarning()).isTrue();
        assertThat(breaking.isWarning()).isFalse();
    }

    @Test
    @DisplayName("Two RiskViolations with same fields are equal (record equality)")
    void equality_sameFields_shouldBeEqual() {
        var v1 = new RiskViolation(0, "DROP TABLE t", Severity.BREAKING, "desc", 10L);
        var v2 = new RiskViolation(0, "DROP TABLE t", Severity.BREAKING, "desc", 10L);

        assertThat(v1).isEqualTo(v2);
        assertThat(v1).hasSameHashCodeAs(v2);
    }

    // ── jqwik — Property-based tests ──────────────────────────────────────

    /**
     * Property: for any valid statementIndex (>= 0) and non-null strings,
     * construction must succeed without exceptions.
     */
    @Property
    @Label("RiskViolation can be constructed with any valid statementIndex >= 0")
    void property_constructionWithValidIndex(
            @ForAll @IntRange(min = 0, max = 10_000) int index,
            @ForAll @NotEmpty String sql,
            @ForAll @NotEmpty String description,
            @ForAll @LongRange(min = 0, max = 10_000_000) long lockTime
    ) {
        for (Severity severity : Severity.values()) {
            assertThatNoException()
                    .isThrownBy(() -> new RiskViolation(index, sql, severity, description, lockTime));
        }
    }

    /**
     * Property: for any RiskViolation, isBreaking() XOR isWarning() XOR neither
     * must hold — they are mutually exclusive.
     */
    @Property
    @Label("isBreaking and isWarning are mutually exclusive")
    void property_isBreakingAndIsWarningMutuallyExclusive(
            @ForAll @IntRange(min = 0) int index,
            @ForAll @NotEmpty String sql,
            @ForAll Severity severity,
            @ForAll @NotEmpty String description,
            @ForAll @LongRange(min = 0, max = 10_000_000) long lockTime
    ) {
        var violation = new RiskViolation(index, sql, severity, description, lockTime);

        // At most one of isBreaking / isWarning can be true
        assertThat(violation.isBreaking() && violation.isWarning()).isFalse();
    }

    /**
     * Property: severity() accessor always returns the same value passed to the constructor.
     */
    @Property
    @Label("severity() accessor returns the exact severity passed in constructor")
    void property_severityRoundTrip(
            @ForAll @IntRange(min = 0) int index,
            @ForAll @NotEmpty String sql,
            @ForAll Severity severity,
            @ForAll @NotEmpty String description,
            @ForAll @LongRange(min = 0, max = 10_000_000) long lockTime
    ) {
        var violation = new RiskViolation(index, sql, severity, description, lockTime);
        assertThat(violation.severity()).isEqualTo(severity);
    }
}
