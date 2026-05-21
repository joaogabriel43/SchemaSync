package com.schemasync.infrastructure.parser;

import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("AlterTypeDetector")
class AlterTypeDetectorTest {

    private AlterTypeDetector detector;

    @BeforeEach
    void setUp() {
        detector = new AlterTypeDetector(new LockTimeEstimator());
    }

    @Test
    @DisplayName("Detects ALTER COLUMN TYPE as BREAKING when rows > 1,000,000")
    void detectsAlterColumnTypeBreaking() {
        Migration migration = Migration.create("V1", "desc", "ALTER TABLE users ALTER COLUMN age TYPE bigint;", "hash");
        List<RiskViolation> violations = detector.doDetect(migration, 2_000_000L);

        assertThat(violations).hasSize(1);
        RiskViolation v = violations.get(0);
        assertThat(v.severity()).isEqualTo(Severity.BREAKING);
        assertThat(v.description()).contains("requires a full table rewrite");
        assertThat(v.estimatedLockTimeMs()).isPositive();
    }

    @Test
    @DisplayName("Detects ALTER COLUMN TYPE as WARNING when rows <= 1,000,000")
    void detectsAlterColumnTypeWarning() {
        Migration migration = Migration.create("V1", "desc", "ALTER TABLE users ALTER COLUMN age TYPE bigint;", "hash");
        List<RiskViolation> violations = detector.doDetect(migration, 500_000L);

        assertThat(violations).hasSize(1);
        assertThat(violations.get(0).severity()).isEqualTo(Severity.WARNING);
    }
}
