package com.schemasync.application.usecase;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.port.MigrationRepository;
import com.schemasync.domain.service.MigrationAnalysisService;

import java.util.Objects;
import java.util.UUID;

/**
 * Application use case: analyse a stored migration for risk violations.
 * <p>
 * This class is the entry point from any delivery mechanism (REST, CLI, etc.)
 * into the domain logic. It:
 * <ol>
 *   <li>Loads the {@link Migration} from the repository</li>
 *   <li>Delegates analysis to {@link MigrationAnalysisService}</li>
 *   <li>Returns the {@link MigrationAnalysis} result</li>
 * </ol>
 * Persistence of the analysis result is out of scope for Sprint 1.
 */
public class AnalyzeMigrationUseCase {

    private final MigrationRepository migrationRepository;
    private final MigrationAnalysisService analysisService;

    public AnalyzeMigrationUseCase(
            MigrationRepository migrationRepository,
            MigrationAnalysisService analysisService
    ) {
        this.migrationRepository = Objects.requireNonNull(migrationRepository);
        this.analysisService = Objects.requireNonNull(analysisService);
    }

    /**
     * Executes the use case: load a migration by id and analyse it.
     *
     * @param migrationId the UUID of the migration to analyse
     * @param rowCount    the estimated number of rows in the affected table
     * @return {@link MigrationAnalysis} with all risk violations
     * @throws MigrationNotFoundException if no migration exists with the given id
     */
    public MigrationAnalysis execute(UUID migrationId, long rowCount) {
        Objects.requireNonNull(migrationId, "migrationId must not be null");

        Migration migration = migrationRepository.findById(migrationId)
                .orElseThrow(() -> new MigrationNotFoundException(migrationId));

        return analysisService.analyse(migration, rowCount);
    }

    /**
     * Convenience overload: directly analyse a {@link Migration} object
     * without requiring prior persistence.
     */
    public MigrationAnalysis execute(Migration migration, long rowCount) {
        Objects.requireNonNull(migration, "migration must not be null");
        return analysisService.analyse(migration, rowCount);
    }

    // ── Inner exception ───────────────────────────────────────────────────

    public static class MigrationNotFoundException extends RuntimeException {
        public MigrationNotFoundException(UUID id) {
            super("Migration not found: " + id);
        }
    }
}
