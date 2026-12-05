package com.project.crisisresponse.user.dto;

import com.project.crisisresponse.user.Role;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateRolesRequest(
        @NotEmpty(message = "At least one role is required") Set<Role> roles
) {
}
