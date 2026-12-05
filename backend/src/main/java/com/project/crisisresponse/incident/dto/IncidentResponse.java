package com.project.crisisresponse.incident.dto;

import com.project.crisisresponse.incident.DisasterType;
import com.project.crisisresponse.incident.IncidentStatus;
import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.user.dto.UserSummary;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IncidentResponse(
        UUID id,
        String title,
        String description,
        DisasterType disasterType,
        Severity severity,
        double latitude,
        double longitude,
        IncidentStatus status,
        List<IncidentStatus> allowedNextStatuses,
        Instant reportedAt,
        Instant startedAt,
        String imageUrl,
        UserSummary createdBy,
        Instant createdAt,
        Instant updatedAt
) {
}
