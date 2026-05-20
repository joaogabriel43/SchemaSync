package com.schemasync.infrastructure.parser;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.model.Severity;
import com.schemasync.domain.port.MigrationParseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for {@link SqlMigrationParser}.
 * <p>
 * Verifies that the parser correctly integrates with {@link DestructiveOperationDetector}
 * and maps results to {@link MigrationAnalysis}.
 */
@DisplayName("SqlMigrationParser")
class SqlMigrationParserTest {

    private SqlMigrationParser parser;

    @BeforeEach
    void setUp() {
        parser = new SqlMigrationParser(new DestructiveOperationDetector());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private String loadSql(String filename) throws IOException {
        URL resource = getClass().getClassLoader().getResource("migrations/" + filename);
        assertThat(resource).isNotNull();
        try {
            return Files.readString(Paths.get(resource.toURI()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IOException("Failed to load SQL fixture: " + filename, e);
        }
    }

    private Migration buildMigration(String version, String sql) {
        return Migration.create(version, "Test migration " + version, sql, "test-checksum");
    }

    // ── Core functionality ─────────────────────────────────────────────────

    @Test
    @DisplayName("parse() DROP TABLE → MigrationAnalysis contains 1 BREAKING violation")
    void parse_dropTable_shouldReturnBreakingViolation() throws Exception {
        Migration migration = buildMigration("V1__drop_table", loadSql("drop_table.sql"));
        MigrationAnalysis analysis = parser.parse(migration);

        assertThat(analysis.migrationId()).isEqualTo(migration.getId());
        assertThat(analysis.violations()).hasSize(1);
        assertThat(analysis.hasBreakingChanges()).isTrue();
        assertThat(analysis.hasCriticalViolations()).isTrue();
        assertThat(analysis.violations().get(0).severity()).isEqualTo(Severity.BREAKING);
    }

    @Test
    @DisplayName("parse() TRUNCATE → MigrationAnalysis contains 1 WARNING violation")
    void parse_truncate_shouldReturnWarningViolation() throws Exception {
        Migration migration = buildMigration("V1__truncate", loadSql("truncate_table.sql"));
        MigrationAnalysis analysis = parser.parse(migration);

        assertThat(analysis.violations()).hasSize(1);
        assertThat(analysis.hasBreakingChanges()).isFalse();
        assertThat(analysis.hasCriticalViolations()).isTrue();
        assertThat(analysis.violations().get(0).severity()).isEqualTo(Severity.WARNING);
    }

    @Test
    @DisplayName("parse() safe CREATE TABLE → MigrationAnalysis is safe (no violations)")
    void parse_createTable_shouldReturnNoViolations() throws Exception {
        Migration migration = buildMigration("V1__create_table", loadSql("safe_create_table.sql"));
        MigrationAnalysis analysis = parser.parse(migration);

        assertThat(analysis.isSafe()).isTrue();
        assertThat(analysis.violations()).isEmpty();
        assertThat(analysis.hasBreakingChanges()).isFalse();
        assertThat(analysis.hasCriticalViolations()).isFalse();
    }

    @Test
    @DisplayName("parse() mixed operations → correct violation counts by severity")
    void parse_mixedOperations_shouldReturnCorrectViolations() throws Exception {
        Migration migration = buildMigration("V1__mixed", loadSql("mixed_operations.sql"));
        MigrationAnalysis analysis = parser.parse(migration);

        assertThat(analysis.violations()).hasSize(3);
        assertThat(analysis.countBySeverity(Severity.BREAKING)).isEqualTo(2);
        assertThat(analysis.countBySeverity(Severity.WARNING)).isEqualTo(1);
        assertThat(analysis.countBySeverity(Severity.INFO)).isZero();
    }

    @Test
    @DisplayName("parse() preserves migrationId from the Migration aggregate")
    void parse_shouldPreserveMigrationId() throws Exception {
        Migration migration = buildMigration("V1__id_check", loadSql("drop_table.sql"));
        MigrationAnalysis analysis = parser.parse(migration);

        assertThat(analysis.migrationId()).isEqualTo(migration.getId());
    }

    // ── Error handling ─────────────────────────────────────────────────────

    @Test
    @DisplayName("parse() with completely invalid SQL → throws MigrationParseException")
    void parse_invalidSql_shouldThrowMigrationParseException() {
        Migration migration = buildMigration("V1__invalid", "THIS IS NOT VALID SQL @@@ ###");

        assertThatExceptionOfType(MigrationParseException.class)
                .isThrownBy(() -> parser.parse(migration))
                .withMessageContaining("V1__invalid");
    }

    @Test
    @DisplayName("parse() with null migration → throws NullPointerException")
    void parse_nullMigration_shouldThrowNPE() {
        assertThatNullPointerException()
                .isThrownBy(() -> parser.parse(null));
    }
}
