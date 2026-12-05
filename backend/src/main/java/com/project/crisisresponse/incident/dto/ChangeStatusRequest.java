package com.project.crisisresponse.incident.dto;

import com.project.crisisresponse.incident.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeStatusRequest(
        @NotNull(message = "Status is required") IncidentStatus status,
        @Size(max = 300, message = "Note must be at most 300 characters") String note
) {
}
