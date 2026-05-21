package com.schemasync.application.usecase;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.model.MigrationAnalysis;
import com.schemasync.domain.model.RiskViolation;
import com.schemasync.domain.model.Severity;
import com.schemasync.domain.port.MigrationRepository;
import com.schemasync.domain.service.MigrationAnalysisService;
import com.schemasync.domain.port.MigrationParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link AnalyzeMigrationUseCase}.
 * Uses Mockito to mock the domain ports — no Spring context loaded.
 */
@DisplayName("AnalyzeMigrationUseCase")
class AnalyzeMigrationUseCaseTest {

    private MigrationRepository mockRepository;
    private MigrationParser mockParser;
    private AnalyzeMigrationUseCase useCase;

    @BeforeEach
    void setUp() {
        mockRepository = mock(MigrationRepository.class);
        mockParser = mock(MigrationParser.class);
        MigrationAnalysisService analysisService = new MigrationAnalysisService(mockParser);
        useCase = new AnalyzeMigrationUseCase(mockRepository, analysisService);
    }

    private Migration buildMigration(UUID id) {
        return new Migration(
                id,
                "V1__test",
                "Test migration",
                "DROP TABLE orders;",
                "abc123",
                Migration.Status.PENDING,
                null,
                Instant.now()
        );
    }

    // ── execute(UUID) ──────────────────────────────────────────────────────

    @Test
    @DisplayName("execute(UUID, rowCount) — found migration → returns analysis from parser")
    void executeById_migrationFound_shouldReturnAnalysis() {
        UUID id = UUID.randomUUID();
        Migration migration = buildMigration(id);
        MigrationAnalysis expectedAnalysis = new MigrationAnalysis(id,
                List.of(new RiskViolation(0, "DROP TABLE orders;", Severity.BREAKING, "desc", 10L)));

        when(mockRepository.findById(id)).thenReturn(Optional.of(migration));
        when(mockParser.parse(migration, 100L)).thenReturn(expectedAnalysis);

        MigrationAnalysis result = useCase.execute(id, 100L);

        assertThat(result).isEqualTo(expectedAnalysis);
        assertThat(result.hasBreakingChanges()).isTrue();
        verify(mockRepository).findById(id);
        verify(mockParser).parse(migration, 100L);
    }

    @Test
    @DisplayName("execute(UUID, rowCount) — migration not found → throws MigrationNotFoundException")
    void executeById_notFound_shouldThrowNotFoundException() {
        UUID id = UUID.randomUUID();
        when(mockRepository.findById(id)).thenReturn(Optional.empty());

        assertThatExceptionOfType(AnalyzeMigrationUseCase.MigrationNotFoundException.class)
                .isThrownBy(() -> useCase.execute(id, 100L))
                .withMessageContaining(id.toString());

        verify(mockParser, never()).parse(any(), anyLong());
    }

    @Test
    @DisplayName("execute(UUID, rowCount) — null id → throws NullPointerException")
    void executeById_nullId_shouldThrowNPE() {
        assertThatNullPointerException()
                .isThrownBy(() -> useCase.execute((UUID) null, 100L));
    }

    // ── execute(Migration, rowCount) ─────────────────────────────────────────────────

    @Test
    @DisplayName("execute(Migration, rowCount) — delegates directly to analysis service")
    void executeMigration_shouldDelegateToAnalysisService() {
        UUID id = UUID.randomUUID();
        Migration migration = buildMigration(id);
        MigrationAnalysis expected = new MigrationAnalysis(id, List.of());

        when(mockParser.parse(migration, 100L)).thenReturn(expected);

        MigrationAnalysis result = useCase.execute(migration, 100L);

        assertThat(result).isEqualTo(expected);
        assertThat(result.isSafe()).isTrue();
        verify(mockParser).parse(migration, 100L);
        verifyNoInteractions(mockRepository);
    }

    @Test
    @DisplayName("execute(Migration, rowCount) — null migration → throws NullPointerException")
    void executeMigration_null_shouldThrowNPE() {
        assertThatNullPointerException()
                .isThrownBy(() -> useCase.execute((Migration) null, 100L));
    }

    @Test
    @DisplayName("execute(Migration) — blank script → throws IllegalArgumentException from service")
    void executeMigration_blankScript_shouldThrowIllegalArgument() {
        Migration blankScript = new Migration(
                UUID.randomUUID(), "V1__blank", "desc", "   ", "hash",
                Migration.Status.PENDING, null, Instant.now()
        );

        assertThatIllegalArgumentException()
                .isThrownBy(() -> useCase.execute(blankScript, 100L))
                .withMessageContaining("script must not be blank");
    }
}
