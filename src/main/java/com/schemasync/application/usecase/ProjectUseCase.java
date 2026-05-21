package com.schemasync.application.usecase;

import com.schemasync.domain.model.Project;
import com.schemasync.domain.port.ProjectRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ProjectUseCase {

    private final ProjectRepository projectRepository;

    public ProjectUseCase(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    public Project createProject(UUID userId, String name) {
        Project project = Project.create(userId, name);
        return projectRepository.save(project);
    }

    public List<Project> listProjects(UUID userId) {
        return projectRepository.findAllByUserId(userId);
    }

    public Project getProject(UUID userId, UUID projectId) {
        Project project = projectRepository.findById(projectId)
            .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        if (!project.getUserId().equals(userId)) {
            throw new SecurityException("Unauthorized access to project");
        }
        return project;
    }
}
