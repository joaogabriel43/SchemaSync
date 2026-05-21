package com.schemasync.infrastructure.parser;

import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.truncate.Truncate;

import com.schemasync.application.port.OperationType;
import com.schemasync.application.port.RiskDetectorHandler;
import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.domain.model.Migration;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statements;

import java.util.ArrayList;
import java.util.List;

/**
 * Detects destructive SQL operations within parsed JSQLParser {@link Statement} objects.
 * <p>
 * <strong>ARCHITECTURE NOTE:</strong> This class MUST remain in the {@code infrastructure} layer.
 * It depends on JSQLParser, which is an infrastructure concern.
 */
public class DestructiveOperationDetector extends RiskDetectorHandler {

    private final LockTimeEstimator lockTimeEstimator;

    public DestructiveOperationDetector(LockTimeEstimator lockTimeEstimator) {
        this.lockTimeEstimator = lockTimeEstimator;
    }

    @Override
    protected List<RiskViolation> doDetect(Migration migration, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();
        try {
            Statements stmts = CCJSqlParserUtil.parseStatements(migration.getScript());
            List<Statement> statements = stmts.getStatements();
            for (int i = 0; i < statements.size(); i++) {
                Statement stmt = statements.get(i);
                violations.addAll(detectInStatement(stmt, i, rowCount));
            }
        } catch (Exception e) {
            // Parser failures are caught by SqlMigrationParser first, so this should not fail.
        }
        return violations;
    }

    /**
     * Analyses a single statement at the given index.
     */
    private List<RiskViolation> detectInStatement(Statement statement, int statementIndex, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();

        if (statement instanceof Drop drop) {
            violations.addAll(handleDrop(drop, statementIndex, rowCount));
        } else if (statement instanceof Truncate truncate) {
            violations.addAll(handleTruncate(truncate, statementIndex, rowCount));
        } else if (statement instanceof Alter alter) {
            violations.addAll(handleAlter(alter, statementIndex, rowCount));
        }

        return violations;
    }

    // ── DROP ─────────────────────────────────────────────────────────────

    private List<RiskViolation> handleDrop(Drop drop, int index, long rowCount) {
        String type = drop.getType() != null ? drop.getType().toUpperCase() : "";

        if ("TABLE".equals(type)) {
            String tableName = drop.getName() != null ? drop.getName().getName() : "unknown";
            long lockTime = lockTimeEstimator.estimate(OperationType.DROP_TABLE, rowCount);
            return List.of(new RiskViolation(
                    index,
                    drop.toString(),
                    Severity.BREAKING,
                    "DROP TABLE '%s' permanently removes the table and all its data. "
                            .formatted(tableName)
                            + "This operation is irreversible without a backup.",
                    lockTime
            ));
        }

        return List.of();
    }

    // ── TRUNCATE ─────────────────────────────────────────────────────────

    private List<RiskViolation> handleTruncate(Truncate truncate, int index, long rowCount) {
        String tableName = truncate.getTable() != null
                ? truncate.getTable().getName()
                : "unknown";

        long lockTime = lockTimeEstimator.estimate(OperationType.TRUNCATE, rowCount);
        return List.of(new RiskViolation(
                index,
                truncate.toString(),
                Severity.WARNING,
                "TRUNCATE TABLE '%s' removes all rows without logging individual row deletions. "
                        .formatted(tableName)
                        + "Can be wrapped in a transaction but is generally risky in migrations.",
                lockTime
        ));
    }

    // ── ALTER TABLE ───────────────────────────────────────────────────────

    private List<RiskViolation> handleAlter(Alter alter, int index, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();

        if (alter.getAlterExpressions() == null) {
            return violations;
        }

        for (AlterExpression expression : alter.getAlterExpressions()) {
            if (isDropColumn(expression)) {
                String tableName = alter.getTable() != null
                        ? alter.getTable().getName()
                        : "unknown";
                String columnName = extractDropColumnName(expression);
                long lockTime = lockTimeEstimator.estimate(OperationType.DROP_COLUMN, rowCount);

                violations.add(new RiskViolation(
                        index,
                        alter.toString(),
                        Severity.BREAKING,
                        "ALTER TABLE '%s' DROP COLUMN '%s' permanently removes the column and all its data. "
                                .formatted(tableName, columnName)
                                + "This operation is irreversible without a backup.",
                        lockTime
                ));
            }
        }

        return violations;
    }

    /**
     * Returns {@code true} if the alter expression represents a DROP COLUMN operation.
     */
    private boolean isDropColumn(AlterExpression expression) {
        return expression.getOperation() == AlterOperation.DROP
                && expression.getColumnName() != null;
    }

    /**
     * Extracts the column name from a DROP COLUMN alter expression.
     */
    private String extractDropColumnName(AlterExpression expression) {
        return expression.getColumnName() != null ? expression.getColumnName() : "unknown";
    }
}
