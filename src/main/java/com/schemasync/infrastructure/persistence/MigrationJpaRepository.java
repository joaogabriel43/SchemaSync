package com.schemasync.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link MigrationEntity}.
 * <p>
 * This is an infrastructure concern. The domain uses {@link com.schemasync.domain.port.MigrationRepository}
 * as the port — this is the adapter that implements it.
 */
public interface MigrationJpaRepository extends JpaRepository<MigrationEntity, UUID> {

    @Query("SELECT m FROM MigrationEntity m ORDER BY m.version ASC")
    List<MigrationEntity> findAllOrderedByVersion();

    Optional<MigrationEntity> findByVersion(String version);
}
