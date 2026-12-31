package org.example.lmsservice.auth.dto;

import java.time.Instant;

public record AuthResponse(String accessToken, String refreshToken, String tokenType,
                           Instant accessExpiresAt, Instant refreshExpiresAt) {
}