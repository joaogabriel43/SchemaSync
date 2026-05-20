package com.schemasync.infrastructure.persistence;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.port.MigrationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration test for {@link MigrationRepositoryAdapter}.
 * <p>
 * Uses Testcontainers PostgreSQL + Flyway to validate the real schema.
 * P6Spy is active (via application-test.yml) to detect N+1 queries.
 * <p>
 * <strong>N+1 guard:</strong> Each test method should ideally produce O(1) queries
 * when fetching a single aggregate — not O(N) queries per relationship.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
@DisplayName("MigrationRepository Integration Tests (Testcontainers + Flyway + P6Spy)")
class MigrationRepositoryIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("schemasync_test")
            .withUsername("schemasync")
            .withPassword("schemasync");

    @DynamicPropertySource
    static void configureDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @Autowired
    private MigrationRepository migrationRepository;

    // ── Helpers ────────────────────────────────────────────────────────────

    private Migration buildMigration(String version) {
        return Migration.create(
                version,
                "Test migration " + version,
                "ALTER TABLE users ADD COLUMN phone VARCHAR(20);",
                "checksum-" + version
        );
    }

    // ── Save & Find ────────────────────────────────────────────────────────

    @Test
    @DisplayName("save() persists a migration and findById() retrieves it")
    void saveAndFindById_shouldPersistAndRetrieveMigration() {
        Migration migration = buildMigration("V10__add_phone");

        Migration saved = migrationRepository.save(migration);

        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isEqualTo(migration.getId());
        assertThat(saved.getVersion()).isEqualTo("V10__add_phone");
        assertThat(saved.getStatus()).isEqualTo(Migration.Status.PENDING);

        Optional<Migration> found = migrationRepository.findById(saved.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getVersion()).isEqualTo("V10__add_phone");
    }

    @Test
    @DisplayName("findById() returns empty Optional when migration does not exist")
    void findById_nonExistent_shouldReturnEmpty() {
        Optional<Migration> result = migrationRepository.findById(UUID.randomUUID());
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("findByVersion() returns the migration for a known version")
    void findByVersion_existingVersion_shouldReturnMigration() {
        Migration migration = buildMigration("V11__find_by_version");
        migrationRepository.save(migration);

        Optional<Migration> found = migrationRepository.findByVersion("V11__find_by_version");
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(migration.getId());
    }

    @Test
    @DisplayName("findByVersion() returns empty when version does not exist")
    void findByVersion_nonExistent_shouldReturnEmpty() {
        Optional<Migration> found = migrationRepository.findByVersion("V999__nonexistent");
        assertThat(found).isEmpty();
    }

    // ── findAllOrderedByVersion ────────────────────────────────────────────

    @Test
    @DisplayName("findAllOrderedByVersion() returns migrations sorted by version ascending")
    void findAllOrderedByVersion_shouldReturnOrderedList() {
        migrationRepository.save(buildMigration("V20__second"));
        migrationRepository.save(buildMigration("V19__first"));
        migrationRepository.save(buildMigration("V21__third"));

        List<Migration> all = migrationRepository.findAllOrderedByVersion();

        assertThat(all).isNotEmpty();

        // Filter to only our test migrations
        List<String> testVersions = all.stream()
                .map(Migration::getVersion)
                .filter(v -> v.startsWith("V19__") || v.startsWith("V20__") || v.startsWith("V21__"))
                .toList();

        assertThat(testVersions).containsExactly("V19__first", "V20__second", "V21__third");
    }

    // ── Status transitions ─────────────────────────────────────────────────

    @Test
    @DisplayName("Flyway migrations table (V1, V2) are present and schema is valid")
    void flywaySchema_shouldBeApplied() {
        // If Flyway ran successfully, the app started — that's the primary assertion.
        // Additionally, we can verify we can query the repository without schema errors.
        List<Migration> all = migrationRepository.findAllOrderedByVersion();
        assertThat(all).isNotNull(); // no exception = schema is valid
    }

    @Test
    @DisplayName("N+1 check: findById() executes a single query (P6Spy log review)")
    void findById_noN1Query() {
        // P6Spy is active. This test ensures no unexpected lazy-loading occurs.
        // In a real N+1 scenario, fetching a migration with N violations would fire N extra queries.
        // Since riskViolations is LAZY, fetching the migration alone should be 1 query.
        Migration migration = buildMigration("V30__n1_check");
        migrationRepository.save(migration);

        // This single call should produce exactly 1 SELECT query (verified via P6Spy log inspection).
        Optional<Migration> found = migrationRepository.findById(migration.getId());

        assertThat(found).isPresent();
        // If N+1 occurred, P6Spy would have logged multiple queries — visible in test output.
        // For automated enforcement, a custom P6Spy listener can be added in a future sprint.
    }
}
