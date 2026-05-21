package com.schemasync.infrastructure.persistence;

import com.schemasync.domain.model.Project;
import com.schemasync.domain.port.ProjectRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class ProjectRepositoryAdapter implements ProjectRepository {

    private final ProjectJpaRepository jpaRepository;

    public ProjectRepositoryAdapter(ProjectJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Project save(Project project) {
        ProjectEntity entity = new ProjectEntity(project.getId(), project.getUserId(), project.getName(), project.getCreatedAt());
        jpaRepository.save(entity);
        return project;
    }

    @Override
    public Optional<Project> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(e -> new Project(e.getId(), e.getUserId(), e.getName(), e.getCreatedAt()));
    }

    @Override
    public List<Project> findAllByUserId(UUID userId) {
        return jpaRepository.findAllByUserId(userId).stream()
                .map(e -> new Project(e.getId(), e.getUserId(), e.getName(), e.getCreatedAt()))
                .collect(Collectors.toList());
    }
}
