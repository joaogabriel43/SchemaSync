package com.schemasync.infrastructure.parser;

import com.schemasync.application.engine.RiskAnalysisEngine;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.port.MigrationParseException;
import com.schemasync.domain.port.MigrationParser;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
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

    private final RiskAnalysisEngine engine;

    public SqlMigrationParser(RiskAnalysisEngine engine) {
        this.engine = Objects.requireNonNull(engine, "engine must not be null");
    }

    /**
     * Parses the SQL script in the given migration and returns a risk analysis.
     *
     * @param migration the migration to analyse
     * @param rowCount  estimated rows affected
     * @return {@link MigrationAnalysis} with all violations found; empty if safe
     * @throws MigrationParseException if JSQLParser fails to parse the SQL
     */
    @Override
    public MigrationAnalysis parse(Migration migration, long rowCount) {
        Objects.requireNonNull(migration, "migration must not be null");

        String sql = migration.getScript();

        // 1. Check syntax first before running chain
        try {
            CCJSqlParserUtil.parseStatements(sql);
        } catch (Exception e) {
            throw new MigrationParseException(
                    "Failed to parse SQL for migration '%s' (version: %s): %s"
                            .formatted(migration.getId(), migration.getVersion(), e.getMessage()),
                    e
            );
        }

        // 2. Delegate to RiskAnalysisEngine
        List<RiskViolation> violations = engine.analyze(migration, rowCount);
        return new MigrationAnalysis(migration.getId(), violations);
    }
}
