package com.project.crisisresponse.user.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateEnabledRequest(
        @NotNull(message = "enabled is required") Boolean enabled
) {
}
