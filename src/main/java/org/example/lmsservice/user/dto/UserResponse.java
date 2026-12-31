package org.example.lmsservice.user.dto;

import org.example.lmsservice.common.entity.DomainEnums.UserRole;
import org.example.lmsservice.user.entity.LmsUser;

import java.time.Instant;

public record UserResponse(Long id, String fullName, String email, String phone, UserRole role, Instant createdAt) {
    public static UserResponse from(LmsUser user) {
        return new UserResponse(user.getId(), user.getFullName(), user.getEmail(), user.getPhone(),
                user.getRole(), user.getCreatedAt());
    }
}