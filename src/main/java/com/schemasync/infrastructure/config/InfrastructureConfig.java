package com.schemasync.infrastructure.config;

import com.schemasync.application.engine.RiskAnalysisEngine;
import com.schemasync.application.service.LockTimeEstimator;
import com.schemasync.application.usecase.AnalyzeMigrationUseCase;
import com.schemasync.domain.port.MigrationRepository;
import com.schemasync.domain.service.MigrationAnalysisService;
import com.schemasync.infrastructure.parser.AlterTypeDetector;
import com.schemasync.infrastructure.parser.DestructiveOperationDetector;
import com.schemasync.infrastructure.parser.IndexWithoutConcurrentDetector;
import com.schemasync.infrastructure.parser.NotNullConstraintDetector;
import com.schemasync.infrastructure.parser.RenamingDetector;
import com.schemasync.infrastructure.parser.SqlMigrationParser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration that wires infrastructure adapters to domain ports.
 * <p>
 * This class is the composition root for the domain + application layers.
 * It keeps framework annotations out of the domain by manually constructing
 * domain objects and injecting their infrastructure dependencies.
 */
@Configuration
public class InfrastructureConfig {

    @Bean
    public LockTimeEstimator lockTimeEstimator() {
        return new LockTimeEstimator();
    }

    @Bean
    public RiskAnalysisEngine riskAnalysisEngine(LockTimeEstimator lockTimeEstimator) {
        // Create detectors
        DestructiveOperationDetector d1 = new DestructiveOperationDetector(lockTimeEstimator);
        AlterTypeDetector d2 = new AlterTypeDetector(lockTimeEstimator);
        NotNullConstraintDetector d3 = new NotNullConstraintDetector(lockTimeEstimator);
        IndexWithoutConcurrentDetector d4 = new IndexWithoutConcurrentDetector(lockTimeEstimator);
        RenamingDetector d5 = new RenamingDetector(lockTimeEstimator);

        // Chain them
        d1.setNext(d2);
        d2.setNext(d3);
        d3.setNext(d4);
        d4.setNext(d5);

        // Return engine with head of the chain
        return new RiskAnalysisEngine(d1);
    }

    /**
     * Wires the domain service with its infrastructure-provided parser.
     */
    @Bean
    public MigrationAnalysisService migrationAnalysisService(SqlMigrationParser parser) {
        return new MigrationAnalysisService(parser);
    }

    /**
     * Wires the application use case with domain service + repository port.
     */
    @Bean
    public AnalyzeMigrationUseCase analyzeMigrationUseCase(
            MigrationRepository migrationRepository,
            MigrationAnalysisService analysisService
    ) {
        return new AnalyzeMigrationUseCase(migrationRepository, analysisService);
    }
}
