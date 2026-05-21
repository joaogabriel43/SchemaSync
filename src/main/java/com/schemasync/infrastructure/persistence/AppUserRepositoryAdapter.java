package com.schemasync.infrastructure.persistence;

import com.schemasync.domain.model.AppUser;
import com.schemasync.domain.port.AppUserRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class AppUserRepositoryAdapter implements AppUserRepository {

    private final UserJpaRepository jpaRepository;

    public AppUserRepositoryAdapter(UserJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public AppUser save(AppUser user) {
        UserEntity entity = new UserEntity(user.getId(), user.getUsername(), user.getPassword(), user.getCreatedAt());
        jpaRepository.save(entity);
        return user;
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return jpaRepository.findByUsername(username)
                .map(e -> new AppUser(e.getId(), e.getUsername(), e.getPassword(), e.getCreatedAt()));
    }

    @Override
    public Optional<AppUser> findById(UUID id) {
        return jpaRepository.findById(id)
                .map(e -> new AppUser(e.getId(), e.getUsername(), e.getPassword(), e.getCreatedAt()));
    }
}
