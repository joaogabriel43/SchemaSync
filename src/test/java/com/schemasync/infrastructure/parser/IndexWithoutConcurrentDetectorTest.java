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

@DisplayName("IndexWithoutConcurrentDetector")
class IndexWithoutConcurrentDetectorTest {

    private IndexWithoutConcurrentDetector detector;

    @BeforeEach
    void setUp() {
        detector = new IndexWithoutConcurrentDetector(new LockTimeEstimator());
    }

    @Test
    @DisplayName("Detects CREATE INDEX without CONCURRENTLY")
    void detectsCreateIndexNonConcurrent() {
        Migration migration = Migration.create("V1", "desc", "CREATE INDEX idx_user ON users(name);", "hash");
        List<RiskViolation> violations = detector.doDetect(migration, 2_000_000L);

        assertThat(violations).hasSize(1);
        RiskViolation v = violations.get(0);
        assertThat(v.severity()).isEqualTo(Severity.BREAKING);
        assertThat(v.description()).contains("without CONCURRENTLY locks the table");
        assertThat(v.estimatedLockTimeMs()).isPositive();
    }
}
