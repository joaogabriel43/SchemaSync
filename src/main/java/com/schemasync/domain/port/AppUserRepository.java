package com.schemasync.domain.port;

import com.schemasync.domain.model.AppUser;
import java.util.Optional;
import java.util.UUID;

public interface AppUserRepository {
    AppUser save(AppUser user);
    Optional<AppUser> findByUsername(String username);
    Optional<AppUser> findById(UUID id);
}
