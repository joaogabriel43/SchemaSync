package com.schemasync.infrastructure.parser;

import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("NotNullConstraintDetector")
class NotNullConstraintDetectorTest {

    private NotNullConstraintDetector detector;

    @BeforeEach
    void setUp() {
        detector = new NotNullConstraintDetector(new LockTimeEstimator());
    }

    @Test
    @DisplayName("Detects SET NOT NULL as BREAKING when rows > 1,000,000")
    void detectsSetNotNullBreaking() {
        Migration migration = Migration.create("V1", "desc", "ALTER TABLE orders ALTER COLUMN status SET NOT NULL;", "hash");
        List<RiskViolation> violations = detector.doDetect(migration, 2_000_000L);

        assertThat(violations).hasSize(1);
        RiskViolation v = violations.get(0);
        assertThat(v.severity()).isEqualTo(Severity.BREAKING);
        assertThat(v.description()).contains("requires a full table scan");
        assertThat(v.estimatedLockTimeMs()).isPositive();
    }
}
