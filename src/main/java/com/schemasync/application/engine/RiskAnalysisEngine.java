package com.schemasync.application.engine;

import com.schemasync.application.port.RiskDetectorHandler;
import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;

import java.util.List;

/**
 * Orchestrates the execution of the SQL risk detection chain.
 */
public class RiskAnalysisEngine {

    private final RiskDetectorHandler head;

    public RiskAnalysisEngine(RiskDetectorHandler head) {
        this.head = head;
    }

    /**
     * Executes the detection chain on the given migration.
     *
     * @param migration the migration to analyse
     * @param rowCount  estimated rows
     * @return list of all violations found
     */
    public List<RiskViolation> analyze(Migration migration, long rowCount) {
        if (head == null) {
            return List.of();
        }
        return head.handle(migration, rowCount);
    }
}
