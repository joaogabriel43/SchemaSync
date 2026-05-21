package com.schemasync.domain.service;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.port.MigrationParser;

import java.util.Objects;

/**
 * Domain service that coordinates migration analysis.
 * <p>
 * This service is intentionally kept thin — it delegates actual parsing to
 * the {@link MigrationParser} port, which is implemented in the infrastructure layer.
 * The domain service contains only domain-level logic and validation.
 */
public class MigrationAnalysisService {

    private final MigrationParser migrationParser;

    public MigrationAnalysisService(MigrationParser migrationParser) {
        this.migrationParser = Objects.requireNonNull(migrationParser, "migrationParser must not be null");
    }

    /**
     * Analyses the given migration script for risk violations.
     *
     * @param migration the migration to analyse; must not be {@code null}
     * @param rowCount  estimated number of rows in the affected table(s)
     * @return a {@link MigrationAnalysis} containing all violations found
     * @throws IllegalArgumentException if the migration script is blank
     */
    public MigrationAnalysis analyse(Migration migration, long rowCount) {
        Objects.requireNonNull(migration, "migration must not be null");
        if (migration.getScript() == null || migration.getScript().isBlank()) {
            throw new IllegalArgumentException(
                    "Migration script must not be blank: " + migration.getId());
        }
        return migrationParser.parse(migration, rowCount);
    }
}
