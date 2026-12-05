package com.project.crisisresponse.user.dto;

import com.project.crisisresponse.user.Role;
import com.project.crisisresponse.user.User;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        List<Role> roles,
        boolean enabled,
        boolean emailVerified,
        Instant createdAt
) {
    public UserResponse(UUID id, String email, String fullName, List<Role> roles, boolean enabled, Instant createdAt) {
        this(id, email, fullName, roles, enabled, true, createdAt);
    }

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRoles().stream().sorted().toList(),
                user.isEnabled(),
                user.isEmailVerified(),
                user.getCreatedAt());
    }
}
