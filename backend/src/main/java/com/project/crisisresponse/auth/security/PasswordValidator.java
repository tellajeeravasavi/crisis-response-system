package com.project.crisisresponse.auth.security;

import com.project.crisisresponse.exception.InvalidRequestException;

public final class PasswordValidator {

    private PasswordValidator() {
    }

    public static void validate(String password) {
        if (password == null || password.length() < 8) {
            throw new InvalidRequestException("password", "Password must be at least 8 characters in length.");
        }
        if (!password.matches(".*[A-Z].*")) {
            throw new InvalidRequestException("password", "Password must contain at least one uppercase letter (A-Z).");
        }
        if (!password.matches(".*[a-z].*")) {
            throw new InvalidRequestException("password", "Password must contain at least one lowercase letter (a-z).");
        }
        if (!password.matches(".*[0-9].*")) {
            throw new InvalidRequestException("password", "Password must contain at least one number (0-9).");
        }
        if (!password.matches(".*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?].*")) {
            throw new InvalidRequestException("password", "Password must contain at least one special character (!@#$%^&*...).");
        }
    }
}
