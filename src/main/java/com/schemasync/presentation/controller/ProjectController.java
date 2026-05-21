package com.schemasync.presentation.controller;

import com.schemasync.application.usecase.ProjectUseCase;
import com.schemasync.domain.model.Project;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectUseCase projectUseCase;

    public ProjectController(ProjectUseCase projectUseCase) {
        this.projectUseCase = projectUseCase;
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request) {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        Project project = projectUseCase.createProject(userId, request.name());
        return ResponseEntity.ok(new ProjectResponse(project.getId(), project.getName()));
    }

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> listProjects() {
        UUID userId = SecurityContextHelper.getCurrentUserId();
        List<ProjectResponse> responses = projectUseCase.listProjects(userId).stream()
                .map(p -> new ProjectResponse(p.getId(), p.getName()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    public record ProjectRequest(@NotBlank(message = "Project name is required") @Size(max = 100) String name) {}
    public record ProjectResponse(UUID id, String name) {}
}
