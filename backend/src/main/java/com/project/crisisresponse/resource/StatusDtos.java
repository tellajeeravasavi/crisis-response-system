package com.project.crisisresponse.resource;

import jakarta.validation.constraints.NotNull;

public final class StatusDtos {

    private StatusDtos() {
    }

    public record StatusRequest(@NotNull(message = "Status is required") ResourceStatus status) {
    }
}
