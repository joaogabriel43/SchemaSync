package com.schemasync.infrastructure.parser;

import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DestructiveOperationDetector")
class DestructiveOperationDetectorTest {

    private DestructiveOperationDetector detector;

    @BeforeEach
    void setUp() {
        detector = new DestructiveOperationDetector(new LockTimeEstimator());
    }

    private String loadSql(String filename) throws IOException {
        URL resource = getClass().getClassLoader().getResource("migrations/" + filename);
        assertThat(resource).isNotNull();
        try {
            return Files.readString(Paths.get(resource.toURI()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IOException("Cannot load SQL fixture: " + filename, e);
        }
    }

    private Migration buildMigration(String sql) {
        return Migration.create("V1", "desc", sql, "hash");
    }

    @Test
    @DisplayName("DROP TABLE → produces exactly one BREAKING violation")
    void dropTable_shouldProduceOneBreakingViolation() throws Exception {
        Migration migration = buildMigration(loadSql("drop_table.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);

        assertThat(violations).hasSize(1);
        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.BREAKING);
        assertThat(violation.statementIndex()).isZero();
    }

    @Test
    @DisplayName("ALTER TABLE ... DROP COLUMN → produces exactly one BREAKING violation")
    void dropColumn_shouldProduceOneBreakingViolation() throws Exception {
        Migration migration = buildMigration(loadSql("drop_column.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);

        assertThat(violations).hasSize(1);
        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.BREAKING);
        assertThat(violation.statementIndex()).isZero();
    }

    @Test
    @DisplayName("TRUNCATE TABLE → produces exactly one WARNING violation")
    void truncateTable_shouldProduceOneWarningViolation() throws Exception {
        Migration migration = buildMigration(loadSql("truncate_table.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);

        assertThat(violations).hasSize(1);
        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.WARNING);
        assertThat(violation.statementIndex()).isZero();
    }

    @Test
    @DisplayName("ALTER TABLE ... ADD COLUMN → produces zero violations")
    void addColumn_shouldProduceNoViolations() throws Exception {
        Migration migration = buildMigration(loadSql("safe_add_column.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("CREATE TABLE → produces zero violations")
    void createTable_shouldProduceNoViolations() throws Exception {
        Migration migration = buildMigration(loadSql("safe_create_table.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);
        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("Mixed operations → detects exactly 3 violations (2 BREAKING + 1 WARNING)")
    void mixedOperations_shouldDetectCorrectViolations() throws Exception {
        Migration migration = buildMigration(loadSql("mixed_operations.sql"));
        List<RiskViolation> violations = detector.doDetect(migration, 100L);

        assertThat(violations).hasSize(3);

        long breakingCount = violations.stream()
                .filter(v -> v.severity() == Severity.BREAKING)
                .count();
        long warningCount = violations.stream()
                .filter(v -> v.severity() == Severity.WARNING)
                .count();

        assertThat(breakingCount).isEqualTo(2);
        assertThat(warningCount).isEqualTo(1);
    }
}
