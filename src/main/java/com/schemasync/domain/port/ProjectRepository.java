package com.schemasync.domain.port;

import com.schemasync.domain.model.Project;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository {
    Project save(Project project);
    Optional<Project> findById(UUID id);
    List<Project> findAllByUserId(UUID userId);
}
