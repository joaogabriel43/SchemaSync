package com.schemasync.application.usecase;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.model.MigrationAnalysisRecord;
import com.schemasync.domain.port.MigrationAnalysisRecordRepository;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AnalyzeAndPersistMigrationUseCase {

    private final AnalyzeMigrationUseCase analyzeMigrationUseCase;
    private final MigrationAnalysisRecordRepository analysisRecordRepository;
    private final ProjectUseCase projectUseCase;

    public AnalyzeAndPersistMigrationUseCase(
            AnalyzeMigrationUseCase analyzeMigrationUseCase,
            MigrationAnalysisRecordRepository analysisRecordRepository,
            ProjectUseCase projectUseCase
    ) {
        this.analyzeMigrationUseCase = analyzeMigrationUseCase;
        this.analysisRecordRepository = analysisRecordRepository;
        this.projectUseCase = projectUseCase;
    }

    public MigrationAnalysisRecord analyzeAndPersist(UUID userId, UUID projectId, String version, String description, String script, long rowCount) {
        projectUseCase.getProject(userId, projectId); // validates tenant

        String checksum = sha256(script);
        Migration migration = Migration.create(version, description, script, checksum);
        MigrationAnalysis analysis = analyzeMigrationUseCase.execute(migration, rowCount);

        MigrationAnalysisRecord record = MigrationAnalysisRecord.create(projectId, migration, analysis);
        return analysisRecordRepository.save(record);
    }

    public List<MigrationAnalysisRecord> getHistory(UUID userId, UUID projectId) {
        projectUseCase.getProject(userId, projectId); // validates tenant
        return analysisRecordRepository.findAllByProjectId(projectId);
    }

    private static String sha256(String input) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
