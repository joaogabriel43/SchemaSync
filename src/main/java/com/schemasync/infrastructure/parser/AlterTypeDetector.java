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

public class AlterTypeDetector extends RiskDetectorHandler {

    private final LockTimeEstimator lockTimeEstimator;

    public AlterTypeDetector(LockTimeEstimator lockTimeEstimator) {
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
            // Parser failures caught earlier
        }
        return violations;
    }

    private List<RiskViolation> handleAlter(Alter alter, int index, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();

        if (alter.getAlterExpressions() == null) {
            return violations;
        }

        for (AlterExpression expression : alter.getAlterExpressions()) {
            if (expression.getColDataTypeList() != null && !expression.getColDataTypeList().isEmpty()) {
                String tableName = alter.getTable() != null ? alter.getTable().getName() : "unknown";
                String columnName = expression.getColumnName() != null ? expression.getColumnName() : "unknown";
                
                // If it's just ADD COLUMN with a data type, it's not an ALTER COLUMN TYPE.
                // In JSQLParser, ALTER TABLE ALTER COLUMN TYPE is represented with operation == null or ALTER
                // Let's assume if it has column name and data type, and it's not an ADD COLUMN.
                // Wait, ADD COLUMN has operation == ADD.
                if (expression.getOperation() == null || expression.getOperation() == net.sf.jsqlparser.statement.alter.AlterOperation.ALTER) {
                    long lockTime = lockTimeEstimator.estimate(OperationType.ALTER_TYPE, rowCount);
                    // Usually rewriting a table > 1M rows is a severe problem
                    Severity severity = rowCount > 1_000_000 ? Severity.BREAKING : Severity.WARNING;

                    violations.add(new RiskViolation(
                            index,
                            alter.toString(),
                            severity,
                            "ALTER TABLE '%s' ALTER COLUMN '%s' TYPE requires a full table rewrite. "
                                    .formatted(tableName, columnName)
                                    + "This will hold an ACCESS EXCLUSIVE lock and block all reads and writes.",
                            lockTime
                    ));
                }
            }
        }

        return violations;
    }
}
