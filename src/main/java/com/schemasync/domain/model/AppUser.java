package com.schemasync.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class AppUser {
    private final UUID id;
    private final String username;
    private final String password;
    private final Instant createdAt;

    public AppUser(UUID id, String username, String password, Instant createdAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.username = Objects.requireNonNull(username, "username must not be null");
        this.password = Objects.requireNonNull(password, "password must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
    }

    public static AppUser create(String username, String password) {
        return new AppUser(UUID.randomUUID(), username, password, Instant.now());
    }

    public UUID getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public Instant getCreatedAt() { return createdAt; }
}
