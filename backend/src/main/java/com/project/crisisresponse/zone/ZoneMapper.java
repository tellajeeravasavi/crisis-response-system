package com.project.crisisresponse.zone;

import com.project.crisisresponse.zone.dto.ScoreBreakdown;
import com.project.crisisresponse.zone.dto.ZoneResponse;

public final class ZoneMapper {

    private ZoneMapper() {
    }

    /** rank is 1 for the highest-priority zone of the incident; null when it is not computed. */
    public static ZoneResponse toResponse(AffectedZone zone, Integer rank) {
        return new ZoneResponse(
                zone.getId(),
                zone.getIncident().getId(),
                zone.getName(),
                zone.getLatitude(),
                zone.getLongitude(),
                zone.getPopulation(),
                zone.getVulnerablePopulation(),
                zone.getSeverity(),
                zone.getRoadAccessibility(),
                zone.getNearbyHospitals(),
                zone.getNearbyShelters(),
                zone.getMedicalRequirement(),
                zone.getRescueRequirement(),
                zone.getFoodRequirement(),
                zone.getWaterRequirement(),
                zone.getPriorityScore(),
                zone.getPriorityClass(),
                new ScoreBreakdown(
                        zone.getSeverityPoints(),
                        zone.getPopulationPoints(),
                        zone.getVulnerabilityPoints(),
                        zone.getAccessibilityPoints(),
                        zone.getFacilityPoints()),
                rank,
                zone.getCreatedAt(),
                zone.getUpdatedAt());
    }
}
