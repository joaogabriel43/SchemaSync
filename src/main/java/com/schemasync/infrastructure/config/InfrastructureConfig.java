package com.schemasync.infrastructure.config;

import com.schemasync.application.usecase.AnalyzeMigrationUseCase;
import com.schemasync.domain.port.MigrationRepository;
import com.schemasync.domain.service.MigrationAnalysisService;
import com.schemasync.infrastructure.parser.DestructiveOperationDetector;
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

    /**
     * Wires the infrastructure {@link DestructiveOperationDetector} — no domain dependency.
     */
    @Bean
    public DestructiveOperationDetector destructiveOperationDetector() {
        return new DestructiveOperationDetector();
    }

    /**
     * Wires the domain service with its infrastructure-provided parser.
     * {@link SqlMigrationParser} is annotated with @Component so Spring auto-discovers it,
     * but we inject it here to make the wiring explicit and testable.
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
