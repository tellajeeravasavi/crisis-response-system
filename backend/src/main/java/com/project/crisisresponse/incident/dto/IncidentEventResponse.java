package com.project.crisisresponse.incident.dto;

import com.project.crisisresponse.incident.IncidentEventType;

import java.time.Instant;
import java.util.UUID;

public record IncidentEventResponse(
        UUID id,
        IncidentEventType eventType,
        String message,
        String actorName,
        Instant createdAt
) {
}
