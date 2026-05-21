package com.schemasync.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Project {
    private final UUID id;
    private final UUID userId;
    private final String name;
    private final Instant createdAt;

    public Project(UUID id, UUID userId, String name, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static Project create(UUID userId, String name) {
        return new Project(UUID.randomUUID(), userId, name, Instant.now());
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getName() { return name; }
    public Instant getCreatedAt() { return createdAt; }
}
