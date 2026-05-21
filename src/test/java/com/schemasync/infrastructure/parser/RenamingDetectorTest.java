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

@DisplayName("RenamingDetector")
class RenamingDetectorTest {

    private RenamingDetector detector;

    @BeforeEach
    void setUp() {
        detector = new RenamingDetector(new LockTimeEstimator());
    }

    @Test
    @DisplayName("Detects RENAME TABLE")
    void detectsRenameTable() {
        Migration migration = Migration.create("V1", "desc", "ALTER TABLE users RENAME TO new_users;", "hash");
        List<RiskViolation> violations = detector.doDetect(migration, 0L);

        assertThat(violations).hasSize(1);
        RiskViolation v = violations.get(0);
        assertThat(v.severity()).isEqualTo(Severity.WARNING);
        assertThat(v.description()).contains("might break existing application queries");
        assertThat(v.estimatedLockTimeMs()).isPositive();
    }
}
