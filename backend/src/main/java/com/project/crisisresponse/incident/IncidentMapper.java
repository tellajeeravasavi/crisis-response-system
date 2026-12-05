package com.project.crisisresponse.incident;

import com.project.crisisresponse.incident.dto.IncidentEventResponse;
import com.project.crisisresponse.incident.dto.IncidentResponse;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.dto.UserSummary;

import java.util.ArrayList;

/** Entity -> DTO conversion. Entities never leave the service layer. */
public final class IncidentMapper {

    private IncidentMapper() {
    }

    public static IncidentResponse toResponse(Incident incident) {
        User creator = incident.getCreatedBy();
        return new IncidentResponse(
                incident.getId(),
                incident.getTitle(),
                incident.getDescription(),
                incident.getDisasterType(),
                incident.getSeverity(),
                incident.getLatitude(),
                incident.getLongitude(),
                incident.getStatus(),
                new ArrayList<>(IncidentStatusPolicy.allowedFrom(incident.getStatus())),
                incident.getReportedAt(),
                incident.getStartedAt(),
                incident.getImageUrl(),
                new UserSummary(creator.getId(), creator.getFullName(), creator.getEmail()),
                incident.getCreatedAt(),
                incident.getUpdatedAt());
    }

    public static IncidentEventResponse toEventResponse(IncidentEvent event) {
        String actorName = event.getActor() == null ? "System" : event.getActor().getFullName();
        return new IncidentEventResponse(event.getId(), event.getEventType(), event.getMessage(),
                actorName, event.getCreatedAt());
    }
}
