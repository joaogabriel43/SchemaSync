package com.schemasync.infrastructure.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface MigrationAnalysisRecordJpaRepository extends JpaRepository<MigrationAnalysisRecordEntity, UUID> {

    @EntityGraph(attributePaths = "violations")
    List<MigrationAnalysisRecordEntity> findAllByProjectId(UUID projectId);
}
