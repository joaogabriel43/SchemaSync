package com.schemasync.domain.port;

import com.schemasync.domain.model.MigrationAnalysisRecord;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MigrationAnalysisRecordRepository {
    MigrationAnalysisRecord save(MigrationAnalysisRecord record);
    Optional<MigrationAnalysisRecord> findById(UUID id);
    List<MigrationAnalysisRecord> findAllByProjectId(UUID projectId);
}
