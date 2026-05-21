package com.schemasync.application.port;

import com.schemasync.domain.model.AppUser;

public interface TokenService {
    String generateToken(AppUser user);
}
