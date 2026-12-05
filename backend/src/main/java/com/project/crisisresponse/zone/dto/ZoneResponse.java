package com.project.crisisresponse.zone.dto;

import com.project.crisisresponse.incident.Severity;
import com.project.crisisresponse.zone.PriorityClass;
import com.project.crisisresponse.zone.RoadAccessibility;

import java.time.Instant;
import java.util.UUID;

public record ZoneResponse(
        UUID id,
        UUID incidentId,
        String name,
        double latitude,
        double longitude,
        int population,
        int vulnerablePopulation,
        Severity severity,
        RoadAccessibility roadAccessibility,
        int nearbyHospitals,
        int nearbyShelters,
        int medicalRequirement,
        int rescueRequirement,
        int foodRequirement,
        int waterRequirement,
        double priorityScore,
        PriorityClass priorityClass,
        ScoreBreakdown scoreBreakdown,
        Integer rank,
        Instant createdAt,
        Instant updatedAt
) {
}
