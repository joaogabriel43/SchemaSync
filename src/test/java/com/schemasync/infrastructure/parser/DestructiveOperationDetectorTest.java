package com.schemasync.infrastructure.parser;

import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statements;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link DestructiveOperationDetector}.
 * <p>
 * Target: 100% line coverage on {@link DestructiveOperationDetector}.
 * All SQL loaded from {@code src/test/resources/migrations/*.sql} — no inline SQL.
 */
@DisplayName("DestructiveOperationDetector")
class DestructiveOperationDetectorTest {

    private DestructiveOperationDetector detector;

    @BeforeEach
    void setUp() {
        detector = new DestructiveOperationDetector();
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    /**
     * Reads a SQL fixture file from the test classpath.
     */
    private String loadSql(String filename) throws IOException {
        URL resource = getClass().getClassLoader().getResource("migrations/" + filename);
        assertThat(resource)
                .as("SQL fixture file 'migrations/%s' must exist in test resources", filename)
                .isNotNull();
        try {
            return Files.readString(Paths.get(resource.toURI()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IOException("Cannot load SQL fixture: " + filename, e);
        }
    }

    /**
     * Parses a SQL string into a list of JSQLParser Statements.
     */
    private List<net.sf.jsqlparser.statement.Statement> parseStatements(String sql) throws Exception {
        Statements stmts = CCJSqlParserUtil.parseStatements(sql);
        return stmts.getStatements();
    }

    // ── DROP TABLE ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("DROP TABLE → produces exactly one BREAKING violation")
    void dropTable_shouldProduceOneBreakingViolation() throws Exception {
        String sql = loadSql("drop_table.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThat(violations).hasSize(1);

        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.BREAKING);
        assertThat(violation.isBreaking()).isTrue();
        assertThat(violation.statementIndex()).isZero();
        assertThat(violation.description()).containsIgnoringCase("DROP TABLE");
        assertThat(violation.description()).containsIgnoringCase("orders");
    }

    // ── DROP COLUMN ────────────────────────────────────────────────────────

    @Test
    @DisplayName("ALTER TABLE ... DROP COLUMN → produces exactly one BREAKING violation")
    void dropColumn_shouldProduceOneBreakingViolation() throws Exception {
        String sql = loadSql("drop_column.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThat(violations).hasSize(1);

        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.BREAKING);
        assertThat(violation.isBreaking()).isTrue();
        assertThat(violation.statementIndex()).isZero();
        assertThat(violation.description()).containsIgnoringCase("DROP COLUMN");
        assertThat(violation.description()).containsIgnoringCase("email");
    }

    // ── TRUNCATE ───────────────────────────────────────────────────────────

    @Test
    @DisplayName("TRUNCATE TABLE → produces exactly one WARNING violation")
    void truncateTable_shouldProduceOneWarningViolation() throws Exception {
        String sql = loadSql("truncate_table.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThat(violations).hasSize(1);

        RiskViolation violation = violations.get(0);
        assertThat(violation.severity()).isEqualTo(Severity.WARNING);
        assertThat(violation.isWarning()).isTrue();
        assertThat(violation.statementIndex()).isZero();
        assertThat(violation.description()).containsIgnoringCase("TRUNCATE");
        assertThat(violation.description()).containsIgnoringCase("audit_logs");
    }

    // ── SAFE operations ────────────────────────────────────────────────────

    @Test
    @DisplayName("ALTER TABLE ... ADD COLUMN → produces zero violations")
    void addColumn_shouldProduceNoViolations() throws Exception {
        String sql = loadSql("safe_add_column.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("CREATE TABLE → produces zero violations")
    void createTable_shouldProduceNoViolations() throws Exception {
        String sql = loadSql("safe_create_table.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThat(violations).isEmpty();
    }

    // ── MIXED operations ───────────────────────────────────────────────────

    @Test
    @DisplayName("Mixed operations → detects exactly 3 violations (2 BREAKING + 1 WARNING)")
    void mixedOperations_shouldDetectCorrectViolations() throws Exception {
        String sql = loadSql("mixed_operations.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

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

    @Test
    @DisplayName("Mixed operations → DROP TABLE is BREAKING at correct statement index")
    void mixedOperations_dropTableAtCorrectIndex() throws Exception {
        String sql = loadSql("mixed_operations.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        // In mixed_operations.sql: CREATE(0), DROP TABLE(1), TRUNCATE(2), DROP COLUMN(3), ADD COLUMN(4), CREATE INDEX(5)
        RiskViolation dropTable = violations.stream()
                .filter(v -> v.description().contains("legacy_products"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected DROP TABLE legacy_products violation"));

        assertThat(dropTable.severity()).isEqualTo(Severity.BREAKING);
        assertThat(dropTable.statementIndex()).isEqualTo(1);
    }

    @Test
    @DisplayName("Mixed operations → TRUNCATE is WARNING at correct statement index")
    void mixedOperations_truncateAtCorrectIndex() throws Exception {
        String sql = loadSql("mixed_operations.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        RiskViolation truncate = violations.stream()
                .filter(v -> v.severity() == Severity.WARNING)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected TRUNCATE violation"));

        assertThat(truncate.statementIndex()).isEqualTo(2);
        assertThat(truncate.description()).containsIgnoringCase("temp_import_data");
    }

    @Test
    @DisplayName("Mixed operations → DROP COLUMN is BREAKING at correct statement index")
    void mixedOperations_dropColumnAtCorrectIndex() throws Exception {
        String sql = loadSql("mixed_operations.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        RiskViolation dropColumn = violations.stream()
                .filter(v -> v.severity() == Severity.BREAKING)
                .filter(v -> v.description().contains("legacy_field"))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Expected DROP COLUMN legacy_field violation"));

        assertThat(dropColumn.statementIndex()).isEqualTo(3);
    }

    // ── Edge cases ─────────────────────────────────────────────────────────

    @Test
    @DisplayName("Empty statement list → returns empty violations list")
    void emptyStatements_shouldReturnEmptyList() {
        List<RiskViolation> violations = detector.detect(List.of());

        assertThat(violations).isEmpty();
    }

    @Test
    @DisplayName("detect() with null argument → throws NullPointerException")
    void detectWithNull_shouldThrowNullPointerException() {
        assertThatNullPointerException()
                .isThrownBy(() -> detector.detect(null))
                .withMessageContaining("statements must not be null");
    }

    @Test
    @DisplayName("Returned violation list is immutable")
    void returnedList_shouldBeImmutable() throws Exception {
        String sql = loadSql("drop_table.sql");
        List<RiskViolation> violations = detector.detect(parseStatements(sql));

        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> violations.add(null));
    }
}
