package com.schemasync.presentation.controller;

import com.schemasync.application.usecase.AnalyzeAndPersistMigrationUseCase;
import com.schemasync.domain.model.MigrationAnalysisRecord;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/projects/{projectId}/migrations")
public class MigrationController {

    private static final long MAX_FILE_SIZE_BYTES = 1024 * 1024; // 1 MB

    private final AnalyzeAndPersistMigrationUseCase analyzeUseCase;

    public MigrationController(AnalyzeAndPersistMigrationUseCase analyzeUseCase) {
        this.analyzeUseCase = analyzeUseCase;
    }

    @PostMapping(value = "/analyze", consumes = "multipart/form-data")
    public ResponseEntity<MigrationAnalysisRecord> analyzeMigration(
            @PathVariable UUID projectId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "rowCount", required = false, defaultValue = "0") long rowCount,
            @RequestParam(value = "version", required = false, defaultValue = "V1") String version,
            @RequestParam(value = "description", required = false, defaultValue = "Migration") String description
    ) throws IOException {
        validateSqlFile(file);

        UUID userId = SecurityContextHelper.getCurrentUserId();
        String script = new String(file.getBytes(), StandardCharsets.UTF_8);

        MigrationAnalysisRecord record = analyzeUseCase.analyzeAndPersist(userId, projectId, version, description, script, rowCount);
        return ResponseEntity.ok(record);
    }

    @GetMapping
    public ResponseEntity<List<MigrationAnalysisRecord>> getHistory(@PathVariable UUID projectId) {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        return ResponseEntity.ok(analyzeUseCase.getHistory(userId, projectId));
    }

    private void validateSqlFile(MultipartFile file) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".sql")) {
            throw new IllegalArgumentException("Only .sql files are accepted");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size exceeds the 1 MB limit");
        }
    }
}
