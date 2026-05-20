package com.schemasync.infrastructure.parser;

import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;
import net.sf.jsqlparser.statement.alter.AlterOperation;
import net.sf.jsqlparser.statement.drop.Drop;
import net.sf.jsqlparser.statement.truncate.Truncate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Detects destructive SQL operations within parsed JSQLParser {@link Statement} objects.
 * <p>
 * <strong>ARCHITECTURE NOTE:</strong> This class MUST remain in the {@code infrastructure} layer.
 * It depends on JSQLParser, which is an infrastructure concern.
 * The domain layer ({@code com.schemasync.domain}) must never import this class.
 *
 * <h3>Detected Operations</h3>
 * <ul>
 *   <li>{@code DROP TABLE} → {@link Severity#BREAKING}</li>
 *   <li>{@code ALTER TABLE ... DROP COLUMN} → {@link Severity#BREAKING}</li>
 *   <li>{@code TRUNCATE TABLE} → {@link Severity#WARNING}</li>
 * </ul>
 */
public class DestructiveOperationDetector {

    /**
     * Analyses a list of parsed SQL statements and returns all risk violations found.
     *
     * @param statements zero-indexed list of parsed SQL statements; must not be {@code null}
     * @return list of violations; empty if no destructive operations detected
     */
    public List<RiskViolation> detect(List<Statement> statements) {
        Objects.requireNonNull(statements, "statements must not be null");

        List<RiskViolation> violations = new ArrayList<>();

        for (int i = 0; i < statements.size(); i++) {
            Statement stmt = statements.get(i);
            violations.addAll(detectInStatement(stmt, i));
        }

        return List.copyOf(violations);
    }

    /**
     * Analyses a single statement at the given index.
     */
    private List<RiskViolation> detectInStatement(Statement statement, int statementIndex) {
        List<RiskViolation> violations = new ArrayList<>();

        if (statement instanceof Drop drop) {
            violations.addAll(handleDrop(drop, statementIndex));
        } else if (statement instanceof Truncate truncate) {
            violations.addAll(handleTruncate(truncate, statementIndex));
        } else if (statement instanceof Alter alter) {
            violations.addAll(handleAlter(alter, statementIndex));
        }

        return violations;
    }

    // ── DROP ─────────────────────────────────────────────────────────────

    private List<RiskViolation> handleDrop(Drop drop, int index) {
        String type = drop.getType() != null ? drop.getType().toUpperCase() : "";

        if ("TABLE".equals(type)) {
            String tableName = drop.getName() != null ? drop.getName().getName() : "unknown";
            return List.of(new RiskViolation(
                    index,
                    drop.toString(),
                    Severity.BREAKING,
                    "DROP TABLE '%s' permanently removes the table and all its data. "
                            .formatted(tableName)
                            + "This operation is irreversible without a backup."
            ));
        }

        return List.of();
    }

    // ── TRUNCATE ─────────────────────────────────────────────────────────

    private List<RiskViolation> handleTruncate(Truncate truncate, int index) {
        String tableName = truncate.getTable() != null
                ? truncate.getTable().getName()
                : "unknown";

        return List.of(new RiskViolation(
                index,
                truncate.toString(),
                Severity.WARNING,
                "TRUNCATE TABLE '%s' removes all rows without logging individual row deletions. "
                        .formatted(tableName)
                        + "Can be wrapped in a transaction but is generally risky in migrations."
        ));
    }

    // ── ALTER TABLE ───────────────────────────────────────────────────────

    private List<RiskViolation> handleAlter(Alter alter, int index) {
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

                violations.add(new RiskViolation(
                        index,
                        alter.toString(),
                        Severity.BREAKING,
                        "ALTER TABLE '%s' DROP COLUMN '%s' permanently removes the column and all its data. "
                                .formatted(tableName, columnName)
                                + "This operation is irreversible without a backup."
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
