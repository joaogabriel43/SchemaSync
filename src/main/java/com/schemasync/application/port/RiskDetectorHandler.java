package com.schemasync.application.port;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.RiskViolation;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for the Chain of Responsibility for SQL detection rules.
 * <p>
 * Implementations of this class will reside in the infrastructure layer
 * and use a specific SQL parser (e.g., JSQLParser) to analyse the Migration script.
 */
public abstract class RiskDetectorHandler {

    private RiskDetectorHandler next;

    /**
     * Sets the next handler in the chain.
     */
    public void setNext(RiskDetectorHandler next) {
        this.next = next;
    }

    /**
     * Executes this handler's detection logic and propagates to the next in the chain.
     *
     * @param migration the migration to analyse
     * @param rowCount  estimated number of rows in the affected table
     * @return a combined list of all {@link RiskViolation}s found
     */
    public List<RiskViolation> handle(Migration migration, long rowCount) {
        List<RiskViolation> violations = new ArrayList<>();
        
        List<RiskViolation> detected = doDetect(migration, rowCount);
        if (detected != null) {
            violations.addAll(detected);
        }

        if (next != null) {
            violations.addAll(next.handle(migration, rowCount));
        }

        return violations;
    }

    /**
     * Implementing classes must provide the specific detection logic.
     *
     * @param migration the migration to analyse
     * @param rowCount  estimated number of rows in the affected table
     * @return list of violations found by this specific detector
     */
    protected abstract List<RiskViolation> doDetect(Migration migration, long rowCount);
}
