package com.project.crisisresponse.auth.dto;

import com.project.crisisresponse.user.dto.UserResponse;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        UserResponse user
) {
}
