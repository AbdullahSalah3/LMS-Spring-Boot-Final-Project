package org.example.lmsservice.auth.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.auth.dto.AuthResponse;
import org.example.lmsservice.auth.dto.RegisterRequest;
import org.example.lmsservice.auth.entity.RefreshToken;
import org.example.lmsservice.auth.repository.RefreshTokenRepository;
import org.example.lmsservice.common.config.LmsProperties;
import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.common.error.ApiException;
import org.example.lmsservice.user.dto.UserResponse;
import org.example.lmsservice.user.dto.CreateInstructorRequest;
import org.example.lmsservice.user.entity.LmsUser;
import org.example.lmsservice.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final String INVALID_CREDENTIALS = "Invalid email or password";
    private static final String INVALID_REFRESH_TOKEN = "Refresh token is invalid or expired";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LmsProperties properties;

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email is already registered");
        }
        LmsUser user = newUser(request.fullName(), email, request.password(), request.phone(), UserRole.STUDENT);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse createInstructor(CreateInstructorRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_EXISTS", "Email is already registered");
        }
        LmsUser user = newUser(request.fullName(), email, request.password(), request.phone(), UserRole.INSTRUCTOR);
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public AuthResponse login(String email, String password) {
        UserDetails details;
        try {
            details = userDetailsService.loadUserByUsername(normalizeEmail(email));
        } catch (UsernameNotFoundException exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", INVALID_CREDENTIALS);
        }
        if (!passwordEncoder.matches(password, details.getPassword())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", INVALID_CREDENTIALS);
        }

        LmsUser user = (LmsUser) details;
        Instant now = Instant.now();
        Instant refreshExpiresAt = now.plus(properties.getRefreshTokenTtl());
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setToken(UUID.randomUUID().toString());
        refreshToken.setExpiresAt(refreshExpiresAt);
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);
        return tokens(user, refreshToken.getToken(), now, refreshExpiresAt);
    }

    @Transactional(readOnly = true)
    public AuthResponse refresh(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> invalidRefreshToken());
        if (refreshToken.isRevoked() || !refreshToken.getExpiresAt().isAfter(Instant.now())) {
            throw invalidRefreshToken();
        }
        Instant now = Instant.now();
        return tokens(refreshToken.getUser(), refreshToken.getToken(), now, refreshToken.getExpiresAt());
    }

    @Transactional
    public void logout(String token, Long currentUserId) {
        refreshTokenRepository.findByToken(token)
                .filter(refreshToken -> refreshToken.getUser().getId().equals(currentUserId))
                .ifPresent(refreshToken -> {
                    refreshToken.setRevoked(true);
                    refreshTokenRepository.save(refreshToken);
                });
    }

    private AuthResponse tokens(LmsUser user, String refreshToken, Instant now, Instant refreshExpiresAt) {
        return new AuthResponse(jwtService.createAccessToken(user), refreshToken, "Bearer",
                now.plus(properties.getAccessTokenTtl()), refreshExpiresAt);
    }

    private LmsUser newUser(String fullName, String email, String password, String phone, UserRole role) {
        LmsUser user = new LmsUser();
        user.setFullName(fullName.trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setPhone(phone);
        user.setRole(role);
        return user;
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ApiException invalidRefreshToken() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", INVALID_REFRESH_TOKEN);
    }
}