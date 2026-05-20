package com.schemasync.infrastructure.parser;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.port.MigrationParseException;
import com.schemasync.domain.port.MigrationParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statements;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Infrastructure implementation of {@link MigrationParser} using JSQLParser.
 * <p>
 * <strong>ARCHITECTURE NOTE:</strong> This class MUST remain in {@code infrastructure}.
 * JSQLParser is an infrastructure-layer dependency and must never leak into domain or application.
 *
 * <h3>Parsing Strategy</h3>
 * Uses {@link CCJSqlParserUtil#parseStatements(String)} to split and parse multi-statement
 * SQL scripts. Each parsed {@link net.sf.jsqlparser.statement.Statement} is then inspected
 * by the {@link DestructiveOperationDetector}.
 */
@Component
public class SqlMigrationParser implements MigrationParser {

    private final DestructiveOperationDetector detector;

    public SqlMigrationParser(DestructiveOperationDetector detector) {
        this.detector = Objects.requireNonNull(detector, "detector must not be null");
    }

    /**
     * Parses the SQL script in the given migration and returns a risk analysis.
     *
     * @param migration the migration to analyse
     * @return {@link MigrationAnalysis} with all violations found; empty if safe
     * @throws MigrationParseException if JSQLParser fails to parse the SQL
     */
    @Override
    public MigrationAnalysis parse(Migration migration) {
        Objects.requireNonNull(migration, "migration must not be null");

        String sql = migration.getScript();

        try {
            Statements stmts = CCJSqlParserUtil.parseStatements(sql);
            List<RiskViolation> violations = detector.detect(stmts.getStatements());
            return new MigrationAnalysis(migration.getId(), violations);

        } catch (Exception e) {
            throw new MigrationParseException(
                    "Failed to parse SQL for migration '%s' (version: %s): %s"
                            .formatted(migration.getId(), migration.getVersion(), e.getMessage()),
                    e
            );
        }
    }
}
