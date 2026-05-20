package com.schemasync.infrastructure.persistence;

import com.schemasync.domain.model.Migration;
import com.schemasync.domain.port.MigrationRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adapter that implements the domain port {@link MigrationRepository}
 * using Spring Data JPA ({@link MigrationJpaRepository}).
 * <p>
 * This class is responsible for mapping between domain objects ({@link Migration})
 * and JPA entities ({@link MigrationEntity}).
 */
@Repository
public class MigrationRepositoryAdapter implements MigrationRepository {

    private final MigrationJpaRepository jpaRepository;

    public MigrationRepositoryAdapter(MigrationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Migration save(Migration migration) {
        MigrationEntity entity = toEntity(migration);
        MigrationEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Migration> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Migration> findAllOrderedByVersion() {
        return jpaRepository.findAllOrderedByVersion()
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<Migration> findByVersion(String version) {
        return jpaRepository.findByVersion(version).map(this::toDomain);
    }

    // ── Mapping ───────────────────────────────────────────────────────────

    private MigrationEntity toEntity(Migration domain) {
        return new MigrationEntity(
                domain.getId(),
                domain.getVersion(),
                domain.getDescription(),
                domain.getScript(),
                domain.getChecksum(),
                domain.getStatus().name(),
                domain.getAppliedAt(),
                domain.getCreatedAt()
        );
    }

    private Migration toDomain(MigrationEntity entity) {
        return new Migration(
                entity.getId(),
                entity.getVersion(),
                entity.getDescription(),
                entity.getScript(),
                entity.getChecksum(),
                Migration.Status.valueOf(entity.getStatus()),
                entity.getAppliedAt(),
                entity.getCreatedAt()
        );
    }
}
