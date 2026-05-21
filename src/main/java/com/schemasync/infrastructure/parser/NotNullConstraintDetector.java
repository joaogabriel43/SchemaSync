package com.schemasync.infrastructure.parser;

import com.schemasync.application.port.OperationType;
import com.schemasync.application.port.RiskDetectorHandler;
import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.Statements;
import net.sf.jsqlparser.statement.alter.Alter;
import net.sf.jsqlparser.statement.alter.AlterExpression;

import java.util.ArrayList;
import java.util.List;

public class NotNullConstraintDetector extends RiskDetectorHandler {

    private final LockTimeEstimator lockTimeEstimator;

    public NotNullConstraintDetector(LockTimeEstimator lockTimeEstimator) {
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
                if (stmt instanceof Alter alter) {
                    violations.addAll(handleAlter(alter, i, rowCount));
                }
            }
        } catch (Exception e) {
            // Ignored
        }
        return violations;
    }

    private List<RiskViolation> handleAlter(Alter alter, int index, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();

        if (alter.getAlterExpressions() == null) {
            return violations;
        }

        for (AlterExpression expression : alter.getAlterExpressions()) {
            String expStr = expression.toString().toUpperCase();
            
            // In PostgreSQL, adding NOT NULL to an existing column requires scanning the whole table.
            // If there's no DEFAULT, and it's just SET NOT NULL.
            if (expStr.contains("SET NOT NULL")) {
                String tableName = alter.getTable() != null ? alter.getTable().getName() : "unknown";
                String columnName = expression.getColumnName() != null ? expression.getColumnName() : "unknown";
                
                long lockTime = lockTimeEstimator.estimate(OperationType.SET_NOT_NULL, rowCount);
                // Severe problem if large table
                Severity severity = rowCount > 1_000_000 ? Severity.BREAKING : Severity.WARNING;

                violations.add(new RiskViolation(
                        index,
                        alter.toString(),
                        severity,
                        "ALTER TABLE '%s' ALTER COLUMN '%s' SET NOT NULL requires a full table scan. "
                                .formatted(tableName, columnName)
                                + "This will block writes on large tables.",
                        lockTime
                ));
            }
        }

        return violations;
    }
}
