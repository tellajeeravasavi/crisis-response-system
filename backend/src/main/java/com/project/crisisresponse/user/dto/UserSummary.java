package com.project.crisisresponse.user.dto;

import java.util.UUID;

/** Small user reference embedded in other responses (e.g. "created by"). */
public record UserSummary(UUID id, String fullName, String email) {
}
