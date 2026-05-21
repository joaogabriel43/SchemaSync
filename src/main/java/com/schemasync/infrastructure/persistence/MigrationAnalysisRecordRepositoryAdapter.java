package com.schemasync.infrastructure.persistence;

import com.schemasync.domain.model.MigrationAnalysisRecord;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import com.schemasync.domain.port.MigrationAnalysisRecordRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class MigrationAnalysisRecordRepositoryAdapter implements MigrationAnalysisRecordRepository {

    private final MigrationAnalysisRecordJpaRepository jpaRepository;

    public MigrationAnalysisRecordRepositoryAdapter(MigrationAnalysisRecordJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public MigrationAnalysisRecord save(MigrationAnalysisRecord record) {
        List<RiskViolationRecordEntity> violations = record.getViolations().stream()
                .map(v -> new RiskViolationRecordEntity(
                        UUID.randomUUID(),
                        v.statementIndex(),
                        v.originalSql(),
                        v.severity().name(),
                        v.description(),
                        v.estimatedLockTimeMs(),
                        Instant.now()
                ))
                .collect(Collectors.toList());

        MigrationAnalysisRecordEntity entity = new MigrationAnalysisRecordEntity(
                record.getId(),
                record.getProjectId(),
                record.getVersion(),
                record.getDescription(),
                record.getScript(),
                record.getOverallSeverity().name(),
                violations,
                record.getCreatedAt()
        );

        jpaRepository.save(entity);
        return record;
    }

    @Override
    public Optional<MigrationAnalysisRecord> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<MigrationAnalysisRecord> findAllByProjectId(UUID projectId) {
        return jpaRepository.findAllByProjectId(projectId).stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    private MigrationAnalysisRecord toDomain(MigrationAnalysisRecordEntity e) {
        List<RiskViolation> domainViolations = e.getViolations().stream()
                .map(v -> new RiskViolation(
                        v.getStatementIndex(),
                        v.getOriginalSql(),
                        Severity.valueOf(v.getSeverity()),
                        v.getDescription(),
                        v.getEstimatedLockTimeMs()
                ))
                .collect(Collectors.toList());

        return new MigrationAnalysisRecord(
                e.getId(),
                e.getProjectId(),
                e.getVersion(),
                e.getDescription(),
                e.getScript(),
                Severity.valueOf(e.getOverallSeverity()),
                domainViolations,
                e.getCreatedAt()
        );
    }
}
