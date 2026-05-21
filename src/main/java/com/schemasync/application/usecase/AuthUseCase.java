package com.schemasync.application.usecase;

import com.schemasync.application.port.TokenService;
import com.schemasync.domain.model.AppUser;
import com.schemasync.domain.port.AppUserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthUseCase {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final AuthenticationManager authenticationManager;

    public AuthUseCase(AppUserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.authenticationManager = authenticationManager;
    }

    public String register(String username, String rawPassword) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException("Username already exists");
        }
        AppUser user = AppUser.create(username, passwordEncoder.encode(rawPassword));
        userRepository.save(user);
        return tokenService.generateToken(user);
    }

    public String login(String username, String rawPassword) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, rawPassword));
        AppUser user = userRepository.findByUsername(username).orElseThrow();
        return tokenService.generateToken(user);
    }
}
