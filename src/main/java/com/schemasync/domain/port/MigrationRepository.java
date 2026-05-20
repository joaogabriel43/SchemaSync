package com.schemasync.domain.port;

import com.schemasync.domain.model.Migration;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Port for persisting and retrieving {@link Migration} aggregate roots.
 * <p>
 * Implementations live in {@code infrastructure/persistence}.
 * The domain layer depends only on this interface.
 */
public interface MigrationRepository {

    /**
     * Persists a new or updated migration.
     *
     * @param migration the migration to save; must not be {@code null}
     * @return the saved migration (may differ if persistence assigns fields)
     */
    Migration save(Migration migration);

    /**
     * Finds a migration by its unique identifier.
     *
     * @param id the migration UUID
     * @return an {@link Optional} containing the migration, or empty if not found
     */
    Optional<Migration> findById(UUID id);

    /**
     * Returns all persisted migrations ordered by version ascending.
     */
    List<Migration> findAllOrderedByVersion();

    /**
     * Finds a migration by its version string (e.g., "V1__add_users").
     */
    Optional<Migration> findByVersion(String version);
}
