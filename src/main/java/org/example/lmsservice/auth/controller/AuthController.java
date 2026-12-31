package org.example.lmsservice.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.lmsservice.auth.dto.AuthResponse;
import org.example.lmsservice.auth.dto.LoginRequest;
import org.example.lmsservice.auth.dto.LogoutRequest;
import org.example.lmsservice.auth.dto.RefreshRequest;
import org.example.lmsservice.auth.dto.RegisterRequest;
import org.example.lmsservice.auth.service.AuthService;
import org.example.lmsservice.user.dto.UserResponse;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email(), request.password());
    }

    @PostMapping("/refresh")
    AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request, @AuthenticationPrincipal LmsUser user) {
        authService.logout(request.refreshToken(), user.getId());
        return ResponseEntity.noContent().build();
    }
}