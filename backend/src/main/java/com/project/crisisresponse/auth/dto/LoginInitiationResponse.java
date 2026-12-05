package com.project.crisisresponse.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.project.crisisresponse.user.dto.UserResponse;

public record LoginInitiationResponse(
        @JsonProperty("require_otp") boolean requireOtp,
        String email,
        String message,
        @JsonProperty("dev_code") String devCode,
        String token,
        @JsonProperty("token_type") String tokenType,
        @JsonProperty("expires_in_seconds") Long expiresInSeconds,
        UserResponse user
) {
    public static LoginInitiationResponse requireOtp(String email, String message, String devCode) {
        return new LoginInitiationResponse(true, email, message, devCode, null, null, null, null);
    }

    public static LoginInitiationResponse authenticated(String token, String tokenType, long expiresInSeconds, UserResponse user) {
        return new LoginInitiationResponse(false, user.email(), "Login successful", null, token, tokenType, expiresInSeconds, user);
    }
}
