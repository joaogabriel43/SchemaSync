package com.schemasync.presentation.controller;

import com.schemasync.application.usecase.AuthUseCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthUseCase authUseCase;

    public AuthController(AuthUseCase authUseCase) {
        this.authUseCase = authUseCase;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody AuthRequest request) {
        String token = authUseCase.register(request.username(), request.password());
        return ResponseEntity.ok(new AuthResponse(token));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        String token = authUseCase.login(request.username(), request.password());
        return ResponseEntity.ok(new AuthResponse(token));
    }

    public record AuthRequest(
            @NotBlank(message = "Username is required") @Size(min = 3, max = 50) String username,
            @NotBlank(message = "Password is required") @Size(min = 6, max = 100) String password
    ) {}

    public record AuthResponse(String token) {}
}
