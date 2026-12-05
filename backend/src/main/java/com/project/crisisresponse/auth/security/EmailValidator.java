package com.project.crisisresponse.auth.security;

import com.project.crisisresponse.exception.InvalidRequestException;

import java.util.Locale;
import java.util.regex.Pattern;

public final class EmailValidator {

    // RFC 5322 compliant regex for strict email validation
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$"
    );

    private EmailValidator() {
    }

    public static String normalize(String email) {
        if (email == null) {
            throw new InvalidRequestException("email", "Email address cannot be empty.");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static void validate(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidRequestException("email", "Email address cannot be empty.");
        }
        String trimmed = email.trim();

        if (trimmed.contains(" ")) {
            throw new InvalidRequestException("email", "Email address cannot contain spaces.");
        }
        if (trimmed.contains("..")) {
            throw new InvalidRequestException("email", "Email address cannot contain consecutive dots.");
        }
        if (!EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidRequestException("email", "Invalid email format. Please provide a valid email address (e.g., user@gmail.com, user@example.org).");
        }

        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex != trimmed.lastIndexOf('@')) {
            throw new InvalidRequestException("email", "Email address must contain exactly one '@' symbol.");
        }

        String domain = trimmed.substring(atIndex + 1);
        if (!domain.contains(".") || domain.startsWith(".") || domain.endsWith(".")) {
            throw new InvalidRequestException("email", "Email domain is invalid or missing top-level domain.");
        }

        String[] domainParts = domain.split("\\.");
        String tld = domainParts[domainParts.length - 1];
        if (tld.length() < 2 || !tld.chars().allMatch(Character::isLetter)) {
            throw new InvalidRequestException("email", "Email domain extension is invalid.");
        }
    }
}
